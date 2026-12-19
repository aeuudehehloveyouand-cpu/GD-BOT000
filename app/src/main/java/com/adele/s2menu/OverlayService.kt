package com.adele.s2menu

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var esp: EspOverlayView? = null
    private var bubble: TextView? = null
    private var menu: MenuView? = null
    private lateinit var menuLp: WindowManager.LayoutParams
    private lateinit var bubbleLp: WindowManager.LayoutParams

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onCreate() {
        super.onCreate()
        Config.load(this)
        startAsForeground()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        addEsp()
        addMenu()
        addBubble()
    }

    override fun onDestroy() {
        listOf<View?>(esp, menu, bubble).forEach { v ->
            if (v != null) runCatching { wm.removeView(v) }
        }
        esp = null; menu = null; bubble = null
        super.onDestroy()
    }

    private fun startAsForeground() {
        val channel = "s2menu_overlay"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channel, "Overlay", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, channel)
            .setContentTitle("S2 Menu")
            .setContentText("Оверлей активен")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }

    private fun lp(w: Int, h: Int, flags: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private fun addEsp() {
        val v = EspOverlayView(this)
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        wm.addView(v, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, flags))
        esp = v
    }

    private fun addMenu() {
        menuLp = lp(
            dp(500), dp(290),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        ).apply { x = dp(80); y = dp(40) }
        val v = MenuView(
            this,
            onMinimize = { menu?.visibility = View.GONE; bubble?.visibility = View.VISIBLE },
            onDrag = { dx, dy ->
                menuLp.x += dx
                menuLp.y += dy
                menu?.let { wm.updateViewLayout(it, menuLp) }
            },
        )
        v.visibility = View.GONE
        wm.addView(v, menuLp)
        menu = v
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addBubble() {
        bubbleLp = lp(
            dp(48), dp(48),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        ).apply { x = dp(16); y = dp(120) }
        val v = TextView(this).apply {
            text = "S2"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#7C5CFF"))
            }
        }
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        v.setOnTouchListener { view, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    sx = e.rawX; sy = e.rawY; ox = bubbleLp.x; oy = bubbleLp.y; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx
                    val dy = e.rawY - sy
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    if (moved) {
                        bubbleLp.x = ox + dx.toInt()
                        bubbleLp.y = oy + dy.toInt()
                        wm.updateViewLayout(view, bubbleLp)
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) {
                    view.visibility = View.GONE
                    menu?.visibility = View.VISIBLE
                }
            }
            true
        }
        wm.addView(v, bubbleLp)
        bubble = v
    }
}
