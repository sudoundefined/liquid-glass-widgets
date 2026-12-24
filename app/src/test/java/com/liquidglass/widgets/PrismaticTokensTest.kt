package com.liquidglass.widgets

import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.SurfaceFinish
import com.liquidglass.widgets.studio.PrismaticColors
import com.liquidglass.widgets.studio.PrismaticGlassTokens
import com.liquidglass.widgets.studio.PrismaticRadius
import com.liquidglass.widgets.studio.PrismaticSize
import com.liquidglass.widgets.studio.PrismaticSpace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class PrismaticTokensTest {

    private fun luminance(color: androidx.compose.ui.graphics.Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Double {
        val l1 = luminance(fg)
        val l2 = luminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun solidContrastPairsMeetWcagAA() {
        val dark = PrismaticColors.Dark
        assertTrue("Dark ink/bg", contrast(dark.onBackground, dark.background) >= 4.5)
        assertTrue("Dark sub/surface", contrast(dark.onSurfaceVariant, dark.surface) >= 4.5)
        assertTrue("Dark onPrimary/primary", contrast(dark.onPrimary, dark.primary) >= 4.5)
        assertTrue("Dark onPrimaryContainer", contrast(dark.onPrimaryContainer, dark.primaryContainer) >= 4.5)
        assertTrue("Dark success/surface", contrast(dark.success, dark.surface) >= 4.5)
        assertTrue("Dark warning/surface", contrast(dark.warning, dark.surface) >= 4.5)
        assertTrue("Dark error/surface", contrast(dark.error, dark.surface) >= 4.5)
        assertTrue("Dark info/surface", contrast(dark.info, dark.surface) >= 4.5)

        val light = PrismaticColors.Light
        assertTrue("Light ink/bg", contrast(light.onBackground, light.background) >= 4.5)
        assertTrue("Light sub/surface", contrast(light.onSurfaceVariant, light.surface) >= 4.5)
        assertTrue("Light onPrimary/primary", contrast(light.onPrimary, light.primary) >= 4.5)
        assertTrue("Light onPrimaryContainer", contrast(light.onPrimaryContainer, light.primaryContainer) >= 4.5)
        assertTrue("Light success/surface", contrast(light.success, light.surface) >= 4.5)
        assertTrue("Light warning/surface", contrast(light.warning, light.surface) >= 4.5)
        assertTrue("Light error/surface", contrast(light.error, light.surface) >= 4.5)
        assertTrue("Light info/surface", contrast(light.info, light.surface) >= 4.5)
    }

    @Test
    fun materialAndFinishTokensMatchEnums() {
        assertEquals(8, PrismaticGlassTokens.materials.size)
        assertEquals(4, PrismaticGlassTokens.finishes.size)
        assertEquals(6, PrismaticGlassTokens.wallpapers.size)
        assertEquals(4, PrismaticGlassTokens.widgetSizes.size)

        GlassMaterial.entries.forEach { mat ->
            val t = PrismaticGlassTokens.material(mat)
            assertEquals("opacity mismatch for $mat", t.opacity, mat.defaultOpacity(), 0.001f)
            assertEquals("blur mismatch for $mat", t.blurDp, mat.defaultBlurDp())
            assertEquals("rim mismatch for $mat", t.rimAlpha, mat.defaultRimAlpha(), 0.001f)
        }
        SurfaceFinish.entries.forEach { fin ->
            val t = PrismaticGlassTokens.finish(fin)
            assertEquals("specular mismatch for $fin", t.specular, fin.defaultSpecular(), 0.001f)
            assertEquals("grain mismatch for $fin", t.grain, fin.defaultGrain(), 0.001f)
        }
        assertEquals(48f, PrismaticSize.touchMinimum.value, 0.01f)
        assertEquals(20f, PrismaticRadius.card.value, 0.01f)
        assertEquals(16f, PrismaticSpace.lg.value, 0.01f)
    }

    @Test
    fun prismaticFontsBoundToBundledVariableResources() {
        val display = com.liquidglass.widgets.studio.PrismaticFonts.Display
        val body = com.liquidglass.widgets.studio.PrismaticFonts.Body
        assertTrue(display is androidx.compose.ui.text.font.FontListFontFamily)
        assertTrue(body is androidx.compose.ui.text.font.FontListFontFamily)
        assertEquals(2, (display as androidx.compose.ui.text.font.FontListFontFamily).fonts.size)
        assertEquals(5, (body as androidx.compose.ui.text.font.FontListFontFamily).fonts.size)
    }
}
