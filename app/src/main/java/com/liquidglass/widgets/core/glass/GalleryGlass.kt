package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

/** The launcher's default glass. Draw only the surface, never the example content. */
internal object GalleryGlass {
    private val defaults = GlassStyleConfig()
    fun matches(config: GlassStyleConfig) = config == defaults

    val mint = 0xFFAAF5DA.toInt()
    val blue = 0xFFAACEFF.toInt()
    val lilac = 0xFFC7BCFF.toInt()
    val gold = 0xFFFED699.toInt()
    val rose = 0xFFFFB9D4.toInt()
    val ink = 0xFF132A34.toInt()
    private val top = 0xFF354758.toInt()
    private val center = 0xFF1C253B.toInt()
    private val bottom = 0xFF25243F.toInt()

    fun palette(base: GlassPalette) = base.copy(
        isDark = true, fillTop = top, fillMid = center, fillBottom = bottom,
        primaryText = 0xFFFAFBFF.toInt(), secondaryText = 0xFFCED9EB.toInt(),
        tertiaryText = 0xFFB9C9E1.toInt(), accentColor = mint, accentSecondary = blue,
        trackColor = 0x27FFFFFF, pillSurface = 0x1BFFFFFF, contrastScrimColor = Color.TRANSPARENT,
        contrastRatioPrimary = null, contrastRatioSecondary = null, contrastRatioAccent = null,
        effectiveBgArgb = null
    )

    fun render(width: Int, height: Int, scale: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = width.toFloat()
        val h = height.toFloat()
        val short = minOf(w, h)
        val stroke = (short * 0.017f).coerceIn(1f, 5f)
        val inset = stroke * 0.5f
        val bounds = RectF(inset, inset, w - inset, h - inset)
        val radius = when {
            w >= h * 2.7f -> short * 0.45f
            else -> minOf(short * 0.19f, 28f * scale)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(bounds, radius, radius, Path.Direction.CW) })
        paint.shader = LinearGradient(0f, 0f, w, h, intArrayOf(top, center, bottom),
            floatArrayOf(0f, 0.49f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(bounds, paint)
        fun glow(x: Float, y: Float, r: Float, argb: Int) {
            paint.shader = RadialGradient(w * x, h * y, short * r,
                argb, argb and 0x00FFFFFF, Shader.TileMode.CLAMP)
            canvas.drawRect(bounds, paint)
        }
        glow(0.12f, 0.04f, 0.91f, 0x2F6DE8C1)
        glow(0.88f, 0.89f, 0.82f, 0x449B8EFF)
        glow(0.88f, 0f, 0.68f, 0x304F87DA)
        canvas.restore()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.shader = LinearGradient(0f, 0f, w, h,
            intArrayOf(0xB5FFFFFF.toInt(), 0x20FFFFFF, 0x77D0CCFF), floatArrayOf(0f, 0.54f, 1f),
            Shader.TileMode.CLAMP)
        canvas.drawRoundRect(bounds, radius, radius, paint)
        return bitmap
    }
}
