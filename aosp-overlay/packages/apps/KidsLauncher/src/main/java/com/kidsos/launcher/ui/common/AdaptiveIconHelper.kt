package com.kidsos.launcher.ui.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.google.android.material.color.MaterialColors

/**
 * Facade delegating uniform Kids OS squircle theming to KidsIconThemer and rendering folder icons.
 */
object AdaptiveIconHelper {

    fun createUniformAppIcon(
        context: Context,
        rawIcon: Drawable?,
        useThemedIcon: Boolean = true,
        sizeDp: Int = 56,
        packageName: String = "app"
    ): Drawable {
        return KidsIconThemer.getThemedAppIcon(context, packageName, sizeDp)
    }

    fun createFolderPreviewIcon(
        context: Context,
        childIcons: List<Drawable>,
        sizeDp: Int = 56
    ): Drawable {
        val px = dpToPx(context, sizeDp)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(0f, 0f, px.toFloat(), px.toFloat())
        val corner = px * 0.30f

        val bgColor = MaterialColors.getColor(
            context,
            com.google.android.material.R.attr.colorSurfaceContainerHigh,
            0xFFE1EDF8.toInt()
        )
        val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            alpha = 238
        }
        val path = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        canvas.drawPath(path, platePaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = px * 0.035f
            color = 0x88FFFFFF.toInt()
        }
        canvas.drawPath(path, borderPaint)

        val miniSize = (px * 0.30f).toInt()
        val gap = (px * 0.08f).toInt()
        val start = (px - (miniSize * 2 + gap)) / 2

        for (i in 0 until minOf(4, childIcons.size)) {
            val row = i / 2
            val col = i % 2
            val left = start + col * (miniSize + gap)
            val top = start + row * (miniSize + gap)
            val d = childIcons[i].constantState?.newDrawable()?.mutate() ?: childIcons[i]
            d.setBounds(left, top, left + miniSize, top + miniSize)
            d.draw(canvas)
        }
        return BitmapDrawable(context.resources, bmp)
    }

    fun dpToPx(context: Context, dp: Int): Int =
        (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
}
