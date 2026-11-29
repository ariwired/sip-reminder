package br.ari.agua

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import java.time.LocalDate
import java.time.YearMonth

/**
 * Calendário de um mês, com semana começando no domingo. Cada dia é pintado
 * conforme [History.level]: sem cor (sem registro), fraco (< 50% da meta),
 * médio (50–99%) e cheio com ✓ (meta atingida). Hoje tem contorno; dias
 * futuros ficam apagados e não respondem ao toque.
 */
class MonthCalendarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    /** Chamado ao tocar em um dia até hoje. */
    var onDayClick: ((LocalDate) -> Unit)? = null

    private var month: YearMonth = YearMonth.now()
    private var today: LocalDate = LocalDate.now()
    private var totals: Map<String, Int> = emptyMap()
    private var goal: Int = 0
    private var cells: List<LocalDate?> = History.monthCells(month)

    private val density = resources.displayMetrics.density
    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

    private val primary = context.getColor(R.color.primary)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val todayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primary
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
    }
    private val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text_muted)
        textSize = sp(12f)
        textAlign = Paint.Align.CENTER
    }
    private val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(14f)
        textAlign = Paint.Align.CENTER
    }
    private val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(10f)
        textAlign = Paint.Align.CENTER
    }
    private val textColor = context.getColor(R.color.text)
    private val mutedColor = context.getColor(R.color.text_muted)
    private val onPrimary = context.getColor(R.color.on_primary)
    private val trackColor = context.getColor(R.color.track)
    private val rect = RectF()

    private val weekdays = arrayOf("D", "S", "T", "Q", "Q", "S", "S")
    private val headerH get() = 24 * density

    fun setData(month: YearMonth, totals: Map<String, Int>, goal: Int, today: LocalDate = LocalDate.now()) {
        val rowsChanged = History.monthCells(month).size != cells.size
        this.month = month
        this.totals = totals
        this.goal = goal
        this.today = today
        this.cells = History.monthCells(month)
        val atGoal = cells.count { it != null && History.level(totals[it.toString()] ?: 0, goal) == 3 }
        val withData = cells.count { it != null && (totals[it.toString()] ?: 0) > 0 }
        contentDescription = "Calendário de $month: $withData dias com registro, $atGoal com a meta atingida."
        if (rowsChanged) requestLayout()
        invalidate()
    }

    private fun cellSize(): Float = (width - paddingLeft - paddingRight) / 7f

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val cell = (w - paddingLeft - paddingRight) / 7f
        val rows = cells.size / 7
        val h = (paddingTop + paddingBottom + headerH + rows * cell).toInt()
        setMeasuredDimension(w, resolveSize(h, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cell = cellSize()
        val left = paddingLeft.toFloat()
        val top = paddingTop.toFloat()

        for (i in 0 until 7) {
            canvas.drawText(weekdays[i], left + cell * i + cell / 2, top + headerH * 0.7f, headerPaint)
        }

        val inset = 3 * density
        val radius = 8 * density
        cells.forEachIndexed { index, date ->
            if (date == null) return@forEachIndexed
            val col = index % 7
            val row = index / 7
            val x = left + col * cell
            val y = top + headerH + row * cell
            rect.set(x + inset, y + inset, x + cell - inset, y + cell - inset)

            val future = date.isAfter(today)
            val level = if (future) 0 else History.level(totals[date.toString()] ?: 0, goal)
            fillPaint.color = if (level == 0) trackColor else primary
            fillPaint.alpha = when (level) {
                0 -> if (future) 60 else 255
                1 -> 80
                2 -> 160
                else -> 255
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)
            if (date == today) canvas.drawRoundRect(rect, radius, radius, todayPaint)

            val color = when {
                future -> mutedColor
                level == 3 -> onPrimary
                else -> textColor
            }
            dayPaint.color = color
            dayPaint.alpha = if (future) 120 else 255
            val cx = rect.centerX()
            val textY = if (level == 3) rect.centerY() else rect.centerY() + dayPaint.textSize / 3
            canvas.drawText(date.dayOfMonth.toString(), cx, textY, dayPaint)
            if (level == 3) {
                checkPaint.color = color
                canvas.drawText("✓", cx, rect.centerY() + checkPaint.textSize + 2 * density, checkPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) return true
        if (event.action != MotionEvent.ACTION_UP) return super.onTouchEvent(event)
        val cell = cellSize()
        val col = ((event.x - paddingLeft) / cell).toInt()
        val row = ((event.y - paddingTop - headerH) / cell).toInt()
        if (col !in 0..6 || row < 0 || event.y < paddingTop + headerH) return true
        val date = cells.getOrNull(row * 7 + col) ?: return true
        if (!date.isAfter(today)) {
            performClick()
            onDayClick?.invoke(date)
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()
}
