package com.stopapps.app.widget

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.os.Process
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.stopapps.app.R
import com.stopapps.app.accessibility.AccessibilityState
import com.stopapps.app.accessibility.StopAccessService
import com.stopapps.app.data.PrefsStore
import com.stopapps.app.data.ForegroundActivityTracker
import com.stopapps.app.service.StopRunnerService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

/** Direct-action widget: runs the same selected-app engine without opening the UI. */
class XBoostWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_CLEAN = "com.xboost.app.widget.CLEAN"
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_CLEAN) return

        val prefs = PrefsStore(context)
        val selected = runBlocking { prefs.widgetSelection.first() }
        val whitelist = runBlocking { prefs.whitelist.first() }
        val foreground = foregroundPackage(context)
        if (foreground == null) {
            updateAll(context, "Concede Acceso de uso para proteger la app activa")
            return
        }
        val packages = selected.filter {
            it != context.packageName && it != foreground && it !in whitelist
        }.distinct()
        when (StopAccessService.state(context)) {
            AccessibilityState.CONNECTED -> {
                val turbo = runBlocking { prefs.turbo.first() }
                if (packages.isNotEmpty()) {
                    StopRunnerService.start(context, packages, turbo, returnToApp = false)
                } else {
                    updateAll(context, "Sin apps seguras para limpiar")
                }
            }
            else -> updateAll(context, "Activa Accesibilidad en XBOOST")
        }
    }

    /** Most recent resumed app, used as a hard exclusion so the active game is never targeted. */
    private fun foregroundPackage(context: Context): String? {
        return try {
            val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            if (ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
                != AppOpsManager.MODE_ALLOWED
            ) return null
            val usage = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            // Read a broad event window so a game that has stayed open for
            // several minutes is still recognized as the active package.
            val events = usage.queryEvents(now - 24L * 60L * 60L * 1000L, now)
            val event = UsageEvents.Event()
            val tracker = ForegroundActivityTracker()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val resumed = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                    (android.os.Build.VERSION.SDK_INT >= 29 &&
                        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
                val paused = event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND ||
                    (android.os.Build.VERSION.SDK_INT >= 29 &&
                        event.eventType == UsageEvents.Event.ACTIVITY_PAUSED)
                if (resumed || paused) {
                    tracker.record(
                        event.packageName,
                        event.className,
                        event.timeStamp,
                        resumed
                    )
                }
            }
            tracker.foregroundPackage()
        } catch (_: Exception) {
            null
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, null)
    }

    private fun updateAll(context: Context, status: String?) {
        if (status != null) Toast.makeText(context, status, Toast.LENGTH_LONG).show()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memory)
        val usedPercent = if (memory.totalMem > 0L) {
            (((memory.totalMem - memory.availMem).toDouble() / memory.totalMem) * 100.0)
                .roundToInt().coerceIn(0, 100)
        } else 0
        val usedGb = (memory.totalMem - memory.availMem).coerceAtLeast(0L) / 1_073_741_824.0
        val totalGb = memory.totalMem / 1_073_741_824.0
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, XBoostWidgetProvider::class.java))
        val cleanIntent = Intent(context, XBoostWidgetProvider::class.java).setAction(ACTION_CLEAN)
        val clean = PendingIntent.getBroadcast(
            context, 7302, cleanIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.xboost_widget)
            views.setTextViewText(R.id.widget_ram_percent, "$usedPercent%")
            views.setTextViewText(
                R.id.widget_ram_detail,
                String.format(java.util.Locale.getDefault(), "%.1f / %.1f GB RAM", usedGb, totalGb)
            )
            views.setProgressBar(R.id.widget_ram_progress, 100, usedPercent, false)
            views.setTextViewText(R.id.widget_open, status ?: "LIMPIAR SELECCIÓN")
            views.setOnClickPendingIntent(R.id.widget_open, clean)
            views.setOnClickPendingIntent(R.id.widget_root, clean)
            manager.updateAppWidget(id, views)
        }
    }
}