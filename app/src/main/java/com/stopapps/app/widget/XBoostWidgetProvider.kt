package com.stopapps.app.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.stopapps.app.R
import com.stopapps.app.accessibility.AccessibilityState
import com.stopapps.app.accessibility.StopAccessService
import com.stopapps.app.data.PrefsStore
import com.stopapps.app.service.StopRunnerService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

/** Direct-action widget: runs the same selected-app engine without opening the UI. */
class XBoostWidgetProvider : AppWidgetProvider() {
    companion object {
        private const val ACTION_CLEAN = "com.xboost.app.widget.CLEAN"
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_CLEAN) return

        val prefs = PrefsStore(context)
        val selected = runBlocking { prefs.widgetSelection.first() }
        val whitelist = runBlocking { prefs.whitelist.first() }
        val packages = selected.filter { it != context.packageName && it !in whitelist }.distinct()
        when (StopAccessService.state(context)) {
            AccessibilityState.CONNECTED -> {
                val turbo = runBlocking { prefs.turbo.first() }
                if (packages.isNotEmpty()) {
                    StopRunnerService.start(context, packages, turbo, returnToApp = false)
                } else {
                    updateAll(context, "Selecciona apps en XBOOST")
                }
            }
            else -> updateAll(context, "Activa Accesibilidad en XBOOST")
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, null)
    }

    private fun updateAll(context: Context, status: String?) {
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