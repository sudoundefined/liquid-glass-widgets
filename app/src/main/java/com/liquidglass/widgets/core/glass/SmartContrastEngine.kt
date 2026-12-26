package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure contrast decision produced by [SmartContrastEngine] and cached to avoid
 * recomputing luminance across Studio previews and RemoteViews widget renders.
 */
data class ContrastDecision(
    val backdropLuminance: Double,
    val isLightBackdrop: Boolean,
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val tertiaryTextColor: Int,
    val scrimColor: Int,
    val scrimAlpha: Float,
    val contrastRatioPrimary: Double,
    val contrastRatioSecondary: Double = 0.0,
    val contrastRatioAccent: Double? = null,
    val effectiveBgArgb: Int = 0xFF13223E.toInt()
) {
    val meetsWcagAa: Boolean get() = contrastRatioPrimary >= SmartContrastEngine.WCAG_AA_NORMAL
    val meetsSecondaryAa: Boolean get() = contrastRatioSecondary >= SmartContrastEngine.WCAG_AA_NORMAL
}

/**
 * Glasora Smart Contrast Engine (Phase 3 / v1.3.1):
 * - WCAG 2.1 relative luminance & contrast ratio computation
 * - Automatic light/dark ink selection against composited glass + wallpaper color
 * - Adaptive scrim solver targeting >= 4.5:1 normal text contrast (7.0:1 in High-Contrast mode)
 * - Measures primary, secondary, and optional accent contrast against the final composited surface
 * - Bounded LRU cache with zero additional wallpaper permissions required
 */
object SmartContrastEngine {

    const val WCAG_AA_NORMAL = 4.5
    const val WCAG_AA_LARGE = 3.0
    const val WCAG_AAA_NORMAL = 7.0

    val LIGHT_INK_PRIMARY: Int = 0xFFF7FAFF.toInt()
    val LIGHT_INK_SECONDARY: Int = 0xFFD7E5F4.toInt()
    val LIGHT_INK_TERTIARY: Int = 0xCCF0F6FF.toInt()

    val DARK_INK_PRIMARY: Int = 0xFF0E253B.toInt()
    val DARK_INK_SECONDARY: Int = 0xFF23425E.toInt()
    val DARK_INK_TERTIARY: Int = 0xCC2C4C68.toInt()

    private val decisionCache = LruCache<String, ContrastDecision>(128)

