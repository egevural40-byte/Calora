package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Typeface
import kotlin.math.roundToInt

/**
 * Renders a crisp anti-aliased vibrant circular calorie progress ring onto a [Bitmap]
 * for use inside the Calora home screen widget.
 */
object CalorieRingRenderer {

    private const val COLOR_TRACK = 0xFFFFECE6.toInt()
    private const val COLOR_CORAL = 0xFFFF5A36.toInt()
    private const val COLOR_ORANGE = 0xFFFF8A3D.toInt()
    private const val COLOR_GREEN = 0xFF00C875.toInt()
    private const val COLOR_INK = 0xFF101828.toInt()
    private const val COLOR_MUTED = 0xFF5D6B82.toInt()

    fun render(consumed: Int, target: Int, sizePx: Int = 240): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeTarget = target.coerceAtLeast(1)
        val rawFraction = consumed.toFloat() / safeTarget.toFloat()
        val sweepFraction = rawFraction.coerceIn(0f, 1f)
        val percent = (rawFraction * 100f).roundToInt().coerceIn(0, 999)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val strokeWidth = sizePx * 0.12f
        val pad = strokeWidth / 2f + sizePx * 0.04f
        val oval = RectF(pad, pad, sizePx - pad, sizePx - pad)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            color = COLOR_TRACK
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        if (sweepFraction > 0.005f) {
            val gradient = SweepGradient(
                cx,
                cy,
                intArrayOf(COLOR_CORAL, COLOR_ORANGE, COLOR_GREEN, COLOR_CORAL),
                floatArrayOf(0f, 0.45f, 0.85f, 1f)
            )
            val matrix = Matrix().apply { setRotate(-90f, cx, cy) }
            gradient.setLocalMatrix(matrix)

            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                strokeCap = Paint.Cap.ROUND
                shader = gradient
            }
            val sweepAngle = (sweepFraction * 360f).coerceAtLeast(8f)
            canvas.drawArc(oval, -90f, sweepAngle, false, progressPaint)
        }

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (rawFraction >= 1f) COLOR_GREEN else COLOR_INK
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val valueFm = valuePaint.fontMetrics
        val valueCenterOffset = -(valueFm.ascent + valueFm.descent) / 2f
        canvas.drawText("%$percent", cx, cy + valueCenterOffset - sizePx * 0.05f, valuePaint)
        canvas.drawText("hedefe", cx, cy + sizePx * 0.145f, labelPaint)

        return bitmap
    }
}
