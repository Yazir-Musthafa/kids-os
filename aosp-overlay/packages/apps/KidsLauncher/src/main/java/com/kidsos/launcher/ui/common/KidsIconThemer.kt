package com.kidsos.launcher.ui.common

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.kidsos.launcher.R
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Step 3: Kids OS Icon-Theming Engine.
 * Redraws every app icon (preinstalled or newly installed) into a uniform rounded-squircle
 * with a deterministic cheerful plate, soft inner highlight/shadow bevel, and app glyph.
 */
object KidsIconThemer {

    const val ACTION_RETHEME_ICONS = "com.kidsos.launcher.RETHEME_ICONS"

    private val PLATE_PALETTE = intArrayOf(
        0xFF62B6FF.toInt(), // Sky Blue
        0xFFFFD15C.toInt(), // Sunny Yellow
        0xFFFF8680.toInt(), // Coral
        0xFF5ED6AC.toInt(), // Mint
        0xFFB197FC.toInt(), // Lavender
        0xFFFFA96B.toInt(), // Peach
        0xFF5CD6E5.toInt(), // Aqua
        0xFFF78FB3.toInt()  // Berry
    )

    private val memoryCache = ConcurrentHashMap<String, Drawable>()

    fun clearCache(context: Context) {
        memoryCache.clear()
        val dir = cacheDir(context)
        dir.listFiles()?.forEach { it.delete() }
    }

    fun invalidatePackage(context: Context, packageName: String) {
        memoryCache.keys.filter { it.startsWith("$packageName:") }.forEach { memoryCache.remove(it) }
        cacheDir(context).listFiles()?.filter { it.name.startsWith("${safeKey(packageName)}_") }?.forEach { it.delete() }
    }

