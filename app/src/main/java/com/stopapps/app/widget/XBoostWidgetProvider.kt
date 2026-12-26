package com.stopapps.app.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.stopapps.app.MainActivity
import com.stopapps.app.R
import kotlin.math.roundToInt

/** Small, on-demand home widget. No polling service or background timer. */
class XBoostWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)
        val usedPercent = if (memory.totalMem > 0L) {
            (((memory.totalMem - memory.availMem).toDouble() / memory.totalMem) * 100.0)
                .roundToInt().coerceIn(0, 100)
        } else 0
        val usedGb = (memory.totalMem - memory.availMem).coerceAtLeast(0L) / 1_073_741_824.0
        val totalGb = memory.totalMem / 1_073_741_824.0

        val launch = PendingIntent.getActivity(
            context, 7301,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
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
            views.setOnClickPendingIntent(R.id.widget_open, launch)
            views.setOnClickPendingIntent(R.id.widget_root, launch)
            manager.updateAppWidget(id, views)
        }
    }
}