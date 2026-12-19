package com.adele.s2menu

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.util.Locale

private val BG = Color.parseColor("#F2121218")
private val SIDE = Color.parseColor("#FF1B1B24")
private val ACCENT = Color.parseColor("#7C5CFF")
private val TAB_IDLE = Color.parseColor("#FF262633")
private val TEXT = Color.parseColor("#FFFFFFFF")
private val MUTED = Color.parseColor("#FF9A9AAB")
private val TRACK_OFF = Color.parseColor("#FF3A3A46")
private val THUMB_OFF = Color.parseColor("#FFB0B0BC")

private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT

@SuppressLint("ClickableViewAccessibility")
class MenuView(
    private val ctx: Context,
    private val onMinimize: () -> Unit,
    private val onDrag: (Int, Int) -> Unit,
) : LinearLayout(ctx) {

    private val density = ctx.resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).toInt()
    private fun round(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radiusDp * density
    }

    private val content = FrameLayout(ctx)
    private val tabViews = ArrayList<TextView>()
    private val tabNames = listOf("ESP", "AIM")

    init {
        orientation = VERTICAL
        background = round(BG, 22)
        setPadding(dp(10), dp(6), dp(10), dp(10))

        addView(buildHeader(), LayoutParams(MATCH, dp(34)))

        val body = LinearLayout(ctx).apply { orientation = HORIZONTAL }
        body.addView(buildSidebar(), LayoutParams(dp(130), MATCH))
        body.addView(content, LayoutParams(0, MATCH, 1f).apply { leftMargin = dp(10) })
        addView(body, LayoutParams(MATCH, 0, 1f))

        showTab(0)
    }

    private fun buildHeader(): View {
        val row = LinearLayout(ctx).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        var lx = 0f
        var ly = 0f
        val title = TextView(ctx).apply {
            text = "S2 MENU"
            setTextColor(TEXT)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(6), 0, 0, 0)
            gravity = Gravity.CENTER_VERTICAL
            setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { lx = e.rawX; ly = e.rawY }
                    MotionEvent.ACTION_MOVE -> {
                        onDrag((e.rawX - lx).toInt(), (e.rawY - ly).toInt())
                        lx = e.rawX; ly = e.rawY
                    }
                }
                true
            }
        }
        row.addView(title, LayoutParams(0, MATCH, 1f))
        row.addView(TextView(ctx).apply {
            text = "—"
            setTextColor(TEXT)
            textSize = 18f
            gravity = Gravity.CENTER
            background = round(TAB_IDLE, 12)
            setOnClickListener { onMinimize() }
        }, LayoutParams(dp(34), dp(26)))
        return row
    }

    private fun buildSidebar(): View {
        val side = LinearLayout(ctx).apply {
            orientation = VERTICAL
            background = round(SIDE, 16)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        tabNames.forEachIndexed { i, name ->
            val tv = TextView(ctx).apply {
                text = name
                setTextColor(TEXT)
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setOnClickListener { showTab(i) }
            }
            tabViews.add(tv)
            side.addView(tv, LayoutParams(MATCH, dp(38)).apply { bottomMargin = dp(6) })
        }
        side.addView(View(ctx), LayoutParams(MATCH, 0, 1f))
        side.addView(TextView(ctx).apply {
            text = Engine.reader.status
            setTextColor(MUTED)
            textSize = 9f
        }, LayoutParams(MATCH, WRAP))
        return side
    }

    private fun showTab(index: Int) {
        tabViews.forEachIndexed { i, tv ->
            tv.background = round(if (i == index) ACCENT else TAB_IDLE, 12)
        }
        content.removeAllViews()
        content.addView(if (index == 0) buildEsp() else buildAim(), FrameLayout.LayoutParams(MATCH, MATCH))
    }

    // ---------- pages ----------

    private fun page(vararg rows: View): View {
        val col = LinearLayout(ctx).apply {
            orientation = VERTICAL
            background = round(SIDE, 16)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        rows.forEach { col.addView(it, LayoutParams(MATCH, WRAP)) }
        return ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            addView(col, ViewGroup.LayoutParams(MATCH, WRAP))
        }
    }

    private fun buildEsp() = page(
        heading("ESP"),
        switchRow("Включить ESP", { Config.espEnabled }) { Config.espEnabled = it },
        switchRow("Боксы", { Config.espBox }) { Config.espBox = it },
        switchRow("Здоровье", { Config.espHealth }) { Config.espHealth = it },
        switchRow("Имя", { Config.espName }) { Config.espName = it },
        switchRow("Дистанция", { Config.espDistance }) { Config.espDistance = it },
        sliderRow("Макс. дистанция", 10f, 300f, " м", { Config.espMaxDist }) { Config.espMaxDist = it },
    )

    private fun buildAim() = page(
        heading("AIM"),
        switchRow("Включить AIM", { Config.aimEnabled }) { Config.aimEnabled = it },
        sliderRow("FOV", 5f, 180f, "°", { Config.aimFov }) { Config.aimFov = it },
        sliderRow("Плавность", 1f, 20f, "", { Config.aimSmooth }) { Config.aimSmooth = it },
        switchRow("Только видимые", { Config.aimVisibleOnly }) { Config.aimVisibleOnly = it },
        choiceRow("Кость", listOf("Голова", "Грудь"), { Config.aimBone }) { Config.aimBone = it },
    )

    // ---------- widgets ----------

    private fun heading(t: String) = TextView(ctx).apply {
        text = t
        setTextColor(TEXT)
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, 0, 0, dp(6))
    }

    private fun label(t: String) = TextView(ctx).apply {
        text = t
        setTextColor(TEXT)
        textSize = 13f
    }

    private fun rowBox() = LinearLayout(ctx).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(2), dp(6), dp(2), dp(6))
    }

    private fun switchRow(text: String, get: () -> Boolean, set: (Boolean) -> Unit): View {
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        val sw = Switch(ctx).apply {
            isChecked = get()
            trackTintList = ColorStateList(states, intArrayOf(ACCENT, TRACK_OFF))
            thumbTintList = ColorStateList(states, intArrayOf(Color.WHITE, THUMB_OFF))
            setOnCheckedChangeListener { _, v -> set(v); Config.save(ctx) }
        }
        return rowBox().apply {
            addView(label(text), LayoutParams(0, WRAP, 1f))
            addView(sw, LayoutParams(WRAP, WRAP))
        }
    }

    private fun sliderRow(
        text: String, lo: Float, hi: Float, unit: String,
        get: () -> Float, set: (Float) -> Unit,
    ): View {
        val steps = 100
        val valueText = TextView(ctx).apply { setTextColor(MUTED); textSize = 12f }
        fun fmt(v: Float) = String.format(Locale.US, "%.0f%s", v, unit)
        valueText.text = fmt(get())
        val bar = SeekBar(ctx).apply {
            max = steps
            progress = (((get() - lo) / (hi - lo)) * steps).toInt().coerceIn(0, steps)
            progressTintList = ColorStateList.valueOf(ACCENT)
            thumbTintList = ColorStateList.valueOf(ACCENT)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = lo + (hi - lo) * p / steps
                    valueText.text = fmt(v)
                    if (fromUser) { set(v); Config.save(ctx) }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        val head = LinearLayout(ctx).apply { orientation = HORIZONTAL }
        head.addView(label(text), LayoutParams(0, WRAP, 1f))
        head.addView(valueText, LayoutParams(WRAP, WRAP))
        return LinearLayout(ctx).apply {
            orientation = VERTICAL
            setPadding(dp(2), dp(6), dp(2), dp(6))
            addView(head, LayoutParams(MATCH, WRAP))
            addView(bar, LayoutParams(MATCH, WRAP))
        }
    }

    private fun choiceRow(text: String, options: List<String>, get: () -> Int, set: (Int) -> Unit): View {
        val chips = ArrayList<TextView>()
        fun paint() = chips.forEachIndexed { i, c -> c.background = round(if (i == get()) ACCENT else TAB_IDLE, 10) }
        val row = rowBox()
        row.addView(label(text), LayoutParams(0, WRAP, 1f))
        options.forEachIndexed { i, name ->
            val chip = TextView(ctx).apply {
                this.text = name
                setTextColor(TEXT)
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener { set(i); Config.save(ctx); paint() }
            }
            chips.add(chip)
            row.addView(chip, LayoutParams(WRAP, WRAP).apply { leftMargin = dp(6) })
        }
        paint()
        return row
    }
}
