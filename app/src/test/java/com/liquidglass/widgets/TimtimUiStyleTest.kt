package com.liquidglass.widgets

import androidx.compose.ui.graphics.Color
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.StudioUiStyle
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.studio.TimtimColors
import com.liquidglass.widgets.studio.packMixedSpanRows
import com.liquidglass.widgets.studio.primaryDisplaySize
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimtimUiStyleTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun legacyStudioUiPrefsDefaultsToPrismaticStyle() {
        val decoded = json.decodeFromString<StudioUiPrefs>("""{"onboardingDone":true}""")
        assertEquals(StudioUiStyle.PRISMATIC.key, decoded.uiStyle)
        assertEquals(StudioUiStyle.PRISMATIC, StudioUiStyle.fromKey(decoded.uiStyle))
        assertEquals(StudioUiStyle.PRISMATIC, StudioUiStyle.fromKey("UNKNOWN_STYLE"))
        assertEquals(StudioUiStyle.TIMTIM, StudioUiStyle.fromKey("timtim"))
    }

    @Test
    fun timtimThemeAccentsAreOpaqueAndContrastWithCta() {
        val keys = listOf("midnight", "arctic", "aurora", "emerald", "forest", "sunset", "sakura", "obsidian")
        keys.forEach { key ->
            val dark = TimtimColors.accentForTheme(key, dark = true)
            val light = TimtimColors.accentForTheme(key, dark = false)
            assertEquals(1f, dark.alpha, 0.001f)
            assertEquals(1f, light.alpha, 0.001f)
        }
        assertTrue(relativeContrast(TimtimColors.DarkCtaBg, TimtimColors.DarkCtaFg) >= 12.0)
        assertTrue(relativeContrast(TimtimColors.LightCtaBg, TimtimColors.LightCtaFg) >= 12.0)
    }

    @Test
    fun mixedSpanGridPreservesAll35WidgetsWithoutDropsOrDuplicates() {
        val catalog = WidgetRegistry.catalog
        assertEquals(35, catalog.size)

        val singleRows = packMixedSpanRows(catalog, allowMultiColumn = false)
        assertEquals(35, singleRows.size)
        assertTrue(singleRows.all { it.size == 1 })

        val mixedRows = packMixedSpanRows(catalog, allowMultiColumn = true)
        val flattened = mixedRows.flatten()
        assertEquals(35, flattened.size)
        assertEquals(catalog.map { it.id }, flattened.map { it.id })

        mixedRows.forEach { row ->
            assertTrue("Row size must be 1 or 2", row.size in 1..2)
            if (row.size == 2) {
                assertTrue(row.all { primaryDisplaySize(it) == "2×2" })
            }
        }
    }

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun relativeContrast(a: Color, b: Color): Double {
        val l1 = maxOf(luminance(a), luminance(b))
        val l2 = minOf(luminance(a), luminance(b))
        return (l1 + 0.05) / (l2 + 0.05)
    }
}
