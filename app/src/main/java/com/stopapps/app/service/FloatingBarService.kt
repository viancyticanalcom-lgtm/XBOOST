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
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.stopapps.app.R
import com.stopapps.app.widget.XBoostWidgetProvider
import kotlin.math.abs

/**
 * User-started floating control. Starts as a translucent draggable bubble.
 * Tap expands it; drag moves it; cleanup runs without opening MainActivity.
 */
class FloatingBarService : Service() {
    companion object {
        const val ACTION_TOGGLE = "com.xboost.app.overlay.TOGGLE"
        private const val PREFS = "xboost_overlay"
        private const val KEY_X = "x"
        private const val KEY_Y = "y"
        private const val NOTIFICATION_ID = 2202
    }

    private var windowManager: WindowManager? = null
    private var bubble: View? = null
    private var panel: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var expanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (bubble == null) {
            startOverlayForeground()
            showBubble()
        } else {
            if (expanded) collapse() else expand()
        }
        return START_NOT_STICKY
    }

    private fun startOverlayForeground() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel("xboost_overlay", "XBOOST floating control", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = Notification.Builder(this, "xboost_overlay")
            .setSmallIcon(R.drawable.ic_memory)
            .setContentTitle("XBOOST")
            .setContentText("Control flotante activo")
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun newWindowParams(width: Int, height: Int): WindowManager.LayoutParams {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        return WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt(KEY_X, dp(12)).coerceAtLeast(0)
            y = prefs.getInt(KEY_Y, resources.displayMetrics.heightPixels / 2).coerceAtLeast(0)
        }
    }

    private fun showBubble() {
        try {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val view = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.argb(105, 16, 24, 32))
                    setStroke(dp(1), Color.argb(95, 184, 245, 0))
                }
                alpha = 0.78f
                elevation = dp(8).toFloat()
            }
            val mark = TextView(this).apply {
                text = "X"
                textSize = 21f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.argb(205, 184, 245, 0))
                gravity = Gravity.CENTER
            }
            view.addView(mark, FrameLayout.LayoutParams(-1, -1))
            val p = newWindowParams(dp(54), dp(54))
            params = p
            windowManager?.addView(view, p)
            bubble = view
            attachDrag(view, onTap = { runQuickClean() }, onLongPress = { expand() })
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun expand() {
        if (expanded || bubble == null) return
        try {
            val p = params ?: return
            windowManager?.removeView(bubble)
            bubble = null
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(9), dp(7), dp(7), dp(7))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(16, 24, 32))
                    cornerRadius = dp(28).toFloat()
                    setStroke(dp(1), Color.rgb(184, 245, 0))
                }
                alpha = 0.96f
                elevation = dp(8).toFloat()
            }
            val handle = TextView(this).apply {
                text = "X"
                textSize = 18f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.rgb(184, 245, 0))
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(5), dp(12), dp(5))
            }
            val clean = TextView(this).apply {
                text = "LIMPIAR"
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.rgb(16, 24, 32))
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(10), dp(16), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(184, 245, 0))
                    cornerRadius = dp(24).toFloat()
                }
                setOnClickListener {
                    runQuickClean()
                }
            }
            val close = TextView(this).apply {
                text = "×"
                textSize = 21f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(4), dp(8), dp(4))
                setOnClickListener { stopSelf() }
            }
            row.addView(handle)
            row.addView(clean)
            row.addView(close)
            p.width = WindowManager.LayoutParams.WRAP_CONTENT
            p.height = WindowManager.LayoutParams.WRAP_CONTENT
            windowManager?.addView(row, p)
            panel = row
            expanded = true
            attachDrag(handle, onTap = { collapse() }, onLongPress = { collapse() })
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun collapse() {
        if (!expanded) return
        try {
            panel?.let { windowManager?.removeView(it) }
            panel = null
            expanded = false
            showBubble()
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun runQuickClean() {
        try {
            sendBroadcast(
                Intent(this, XBoostWidgetProvider::class.java)
                    .setAction(XBoostWidgetProvider.ACTION_CLEAN)
            )
        } catch (_: Exception) { }
        collapse()
    }

    private fun attachDrag(view: View, onTap: () -> Unit, onLongPress: () -> Unit) {
        view.setOnTouchListener(object : View.OnTouchListener {
            private var downRawX = 0f
            private var downRawY = 0f
            private var startX = 0
            private var startY = 0
            private var moved = false
            private var downAt = 0L

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                val p = params ?: return false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        startX = p.x
                        startY = p.y
                        moved = false
                        downAt = event.eventTime
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - downRawX).toInt()
                        val dy = (event.rawY - downRawY).toInt()
                        if (abs(dx) > dp(5) || abs(dy) > dp(5)) moved = true
                        if (moved) {
                            val activeView = if (expanded) panel else bubble
                            val maxX = (resources.displayMetrics.widthPixels - (activeView?.width?.takeIf { it > 0 } ?: dp(54))).coerceAtLeast(0)
                            val maxY = (resources.displayMetrics.heightPixels - (activeView?.height?.takeIf { it > 0 } ?: dp(54))).coerceAtLeast(0)
                            p.x = (startX + dx).coerceIn(0, maxX)
                            p.y = (startY + dy).coerceIn(0, maxY)
                            try { windowManager?.updateViewLayout(if (expanded) panel else bubble, p) } catch (_: Exception) {}
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (moved) {
                            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                                .putInt(KEY_X, p.x).putInt(KEY_Y, p.y).apply()
                        } else if (event.eventTime - downAt >= 500L) onLongPress() else onTap()
                        return true
                    }
                    MotionEvent.ACTION_CANCEL -> return true
                }
                return false
            }
        })
    }

    override fun onDestroy() {
        try { bubble?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        try { panel?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        bubble = null
        panel = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}