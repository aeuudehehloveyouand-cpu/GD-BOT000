package com.adele.s2menu

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.sqrt

class EspOverlayView(ctx: Context) : View(ctx) {
    private val density = ctx.resources.displayMetrics.density

    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        color = Color.parseColor("#FF4D6D")
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 11f * density
        textAlign = Paint.Align.CENTER
        setShadowLayer(2f * density, 0f, 0f, Color.BLACK)
    }
    private val barBack = Paint().apply { color = Color.parseColor("#99000000") }
    private val barFill = Paint().apply { color = Color.parseColor("#3DDC84") }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (Config.espEnabled) {
            val frame = Engine.reader.readFrame()
            if (frame != null) drawFrame(canvas, frame)
            postInvalidateOnAnimation()
        } else {
            postInvalidateDelayed(100)
        }
    }

    private fun drawFrame(c: Canvas, f: FrameData) {
        val w = width.toFloat()
        val h = height.toFloat()
        for (p in f.players) {
            val dx = p.feet.x - f.localPos.x
            val dy = p.feet.y - f.localPos.y
            val dz = p.feet.z - f.localPos.z
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            if (!dist.isFinite() || dist > Config.espMaxDist) continue

            val head = Projection.worldToScreen(f.viewProj, p.head, w, h) ?: continue
            val feet = Projection.worldToScreen(f.viewProj, p.feet, w, h) ?: continue
            val bh = feet.second - head.second
            if (bh < 2f || bh > h * 2f) continue
            val bw = bh * 0.5f
            val cx = (head.first + feet.first) / 2f
            val left = cx - bw / 2f
            val right = cx + bw / 2f

            if (Config.espBox) c.drawRect(left, head.second, right, feet.second, boxPaint)

            if (Config.espHealth) {
                val hp = p.health.coerceIn(0, 100) / 100f
                val bx = left - 5f * density
                c.drawRect(bx - 2f * density, head.second, bx + 2f * density, feet.second, barBack)
                c.drawRect(bx - 2f * density, feet.second - bh * hp, bx + 2f * density, feet.second, barFill)
            }
            if (Config.espName) c.drawText(p.name, cx, head.second - 4f * density, textPaint)
            if (Config.espDistance) {
                c.drawText("${dist.toInt()}m", cx, feet.second + 13f * density, textPaint)
            }
        }
    }
}
