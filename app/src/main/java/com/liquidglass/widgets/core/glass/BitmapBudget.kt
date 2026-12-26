package com.liquidglass.widgets.core.glass

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Caps individual widget surfaces. Aggregate RemoteViews/launcher memory and
 * Binder behavior still require device testing.
 */
object BitmapBudget {
    const val MAX_WIDGET_DIMENSION_PX = 820
    const val MAX_WIDGET_PIXELS = 340_000L // ~1.36 MB raw ARGB_8888 ceiling

    data class Dimensions(val width: Int, val height: Int)

    fun computeSafeSize(requestedWidthDp: Float, requestedHeightDp: Float, density: Float): Dimensions {
        val safeDpW = (requestedWidthDp.takeIf { it.isFinite() } ?: 160f).coerceIn(72f, 460f)
        val safeDpH = (requestedHeightDp.takeIf { it.isFinite() } ?: 110f).coerceIn(60f, 460f)
        val scale = (density.takeIf { it.isFinite() } ?: 2f).coerceIn(1.5f, 2.75f)
        var pxW = (safeDpW * scale).toInt()
        var pxH = (safeDpH * scale).toInt()

        val maxSide = max(pxW, pxH)
        if (maxSide > MAX_WIDGET_DIMENSION_PX) {
            val factor = MAX_WIDGET_DIMENSION_PX.toFloat() / maxSide
            pxW = (pxW * factor).toInt()
            pxH = (pxH * factor).toInt()
        }

        val totalPixels = pxW.toLong() * pxH.toLong()
        if (totalPixels > MAX_WIDGET_PIXELS) {
            val factor = sqrt(MAX_WIDGET_PIXELS.toDouble() / totalPixels.toDouble()).toFloat()
            pxW = (pxW * factor).toInt()
            pxH = (pxH * factor).toInt()
        }

        return Dimensions(width = pxW.coerceAtLeast(120), height = pxH.coerceAtLeast(100))
    }

    fun estimatedBytes(width: Int, height: Int): Long = width.toLong() * height.toLong() * 4L
}
