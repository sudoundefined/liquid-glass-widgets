package com.liquidglass.widgets

import android.graphics.Color
import com.liquidglass.widgets.core.data.ConfigHierarchyResolver
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.SmartContrastEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GalleryGlassTest {
    @Test fun instanceCanOptInAndResetWithoutLosingContent() {
        val global = GlassStyleConfig(wallpaperUri = "content://example/photo")
        val type = WidgetConfigOverride(opacityPct = 60)
        val old = WidgetConfigOverride(cornerRadiusDp = 12, customLabel = "Desk", textScalePct = 110,
            instanceCityName = "Pune", flipModeOverride = "DATE", photoUris = listOf("content://example/photo"))
        val selected = old.withGalleryStyle()
        assertEquals(old.withoutVisualOverrides(), selected.withoutVisualOverrides())
        assertTrue(GalleryGlass.matches(ConfigHierarchyResolver.resolve(selected, type, global).config))
        assertFalse(GalleryGlass.matches(ConfigHierarchyResolver.resolve(selected.withoutVisualOverrides(), type, global).config))
        assertFalse(GalleryGlass.matches(GlassStyleConfig(highContrastGlass = true)))
        assertFalse(GalleryGlass.matches(GlassStyleConfig(opacity = 0.50f)))
    }

    @Test fun squareWideAndStripHaveRoundedCornersAndReadableInk() {
        val palette = GalleryGlass.palette(GlassPaletteResolver.resolveInternal(GlassStyleConfig(), systemDark = false))
        for ((w, h) in listOf(160 to 160, 320 to 160, 320 to 80)) {
            val card = GalleryGlass.render(w, h, 1f)
            assertEquals(0, Color.alpha(card.getPixel(0, 0)))
            for (x in 2..8) for (y in 2..8) {
                val pixel = card.getPixel(x * w / 10, y * h / 10)
                assertEquals(255, Color.alpha(pixel))
                for (ink in listOf(palette.primaryText, palette.secondaryText, palette.accentColor)) {
                    assertTrue(SmartContrastEngine.contrastRatio(ink, pixel) >= 4.5)
                }
            }
        }
    }

    @Test fun emptySeriesDoesNotDrawSampleBars() {
        val palette = GalleryGlass.palette(GlassPaletteResolver.resolveInternal(GlassStyleConfig(), systemDark = true))
        val chart = CanvasGaugeRenderer.renderMiniBarChart(112, 96, listOf(0f, 8f), palette.accentColor, palette)
        assertEquals(0, Color.alpha(chart.getPixel(24, 92)))
        assertEquals(palette.accentColor, chart.getPixel(84, 48))
    }
}
