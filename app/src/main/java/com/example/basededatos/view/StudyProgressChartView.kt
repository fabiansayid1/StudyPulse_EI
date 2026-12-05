package com.example.basededatos.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.basededatos.R
import kotlin.math.min

/** Gráfica circular de avance real: tareas completadas frente a pendientes. */
class StudyProgressChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(12f); strokeCap = Paint.Cap.ROUND }
    private val progress = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(12f); strokeCap = Paint.Cap.ROUND }
    private val mainText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = dp(23f); typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD) }
    private val subText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = dp(11f) }
    private var completed = 0
    private var pending = 0

    fun submit(completedCount: Int, pendingCount: Int) {
        completed = completedCount.coerceAtLeast(0)
        pending = pendingCount.coerceAtLeast(0)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val dark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val centerX = width * .25f
        val centerY = height * .5f
        val radius = min(height * .34f, width * .18f)
        track.color = if (dark) 0xFF39465A.toInt() else 0xFFE7EDF5.toInt()
        progress.color = ContextCompat.getColor(context, R.color.blue)
        mainText.color = if (dark) 0xFFF1F5FB.toInt() else 0xFF1E293B.toInt()
        subText.color = if (dark) 0xFFB0BBCB.toInt() else 0xFF667085.toInt()
        val rect = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        canvas.drawArc(rect, -90f, 360f, false, track)
        val total = completed + pending
        val sweep = if (total == 0) 0f else 360f * completed / total
        if (sweep > 0f) canvas.drawArc(rect, -90f, sweep, false, progress)
        val percent = if (total == 0) 0 else (completed * 100f / total).toInt()
        canvas.drawText("$percent%", centerX, centerY + dp(8f), mainText)
        canvas.drawText("completado", centerX, centerY + dp(25f), subText)

        val legendX = width * .49f
        val top = height * .34f
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = dp(13f); color = mainText.color }
        val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = dp(18f); typeface = android.graphics.Typeface.DEFAULT_BOLD; color = mainText.color }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        dot.color = progress.color
        canvas.drawCircle(legendX, top, dp(5f), dot)
        canvas.drawText("Completadas", legendX + dp(15f), top + dp(4f), label)
        canvas.drawText(completed.toString(), legendX + dp(15f), top + dp(28f), countPaint)
        dot.color = if (dark) 0xFF68758A.toInt() else 0xFFCBD5E1.toInt()
        canvas.drawCircle(legendX, top + dp(55f), dp(5f), dot)
        canvas.drawText("Pendientes", legendX + dp(15f), top + dp(59f), label)
        canvas.drawText(pending.toString(), legendX + dp(15f), top + dp(83f), countPaint)
    }

    private fun dp(value: Float) = value * resources.displayMetrics.density
}
