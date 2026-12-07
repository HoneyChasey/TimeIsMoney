package com.example.timeismoney

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

data class Slice(val category: Category, val cents: Long)

/** Camembert percé : toucher une part affiche son emoji et son nom au centre. */
class PieChartView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        val attributes = context.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimary))
        color = attributes.getColorStateList(0)!!.defaultColor
        attributes.recycle()
    }
    var selected: String? = null
        private set
    var onSelect: (String?) -> Unit = {}

    var slices: List<Slice> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    fun show(slice: Slice?) {
        selected = slice?.category?.name
        contentDescription = slice?.category?.label ?: context.getString(R.string.chart_title)
        invalidate()
    }

    private val radius get() = min(width, height) / 2f

    override fun onDraw(canvas: Canvas) {
        val total = slices.sumOf { it.cents }
        if (total == 0L) return
        val x = width / 2f
        val y = height / 2f
        val thickness = radius * 0.4f
        var start = -90f
        var chosen: Category? = null
        for ((category, cents) in slices) {
            val sweep = cents * 360f / total
            val isChosen = category.name == selected
            if (isChosen) chosen = category
            // La part choisie ressort, les autres sont un peu rentrées.
            val width = if (isChosen) thickness else thickness * 0.85f
            val r = radius - thickness + width / 2
            ring.color = category.color
            ring.strokeWidth = width
            canvas.drawArc(x - r, y - r, x + r, y + r, start, sweep, false, ring)
            start += sweep
        }

        val sp = resources.displayMetrics.density * resources.configuration.fontScale
        val room = (radius - thickness) * 1.8f
        if (chosen == null) {
            text.textSize = 13 * sp
            canvas.drawText(context.getString(R.string.chart_hint), x, y + text.textSize / 3, text)
        } else {
            text.textSize = 36 * sp
            canvas.drawText(chosen.emoji, x, y, text)
            text.textSize = 15 * sp
            val name = TextUtils.ellipsize(chosen.name, text, room, TextUtils.TruncateAt.END)
            canvas.drawText(name.toString(), x, y + 26 * sp, text)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val dx = event.x - width / 2f
            val dy = event.y - height / 2f
            // 0° en haut, dans le sens des aiguilles d'une montre, comme le dessin.
            val angle = (Math.toDegrees(atan2(dy, dx).toDouble()) + 450) % 360
            val index = sliceAt(slices.map { it.cents }, angle)
            val onRing = hypot(dx, dy) in radius * 0.6f..radius
            onSelect(if (onRing && index != null) slices[index].category.name else null)
            performClick()
        }
        return true
    }
}
