package com.kidsos.launcher.ui.drawer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.google.android.material.color.MaterialColors

/**
 * Right-edge A-Z fast scroller bar for the All Apps drawer.
 */
class AlphabetFastScrollerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val letters = ('A'..'Z').map { it.toString() }
    private var selectedIndex = -1

    var onLetterSelected: ((letter: String, yFraction: Float, active: Boolean) -> Unit)? = null

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 11f * resources.displayMetrics.density
        color = MaterialColors.getColor(
            this@AlphabetFastScrollerView,
            com.google.android.material.R.attr.colorOnSurfaceVariant,
            0xFF5A6678.toInt()
        )
    }

    private val activePaint = Paint(textPaint).apply {
        isFakeBoldText = true
        color = MaterialColors.getColor(
            this@AlphabetFastScrollerView,
            com.google.android.material.R.attr.colorPrimary,
            0xFF0B57D0.toInt()
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (height <= 0) return
        val step = height.toFloat() / letters.size
        val cx = width / 2f
        for (i in letters.indices) {
            val paint = if (i == selectedIndex) activePaint else textPaint
            val cy = step * i + step / 2f - (paint.descent() + paint.ascent()) / 2f
            canvas.drawText(letters[i], cx, cy, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val frac = (event.y / height.coerceAtLeast(1)).coerceIn(0f, 0.999f)
                val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                if (idx != selectedIndex || event.actionMasked == MotionEvent.ACTION_DOWN) {
                    selectedIndex = idx
                    invalidate()
                }
                onLetterSelected?.invoke(letters[idx], frac, true)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val prev = selectedIndex.coerceAtLeast(0)
                selectedIndex = -1
                invalidate()
                onLetterSelected?.invoke(letters[prev], 0f, false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
