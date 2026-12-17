package com.kidsos.launcher.ui.home

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.google.android.material.color.MaterialColors

/**
 * Friendly rounded progress ring for the "Time left today" home widget.
 */
class TimeRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var progress: Float = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = MaterialColors.getColor(
            this@TimeRingView,
            com.google.android.material.R.attr.colorSecondaryContainer,
            0xFFC8F7E5.toInt()
        )
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = MaterialColors.getColor(
            this@TimeRingView,
            com.google.android.material.R.attr.colorSecondary,
            0xFF2EB88A.toInt()
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val stroke = width * 0.14f
        trackPaint.strokeWidth = stroke
        fillPaint.strokeWidth = stroke
        val pad = stroke / 2f + 2f
        val rect = RectF(pad, pad, width - pad, height - pad)
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)
        canvas.drawArc(rect, -90f, 360f * progress, false, fillPaint)
    }
}