    fun getThemedAppIcon(
        context: Context,
        packageName: String,
        sizeDp: Int = 56
    ): Drawable {
        val key = "$packageName:$sizeDp"
        memoryCache[key]?.let { return it }

        val diskFile = File(cacheDir(context), "${safeKey(packageName)}_$sizeDp.png")
        if (diskFile.exists()) {
            BitmapFactory.decodeFile(diskFile.absolutePath)?.let { bmp ->
                val drawable = BitmapDrawable(context.resources, bmp)
                memoryCache[key] = drawable
                return drawable
            }
        }

        val customOverride = customIconForPackage(packageName)
        val bmp = if (customOverride != null) {
            renderSquircleBadgeBitmap(
                context = context,
                plateColor = customOverride.second,
                glyphDrawable = ContextCompat.getDrawable(context, customOverride.first),
                tintGlyph = null,
                sizePx = dpToPx(context, sizeDp),
                glyphScale = 0.64f
            )
        } else {
            val raw = try {
                context.packageManager.getApplicationIcon(packageName)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
            renderThirdPartyPackageBitmap(context, packageName, raw, dpToPx(context, sizeDp))
        }

        try {
            FileOutputStream(diskFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (_: Exception) {
        }

        val result = BitmapDrawable(context.resources, bmp)
        memoryCache[key] = result
        return result
    }

    fun getBuiltInTileIcon(
        context: Context,
        tileId: String,
        sizeDp: Int = 56
    ): Drawable {
        val key = "builtin:$tileId:$sizeDp"
        memoryCache[key]?.let { return it }

        val (res, color) = when (tileId) {
            "tile_videos" -> R.drawable.ic_kids_videos to 0xFFFF8680.toInt()
            "tile_games" -> R.drawable.ic_kids_games to 0xFFFFD15C.toInt()
            "tile_library" -> R.drawable.ic_kids_library to 0xFF5ED6AC.toInt()
            "tile_tasks" -> R.drawable.ic_kids_tasks to 0xFF62B6FF.toInt()
            "tool_parent" -> R.drawable.ic_kids_parent to 0xFFB197FC.toInt()
            "tool_teacher" -> R.drawable.ic_kids_teacher to 0xFFFFA96B.toInt()
            "tool_settings" -> R.drawable.ic_kids_settings to 0xFF5CD6E5.toInt()
            else -> R.drawable.ic_kids_tasks to 0xFF62B6FF.toInt()
        }

        val bmp = renderSquircleBadgeBitmap(
            context = context,
            plateColor = color,
            glyphDrawable = ContextCompat.getDrawable(context, res),
            tintGlyph = null,
            sizePx = dpToPx(context, sizeDp),
            glyphScale = 0.64f
        )
        val result = BitmapDrawable(context.resources, bmp)
        memoryCache[key] = result
        return result
    }

    private fun customIconForPackage(packageName: String): Pair<Int, Int>? = when (packageName) {
        "com.kidsos.kidveo" -> R.drawable.ic_kids_videos to 0xFF62B6FF.toInt()
        "com.android.camera2", "com.android.camera" -> R.drawable.ic_kids_camera to 0xFF5CD6E5.toInt()
        "com.android.calculator2", "com.google.android.calculator" -> R.drawable.ic_kids_calculator to 0xFFFFA96B.toInt()
        "com.kidsos.settings" -> R.drawable.ic_kids_settings to 0xFF62B6FF.toInt()
        else -> null
    }

    private fun renderThirdPartyPackageBitmap(
        context: Context,
        packageName: String,
        rawIcon: Drawable?,
        sizePx: Int
    ): Bitmap {
        val plateColor = plateColorForPackage(packageName)
        if (rawIcon == null) {
            return renderSquircleBadgeBitmap(
                context = context,
                plateColor = plateColor,
                glyphDrawable = ContextCompat.getDrawable(context, R.drawable.ic_kids_games),
                tintGlyph = null,
                sizePx = sizePx,
                glyphScale = 0.58f
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && rawIcon is AdaptiveIconDrawable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val mono = rawIcon.monochrome
                if (mono != null) {
                    return renderSquircleBadgeBitmap(
                        context = context,
                        plateColor = plateColor,
                        glyphDrawable = mono,
                        tintGlyph = Color.WHITE,
                        sizePx = sizePx,
                        glyphScale = 0.72f
                    )
                }
            }
            val fg = rawIcon.foreground
            if (fg != null) {
                return renderSquircleBadgeBitmap(
                    context = context,
                    plateColor = plateColor,
                    glyphDrawable = fg,
                    tintGlyph = null,
                    sizePx = sizePx,
                    glyphScale = 0.82f
                )
            }
        }

        return renderSquircleBadgeBitmap(
            context = context,
            plateColor = plateColor,
            glyphDrawable = rawIcon,
            tintGlyph = null,
            sizePx = sizePx,
            glyphScale = 0.62f
        )
    }

    private fun renderSquircleBadgeBitmap(
        context: Context,
        plateColor: Int,
        glyphDrawable: Drawable?,
        tintGlyph: Int?,
        sizePx: Int,
        glyphScale: Float
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val corner = sizePx * 0.30f
        val squirclePath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }

        // Solid cheerful plate
        val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = plateColor }
        canvas.drawPath(squirclePath, platePaint)

        // Soft inner top highlight & bottom bevel
        canvas.save()
        canvas.clipPath(squirclePath)
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.055f
            color = Color.argb(72, 255, 255, 255)
        }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + sizePx * 0.015f, rect.right, rect.bottom + sizePx * 0.06f),
            corner,
            corner,
            highlightPaint
        )
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.055f
            color = Color.argb(38, 0, 0, 0)
        }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top - sizePx * 0.06f, rect.right, rect.bottom - sizePx * 0.015f),
            corner,
            corner,
            shadowPaint
        )

        // App glyph centered cleanly inside squircle
        if (glyphDrawable != null) {
            val g = glyphDrawable.constantState?.newDrawable()?.mutate() ?: glyphDrawable.mutate()
            if (tintGlyph != null) {
                val wrapped = DrawableCompat.wrap(g)
                DrawableCompat.setTint(wrapped, tintGlyph)
            }
            val glyphPx = (sizePx * glyphScale).toInt()
            val pad = (sizePx - glyphPx) / 2
            g.setBounds(pad, pad, pad + glyphPx, pad + glyphPx)
            g.draw(canvas)
        }
        canvas.restore()
        return bmp
    }

    fun plateColorForPackage(packageName: String): Int {
        val idx = abs(packageName.hashCode()) % PLATE_PALETTE.size
        return PLATE_PALETTE[idx]
    }

    private fun cacheDir(context: Context): File {
        return File(context.cacheDir, "kids_themed_icons_v2").apply { mkdirs() }
    }

    private fun safeKey(pkg: String): String = pkg.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    private fun dpToPx(context: Context, dp: Int): Int =
        (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
}
