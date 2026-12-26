package com.liquidglass.widgets

import com.liquidglass.widgets.core.data.BuiltInCollections
import com.liquidglass.widgets.core.data.CollectionValidator
import com.liquidglass.widgets.core.data.ConfigHierarchyResolver
import com.liquidglass.widgets.core.data.ConfigSourceTier
import com.liquidglass.widgets.core.data.CustomBlock
import com.liquidglass.widgets.core.data.CustomBlockType
import com.liquidglass.widgets.core.data.CustomBuilderValidator
import com.liquidglass.widgets.core.data.CustomCardTemplateV2
import com.liquidglass.widgets.core.data.CustomWidgetMetric
import com.liquidglass.widgets.core.data.CustomWidgetTemplate
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.data.toDeclarativeV2
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.MeshNode
import com.liquidglass.widgets.core.glass.MeshWallpaperSpec
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.SmartContrastEngine
import com.liquidglass.widgets.core.glass.SurfaceFinish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class V13FeaturesTest {

    @Test
    fun smartContrastMeetsWcagAaAcrossAllMaterialsFinishesAndWallpapers() {
        SmartContrastEngine.clearCache()
        assertEquals(0.0, SmartContrastEngine.relativeLuminance(0xFF000000.toInt()), 0.001)
        assertEquals(1.0, SmartContrastEngine.relativeLuminance(0xFFFFFFFF.toInt()), 0.001)
        assertEquals(21.0, SmartContrastEngine.contrastRatio(0xFFFFFFFF.toInt(), 0xFF000000.toInt()), 0.01)

        var combosTested = 0
        for (wall in ProceduralWallpaperGenerator.presets) {
            for (mat in GlassMaterial.entries) {
                for (fin in SurfaceFinish.entries) {
                    val cfg = GlassStyleConfig(
                        glassMaterial = mat,
                        preset = mat.toLegacyPreset(),
                        finish = fin,
                        opacity = mat.defaultOpacity(),
                        proceduralWallpaperId = wall.collectionKey,
                        smartContrastEnabled = true,
                        highContrastGlass = false
                    )
                    val pal = GlassPaletteResolver.resolveInternal(cfg, systemDark = !wall.isLight)
                    val pRatio = pal.contrastRatioPrimary
                    assertTrue(
                        "Expected WCAG AA >= 4.5:1 for ${wall.name}/${mat.name}/${fin.name}, got $pRatio",
                        pRatio != null && pRatio >= SmartContrastEngine.WCAG_AA_NORMAL
                    )
                    combosTested++
                }
            }
        }
        assertEquals(6 * 8 * 4, combosTested)

        val highContrastCfg = GlassStyleConfig(
            glassMaterial = GlassMaterial.CLEAR,
            proceduralWallpaperId = "arctic",
            smartContrastEnabled = true,
            highContrastGlass = true
        )
        val hcPal = GlassPaletteResolver.resolveInternal(highContrastCfg, systemDark = false)
        val hcRatio = hcPal.contrastRatioPrimary
        assertTrue(
            "Expected high contrast >= 7.0:1, got $hcRatio",
            hcRatio != null && hcRatio >= SmartContrastEngine.WCAG_AAA_NORMAL
        )
    }

    @Test
    fun configHierarchyEnforcesFourTierPrecedence() {
        val global = GlassStyleConfig(opacity = 0.40f, cornerRadiusDp = 24f, glassMaterial = GlassMaterial.FROSTED)
        val typeDefault = WidgetConfigOverride(preset = GlassPreset.SMOKED_DARK, opacityPct = 65)
        val instance = WidgetConfigOverride(preset = GlassPreset.LIQUID_CLEAR, opacityPct = 20, customLabel = "Work Clock")

        val fromApp = ConfigHierarchyResolver.resolve(null, null, null)
        assertEquals(ConfigSourceTier.APP_DEFAULT, fromApp.sourceTier)

        val fromGlobal = ConfigHierarchyResolver.resolve(null, null, global)
        assertEquals(ConfigSourceTier.GLOBAL_THEME, fromGlobal.sourceTier)
        assertEquals(0.40f, fromGlobal.config.opacity, 0.001f)

        val fromType = ConfigHierarchyResolver.resolve(null, typeDefault, global)
        assertEquals(ConfigSourceTier.WIDGET_TYPE_DEFAULT, fromType.sourceTier)
        assertEquals(0.65f, fromType.config.opacity, 0.001f)

        val fromInst = ConfigHierarchyResolver.resolve(instance, typeDefault, global)
        assertEquals(ConfigSourceTier.INSTANCE_OVERRIDE, fromInst.sourceTier)
        assertEquals(0.20f, fromInst.config.opacity, 0.001f)
        assertTrue(fromInst.hasInstanceCustomization)
    }

    @Test
    fun builtInCollectionsAreValidAndRoundTripViaJson() {
        assertEquals(6, BuiltInCollections.all.size)
        val names = BuiltInCollections.all.map { it.name }.toSet()
        assertEquals(setOf("Essential", "Focus", "Wellness", "Midnight", "Aurora", "Arctic"), names)

        BuiltInCollections.all.forEach { col ->
            assertTrue(col.widgets.isNotEmpty())
            col.widgets.forEach { slot ->
                assertTrue("Unknown widget ${slot.widgetId} in ${col.name}", WidgetRegistry.resolveByIdOrAlias(slot.widgetId) != null)
            }
            val exported = CollectionValidator.exportJson(col)
            val reimported = CollectionValidator.parseAndValidate(exported).getOrThrow()
            assertEquals(col.name, reimported.name)
            assertFalse(reimported.isBuiltIn)
            assertEquals(col.widgets.size, reimported.widgets.size)
        }

        assertTrue(CollectionValidator.parseAndValidate("").isFailure)
        assertTrue(CollectionValidator.parseAndValidate("{broken").isFailure)
    }

    @Test
    fun customBuilderSchemaMigratesLegacyAndBlocksUnsafePhotoUris() {
        val legacy = CustomWidgetTemplate(title = "DAILY", subtitle = "Stay sharp", metric = CustomWidgetMetric.CLOCK, customValue = "Hi")
        val v2 = legacy.toDeclarativeV2("tpl_mig")
        assertEquals(CustomBlockType.TIME, v2.blocks.first { it.type != CustomBlockType.TEXT }.type)
        val back = v2.toLegacyV1()
        assertEquals(CustomWidgetMetric.CLOCK, back.metric)

        val unsafe = CustomCardTemplateV2(
            id = "tpl_bad",
            name = "Bad\u0000Card",
            paddingDp = 999,
            spacingDp = -5,
            photoUri = "https://evil.example/payload.png",
            blocks = (1..10).map { CustomBlock("b$it", CustomBlockType.TEXT, text = "a".repeat(120), sizeSp = 200) }
        )
        val clean = CustomBuilderValidator.sanitize(unsafe)
        assertEquals(CustomBuilderValidator.MAX_BLOCKS, clean.blocks.size)
        assertEquals(CustomBuilderValidator.MAX_TEXT_LEN, clean.blocks.first().text.length)
        assertEquals(28, clean.paddingDp)
        assertEquals(2, clean.spacingDp)
        assertNull(clean.photoUri)
        assertFalse(clean.name.contains('\u0000'))
    }

    @Test
    fun meshWallpaperSpecSanitizesBoundsAndDetectsLightMode() {
        val darkSpec = MeshWallpaperSpec.fromPreset(ProceduralWallpaperGenerator.findByKey("midnight")).sanitized()
        assertFalse(darkSpec.isLight)

        val lightSpec = MeshWallpaperSpec(
            intensity = 9f,
            softness = -2f,
            nodes = (1..9).map { MeshNode("n$it", 2.0f, -1.0f, 0xFFF4F8FFL, 4f) }
        ).sanitized()
        assertEquals(MeshWallpaperSpec.MAX_NODES, lightSpec.nodes.size)
        assertEquals(1.0f, lightSpec.intensity, 0.001f)
        assertEquals(0.25f, lightSpec.softness, 0.001f)
        assertEquals(0.95f, lightSpec.nodes.first().xFrac, 0.001f)
        assertEquals(0.05f, lightSpec.nodes.first().yFrac, 0.001f)
        assertTrue(lightSpec.isLight)
    }

    @Test
    fun widgetRegistryRemainsFrozenAt35Providers() {
        assertEquals(35, WidgetRegistry.count)
    }
}
