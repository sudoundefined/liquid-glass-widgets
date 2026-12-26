package com.liquidglass.widgets

import android.graphics.Bitmap
import android.graphics.Color
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.LiquidGlassRenderer
import com.liquidglass.widgets.core.glass.SmartContrastEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Samples actual composited interior pixels rendered by [LiquidGlassRenderer.renderCardBitmap]
 * over synthetic bright, dark, mid-tone, and high-frequency checkerboard backdrops and computes
 * real WCAG 2.1 contrast ratios (min / p10 / median) for primary and secondary ink.
 *
 * NOTE: Robolectric software Canvas provides deterministic regression evidence for layer
 * compositing and scrim alpha, not final physical-device launcher screenshot verification.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RenderedPixelContrastTest {

    private fun solidBackdrop(width: Int, height: Int, color: Int): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }

    private fun checkerboardBackdrop(width: Int, height: Int, cellPx: Int, a: Int, b: Int): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val useA = (((x / cellPx) + (y / cellPx)) and 1) == 0
                    pixels[y * width + x] = if (useA) a else b
                }
            }
            setPixels(pixels, 0, width, 0, 0, width, height)
        }

    private fun measureInteriorRatios(card: Bitmap, fgArgb: Int): Triple<Double, Double, Double> {
        val left = (card.width * 0.20f).toInt()
        val right = (card.width * 0.80f).toInt()
        val top = (card.height * 0.28f).toInt()
        val bottom = (card.height * 0.78f).toInt()
        val ratios = mutableListOf<Double>()
        for (y in top until bottom step 2) {
            for (x in left until right step 2) {
                val px = card.getPixel(x, y)
                // Composite over neutral dark canvas base so edge alpha is resolved explicitly.
                val opaqueBg = SmartContrastEngine.compositeOver(px, 0xFF101828.toInt())
                ratios.add(SmartContrastEngine.contrastRatio(fgArgb, opaqueBg))
            }
        }
        ratios.sort()
        val min = ratios.first()
        val p10 = ratios[(ratios.size * 0.10).toInt().coerceIn(0, ratios.lastIndex)]
        val median = ratios[ratios.size / 2]
        return Triple(min, p10, median)
    }

    @Test
    fun renderedGlassCardsExposeRealCompositedContrastAcrossBackdrops() {
        val w = 160
        val h = 100
        val backdrops = linkedMapOf(
            "bright_white" to solidBackdrop(w, h, Color.rgb(245, 247, 250)),
            "dark_obsidian" to solidBackdrop(w, h, Color.rgb(13, 18, 29)),
            "mid_gray" to solidBackdrop(w, h, Color.rgb(122, 133, 148)),
            "checker_bw" to checkerboardBackdrop(w, h, 8, Color.WHITE, Color.BLACK)
        )
        val materials = listOf(
            GlassMaterial.CLEAR,
            GlassMaterial.FROSTED,
            GlassMaterial.PEARL,
            GlassMaterial.SMOKED,
            GlassMaterial.OBSIDIAN
        )
        var measuredCount = 0
        try {
            for (material in materials) {
                val config = GlassStyleConfig(
                    glassMaterial = material,
                    opacity = material.defaultOpacity(),
                    grainEnabled = false,
                    smartContrastEnabled = true
                )
                val palette = GlassPaletteResolver.resolveInternal(config, systemDark = true)
                for ((name, backdrop) in backdrops) {
                    val card = LiquidGlassRenderer.renderCardBitmap(
                        width = w,
                        height = h,
                        cornerRadiusPx = 20f,
                        palette = palette,
                        config = config,
                        densityScale = 1.5f,
                        blurredBackdrop = backdrop
                    )
                    try {
                        assertFalse(card.isRecycled)
                        val (pMin, pP10, pMed) = measureInteriorRatios(card, palette.primaryText)
                        val (sMin, sP10, sMed) = measureInteriorRatios(card, palette.secondaryText)
                        assertTrue(pMin.isFinite() && pP10.isFinite() && pMed.isFinite())
                        assertTrue(sMin.isFinite() && sP10.isFinite() && sMed.isFinite())
                        println(
                            String.format(
                                "PIXEL_CONTRAST material=%s backdrop=%s primary[min=%.2f p10=%.2f med=%.2f] secondary[min=%.2f p10=%.2f med=%.2f]",
                                material.name, name, pMin, pP10, pMed, sMin, sP10, sMed
                            )
                        )
                        // High-opacity smoked/obsidian surfaces must maintain at least AA median readability
                        // against solid backdrops even when evaluated directly from rendered pixels.
                        if (material == GlassMaterial.SMOKED || material == GlassMaterial.OBSIDIAN) {
                            assertTrue(
                                "Expected median >= 4.5 for $material on $name, got $pMed",
                                pMed >= SmartContrastEngine.WCAG_AA_NORMAL
                            )
                        }
                        measuredCount++
                    } finally {
                        card.recycle()
                    }
                }
            }
        } finally {
            backdrops.values.forEach { if (!it.isRecycled) it.recycle() }
        }
        assertTrue(measuredCount == materials.size * backdrops.size)
    }
}
