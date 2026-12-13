package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Typeface
import kotlin.math.roundToInt

/**
 * Renders a crisp anti-aliased Cal AI-style circular calorie progress ring onto a [Bitmap]
 * for use inside home screen widget [android.widget.RemoteViews].
 */
object CalorieRingRenderer {

    private const val COLOR_TRACK = 0xFFE5EEF9.toInt()
    private const val COLOR_NAVY = 0xFF14346B.toInt()
    private const val COLOR_ROYAL = 0xFF2563EB.toInt()
    private const val COLOR_SKY = 0xFF0EA5E9.toInt()
    private const val COLOR_INK = 0xFF0E1B36.toInt()
    private const val COLOR_MUTED = 0xFF5A6D8C.toInt()

    fun render(consumed: Int, target: Int, sizePx: Int = 240): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeTarget = target.coerceAtLeast(1)
        val rawFraction = consumed.toFloat() / safeTarget.toFloat()
        val sweepFraction = rawFraction.coerceIn(0f, 1f)
        val percent = (rawFraction * 100f).roundToInt().coerceIn(0, 999)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val strokeWidth = sizePx * 0.115f
        val pad = strokeWidth / 2f + sizePx * 0.04f
        val oval = RectF(pad, pad, sizePx - pad, sizePx - pad)

        // Track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            color = COLOR_TRACK
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        // Progress arc (navy -> royal blue -> sky cyan starting at 12 o'clock)
        if (sweepFraction > 0.005f) {
            val gradient = SweepGradient(
                cx,
                cy,
                intArrayOf(COLOR_NAVY, COLOR_ROYAL, COLOR_SKY, COLOR_NAVY),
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
            val sweepAngle = (sweepFraction * 360f).coerceAtLeast(6f)
            canvas.drawArc(oval, -90f, sweepAngle, false, progressPaint)
        }

        // Center percentage text
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (rawFraction >= 1f) COLOR_ROYAL else COLOR_INK
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.105f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val percentText = "%$percent"
        val subText = if (rawFraction >= 1f) "hedef" else "hedefe"

        val valueFm = valuePaint.fontMetrics
        val valueCenterOffset = -(valueFm.ascent + valueFm.descent) / 2f
        canvas.drawText(percentText, cx, cy + valueCenterOffset - sizePx * 0.05f, valuePaint)
        canvas.drawText(subText, cx, cy + sizePx * 0.145f, labelPaint)

        return bitmap
    }
}