    /** WCAG 2.1 sRGB channel linearization + relative luminance [0.0..1.0]. */
    fun relativeLuminance(argb: Int): Double {
        val r = linearizeChannel(((argb ushr 16) and 0xFF) / 255.0)
        val g = linearizeChannel(((argb ushr 8) and 0xFF) / 255.0)
        val b = linearizeChannel((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearizeChannel(c: Double): Double =
        if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    /** Estimated contrast of foreground composited over an opaque representative background. */
    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val l1 = relativeLuminance(compositeOver(fgArgb, bgArgb))
        val l2 = relativeLuminance(bgArgb)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    /** Composites [fgArgb] over [bgArgb] using standard source-over alpha blending. */
    fun compositeOver(fgArgb: Int, bgArgb: Int): Int {
        val alpha = ((fgArgb ushr 24) and 0xFF) / 255.0
        val inv = 1.0 - alpha
        val r = (((fgArgb ushr 16) and 0xFF) * alpha + ((bgArgb ushr 16) and 0xFF) * inv).toInt().coerceIn(0, 255)
        val g = (((fgArgb ushr 8) and 0xFF) * alpha + ((bgArgb ushr 8) and 0xFF) * inv).toInt().coerceIn(0, 255)
        val b = ((fgArgb and 0xFF) * alpha + (bgArgb and 0xFF) * inv).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** Samples an imported or procedural bitmap sparsely to compute average luminance. */
    fun sampleBitmapLuminance(bitmap: Bitmap): Double {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return 0.12
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 12).coerceAtLeast(1)
        var sum = 0.0
        var count = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                sum += relativeLuminance(bitmap.getPixel(x, y))
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count > 0) sum / count else 0.12
    }

    /** Computes average luminance from a [WallpaperPreset] without allocating a Bitmap. */
    fun presetLuminance(preset: WallpaperPreset): Double {
        val samples = listOf(preset.baseStart, preset.baseEnd, preset.orb1, preset.orb2, preset.orb3)
        return samples.map { relativeLuminance(it) }.average()
    }

    /** Computes representative background RGB from a [MeshWallpaperSpec] without allocating a Bitmap. */
    fun meshAverageRgb(spec: MeshWallpaperSpec): Int {
        val safe = spec.sanitized()
        val colors = buildList {
            add(safe.baseStartArgb.toInt())
            add(safe.baseEndArgb.toInt())
            safe.nodes.forEach { add(it.colorArgb.toInt()) }
        }
        return averageRgb(colors)
    }

    fun isLightBackdropColor(opaqueBgArgb: Int): Boolean = relativeLuminance(opaqueBgArgb) > 0.42

    fun resolveDecision(
        backdropArgb: Int,
        glassFillArgb: Int,
        readabilityProtection: Boolean,
        highContrastGlass: Boolean,
        accentArgb: Int? = null
    ): ContrastDecision {
        val key = "$backdropArgb:$glassFillArgb:${if (readabilityProtection) 1 else 0}:${if (highContrastGlass) 1 else 0}:${accentArgb ?: 0}"
        synchronized(decisionCache) {
            decisionCache.get(key)?.let { return it }
        }

        val targetPrimary = if (highContrastGlass) WCAG_AAA_NORMAL else WCAG_AA_NORMAL
        val targetSecondary = WCAG_AA_NORMAL
        val compositedBase = compositeOver(glassFillArgb, backdropArgb)
        val baseLum = relativeLuminance(compositedBase)

        val lightRatio = contrastRatio(LIGHT_INK_PRIMARY, compositedBase)
        val darkRatio = contrastRatio(DARK_INK_PRIMARY, compositedBase)
        val preferLightInk = lightRatio >= darkRatio

        val primary = if (preferLightInk) LIGHT_INK_PRIMARY else DARK_INK_PRIMARY
        val secondary = if (preferLightInk) LIGHT_INK_SECONDARY else DARK_INK_SECONDARY
        val tertiary = if (preferLightInk) LIGHT_INK_TERTIARY else DARK_INK_TERTIARY

        val scrimBaseRgb = if (preferLightInk) 0x071224 else 0xF5F9FF
        var bestAlpha = if (highContrastGlass) 0.42f else 0f
        var effectiveBg = if (bestAlpha > 0f) {
            compositeOver(((bestAlpha * 255f).toInt().coerceIn(0, 255) shl 24) or scrimBaseRgb, compositedBase)
        } else {
            compositedBase
        }
        var bestRatio = contrastRatio(primary, effectiveBg)
        var bestSecRatio = contrastRatio(secondary, effectiveBg)

        if (readabilityProtection || highContrastGlass) {
            var alpha = bestAlpha
            while (alpha <= 0.84f) {
                val scrimArgb = ((alpha * 255f).toInt().coerceIn(0, 255) shl 24) or scrimBaseRgb
                val candidateBg = compositeOver(scrimArgb, compositedBase)
                val pRatio = contrastRatio(primary, candidateBg)
                val sRatio = contrastRatio(secondary, candidateBg)
                bestAlpha = alpha
                effectiveBg = candidateBg
                bestRatio = pRatio
                bestSecRatio = sRatio
                if (pRatio >= targetPrimary && sRatio >= targetSecondary) break
                alpha += 0.06f
            }
        }

        val accentRatio = accentArgb?.let { contrastRatio(it, effectiveBg) }
        val scrimColor = ((bestAlpha * 255f).toInt().coerceIn(0, 255) shl 24) or scrimBaseRgb
        val decision = ContrastDecision(
            backdropLuminance = baseLum,
            isLightBackdrop = !preferLightInk,
            primaryTextColor = primary,
            secondaryTextColor = secondary,
            tertiaryTextColor = tertiary,
            scrimColor = scrimColor,
            scrimAlpha = bestAlpha,
            contrastRatioPrimary = bestRatio,
            contrastRatioSecondary = bestSecRatio,
            contrastRatioAccent = accentRatio,
            effectiveBgArgb = effectiveBg
        )
        synchronized(decisionCache) {
            decisionCache.put(key, decision)
        }
        return decision
    }

    fun clearCache() {
        synchronized(decisionCache) { decisionCache.evictAll() }
    }

    /** Convenience helper blending two RGB colors using integer channels (JVM-safe without android.graphics.Color.rgb). */
    fun averageRgb(colors: List<Int>): Int {
        if (colors.isEmpty()) return Color.parseColor("#13223E")
        var r = 0
        var g = 0
        var b = 0
        colors.forEach { c ->
            r += (c ushr 16) and 0xFF
            g += (c ushr 8) and 0xFF
            b += c and 0xFF
        }
        val n = colors.size
        return (0xFF shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
    }
}
