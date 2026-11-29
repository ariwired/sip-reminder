package br.ari.agua

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View

/**
 * Gráfico de barras dos últimos dias, com uma linha tracejada na meta. A barra
 * do último dia (hoje) usa a cor principal cheia; as demais, a mesma cor mais
 * clara. As cores vêm dos recursos, então seguem o modo claro ou escuro.
 */
class WeekChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Bar(val label: String, val ml: Int)

    private var bars: List<Bar> = emptyList()
    private var goal: Int = 0

    private val density = resources.displayMetrics.density
    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.primary) }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.track) }
    private val goalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text_muted)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        pathEffect = DashPathEffect(floatArrayOf(6 * density, 4 * density), 0f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text_muted)
        textSize = sp(11f)
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text)
        textSize = sp(10f)
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    /** Define as barras (da mais antiga para hoje) e a meta, e redesenha. */
    fun setData(bars: List<Bar>, goal: Int) {
        this.bars = bars
        this.goal = goal
        contentDescription = "Últimos ${bars.size} dias: " +
            bars.joinToString("; ") { "${it.label} ${it.ml} ml" } + ". Meta $goal ml."
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return

        val labelH = 18 * density
        val valueH = 14 * density
        val top = paddingTop + valueH
        val bottom = height - paddingBottom - labelH
        val chartH = bottom - top
        val left = paddingLeft.toFloat()
        val slot = (width - paddingLeft - paddingRight) / bars.size.toFloat()
        val barW = slot * 0.55f
        val radius = 4 * density
        val max = maxOf(goal, bars.maxOf { it.ml }, 1) * 1.1f

        bars.forEachIndexed { i, bar ->
            val cx = left + slot * i + slot / 2
            rect.set(cx - barW / 2, top, cx + barW / 2, bottom)
            canvas.drawRoundRect(rect, radius, radius, trackPaint)

            if (bar.ml > 0) {
                val h = chartH * bar.ml / max
                rect.set(cx - barW / 2, bottom - h, cx + barW / 2, bottom)
                barPaint.alpha = if (i == bars.lastIndex) 255 else 150
                canvas.drawRoundRect(rect, radius, radius, barPaint)
                canvas.drawText(shortMl(bar.ml), cx, bottom - h - 4 * density, valuePaint)
            }
            canvas.drawText(bar.label, cx, height - paddingBottom - 4 * density, labelPaint)
        }

        if (goal > 0) {
            val y = bottom - chartH * goal / max
            canvas.drawLine(left, y, width - paddingRight.toFloat(), y, goalPaint)
        }
    }

    private fun shortMl(ml: Int): String =
        if (ml >= 1000) String.format(java.util.Locale.ROOT, "%.1fL", ml / 1000f).replace('.', ',') else "$ml"
}
