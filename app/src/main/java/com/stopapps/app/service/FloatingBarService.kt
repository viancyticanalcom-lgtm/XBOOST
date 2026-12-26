package com.stopapps.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.stopapps.app.R
import com.stopapps.app.widget.XBoostWidgetProvider

/** User-started, on-demand floating control. It is not started at boot. */
class FloatingBarService : Service() {
    companion object {
        const val ACTION_TOGGLE = "com.xboost.app.overlay.TOGGLE"
    }

    private var windowManager: WindowManager? = null
    private var bar: LinearLayout? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (bar == null) {
            startOverlayForeground()
            showBar()
        } else hideBar()
        if (bar == null) stopSelf()
        return START_NOT_STICKY
    }

    private fun startOverlayForeground() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel("xboost_overlay", "XBOOST floating bar", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = Notification.Builder(this, "xboost_overlay")
            .setSmallIcon(R.drawable.ic_memory)
            .setContentTitle("XBOOST")
            .setContentText("Barra flotante activa")
            .setOngoing(true)
            .build()
        startForeground(2202, notification)
    }

    private fun showBar() {
        if (Build.VERSION.SDK_INT < 26) return
        try {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(14, 10, 14, 10)
                background = GradientDrawable().apply {
                    setColor(Color.rgb(16, 24, 32))
                    cornerRadius = 48f
                    setStroke(2, Color.rgb(184, 245, 0))
                }
            }
            val brand = TextView(this).apply {
                text = "X"
                textSize = 17f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.rgb(184, 245, 0))
                setPadding(0, 0, 12, 0)
            }
            val clean = TextView(this).apply {
                text = "LIMPIAR"
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.rgb(16, 24, 32))
                gravity = Gravity.CENTER
                setPadding(18, 10, 18, 10)
                background = GradientDrawable().apply {
                    setColor(Color.rgb(184, 245, 0))
                    cornerRadius = 32f
                }
                setOnClickListener {
                    try {
                        sendBroadcast(
                            Intent(this@FloatingBarService, XBoostWidgetProvider::class.java)
                                .setAction(XBoostWidgetProvider.ACTION_CLEAN)
                        )
                    } catch (_: Exception) {
                    }
                    hideBar()
                    stopSelf()
                }
            }
            val close = TextView(this).apply {
                text = "×"
                textSize = 20f
                setTextColor(Color.WHITE)
                setPadding(14, 0, 0, 0)
                setOnClickListener {
                    hideBar()
                    stopSelf()
                }
            }
            panel.addView(brand)
            panel.addView(clean)
            panel.addView(close)
            val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                x = 12
            }
            windowManager?.addView(panel, params)
            bar = panel
        } catch (_: Exception) {
            hideBar()
            stopSelf()
        }
    }

    private fun hideBar() {
        try {
            bar?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {
        }
        bar = null
    }

    override fun onDestroy() {
        hideBar()
        super.onDestroy()
    }
}