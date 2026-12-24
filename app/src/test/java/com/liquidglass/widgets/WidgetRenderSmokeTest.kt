package com.liquidglass.widgets

import android.graphics.Color
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.LiquidGlassRenderer
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.WeatherGlyph
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetSizeClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class WidgetRenderSmokeTest {

    @Test
    fun rendersAllGlassPresetsAndGauges() {
        GlassPreset.entries.forEach { preset ->
            val cfg = GlassStyleConfig(preset = preset)
            val palette = GlassPaletteResolver.resolveInternal(cfg, systemDark = true)
            val card = LiquidGlassRenderer.renderCardBitmap(
                width = 360, height = 180, cornerRadiusPx = 48f,
                palette = palette, config = cfg, splitCrease = true
            )
            assertEquals(360, card.width)
            assertEquals(180, card.height)
            assertTrue(card.byteCount > 0)
        }

        val palette = GlassPaletteResolver.resolveInternal(GlassStyleConfig(), systemDark = true)
        assertEquals(140, CanvasGaugeRenderer.renderRing(140, 0.72f, "72%", "BAT", Color.GREEN, Color.CYAN, palette).width)
        assertEquals(140, CanvasGaugeRenderer.renderRing(140, 0.78f, "78%", "CHG", Color.GREEN, Color.CYAN, palette, filledCore = true).width)
        assertEquals(320, CanvasGaugeRenderer.renderSunArc(320, 120, 0.6f, true, palette).width)
        assertEquals(180, CanvasGaugeRenderer.renderTempRangeBar(180, 18, 15f, 32f, 18f, 29f, 25f, palette).width)
        assertEquals(200, CanvasGaugeRenderer.renderAnalogClockDial(200, palette).width)
        assertEquals(320, CanvasGaugeRenderer.renderAqiScaleBar(320, 24, 42, palette).width)
        assertEquals(320, CanvasGaugeRenderer.renderMiniBarChart(320, 48, listOf(20f, 45f, 80f, 60f, 95f), Color.CYAN, palette).width)
        assertEquals(96, AppleStyleIconSet.renderWeatherGlyph(WeatherGlyph.PARTLY_CLOUDY_DAY, 96).width)
        assertEquals(360, ProceduralWallpaperGenerator.generate("midnight_glass", 360, 720).width)
    }

    @Test
    fun sizeClassificationAndFallbackDrawablesWork() {
        assertEquals(WidgetSizeClass.COMPACT_SQUARE, BaseGlassWidgetProvider.classifySize(160f, 140f))
        assertEquals(WidgetSizeClass.COMPACT_STRIP, BaseGlassWidgetProvider.classifySize(280f, 72f))
        assertEquals(WidgetSizeClass.EXPANDED_WIDE, BaseGlassWidgetProvider.classifySize(280f, 150f))

        // Smoked glass stays dark high-contrast even over Arctic light wallpaper
        val smokedOnArctic = GlassStyleConfig(
            glassMaterial = GlassMaterial.SMOKED,
            preset = GlassMaterial.SMOKED.toLegacyPreset(),
            proceduralWallpaperId = "arctic_mist"
        )
        val smokedPalette = GlassPaletteResolver.resolveInternal(smokedOnArctic, systemDark = false)
        assertTrue(smokedPalette.isDark)
        assertEquals(R.drawable.bg_glass_smoked, BaseGlassWidgetProvider.fallbackDrawableFor(smokedOnArctic, smokedPalette))

        // Adaptive glass over Arctic wallpaper uses light glass + dark ink
        val adaptiveOnArctic = GlassStyleConfig(
            glassMaterial = GlassMaterial.ADAPTIVE,
            proceduralWallpaperId = "arctic_mist"
        )
        val arcticPalette = GlassPaletteResolver.resolveInternal(adaptiveOnArctic, systemDark = true)
        assertFalse(arcticPalette.isDark)
        assertEquals(R.drawable.bg_glass_clear, BaseGlassWidgetProvider.fallbackDrawableFor(adaptiveOnArctic, arcticPalette))
    }
}
