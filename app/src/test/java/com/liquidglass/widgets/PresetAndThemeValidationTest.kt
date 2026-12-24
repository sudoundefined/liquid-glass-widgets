package com.liquidglass.widgets

import com.liquidglass.widgets.core.data.GlassPresetSnapshot
import com.liquidglass.widgets.core.data.PresetValidator
import com.liquidglass.widgets.core.data.SavedGlassPreset
import com.liquidglass.widgets.core.data.WidgetCategory
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PresetAndThemeValidationTest {

    @Test
    fun presetRoundTripAndValidationPasses() {
        val original = SavedGlassPreset(
            id = "test_1",
            name = "Evening Frosted",
            state = GlassPresetSnapshot(
                theme = "aurora",
                material = "Frosted",
                finish = "Satin",
                opacity = 36,
                blur = 24,
                rounding = 22,
                accent = "Mint",
                autoNight = true
            )
        )
        val json = PresetValidator.encodeShareJson(original)
        val decoded = PresetValidator.parseAndValidate(json).getOrThrow()

        assertEquals("Evening Frosted", decoded.name)
        assertEquals("aurora", decoded.state.theme)
        assertEquals("Frosted", decoded.state.material)
        assertEquals("Satin", decoded.state.finish)
        assertEquals(36, decoded.state.opacity)
        assertEquals(24, decoded.state.blur)
        assertEquals(22, decoded.state.rounding)
        assertEquals("Mint", decoded.state.accent)
        assertTrue(decoded.state.autoNight)
    }

    @Test
    fun presetValidatorRejectsOutOfRangeAndInvalidJson() {
        assertTrue(PresetValidator.parseAndValidate("").isFailure)
        assertTrue(PresetValidator.parseAndValidate("{bad json").isFailure)
        val badOpacity = """
            {"name":"Too opaque","theme":"midnight","material":"Smoked","finish":"Frosted","opacity":99,"blur":20,"rounding":24}
        """.trimIndent()
        assertTrue(PresetValidator.parseAndValidate(badOpacity).isFailure)
        val badMaterial = """
            {"name":"Unknown","theme":"midnight","material":"Chrome","finish":"Frosted","opacity":30,"blur":20,"rounding":24}
        """.trimIndent()
        assertTrue(PresetValidator.parseAndValidate(badMaterial).isFailure)
    }

    @Test
    fun allEightMaterialsResolveWithValidAlpha() {
        GlassMaterial.entries.forEach { material ->
            val cfg = GlassStyleConfig(glassMaterial = material, preset = material.toLegacyPreset())
            val palette = GlassPaletteResolver.resolveInternal(cfg, systemDark = true)
            assertTrue("primary text alpha too low for $material", android.graphics.Color.alpha(palette.primaryText) > 200)
            if (material == GlassMaterial.CLEAR || material == GlassMaterial.PEARL) {
                assertFalse(palette.isDark)
            }
            if (material == GlassMaterial.SMOKED || material == GlassMaterial.OBSIDIAN) {
                assertTrue(palette.isDark)
            }
        }
    }

    @Test
    fun wallpaperAliasesAndRegistryFiltersWork() {
        assertEquals("sunset_prism", ProceduralWallpaperGenerator.findByKey("dusk").id)
        assertEquals("arctic_mist", ProceduralWallpaperGenerator.findByKey("arctic").id)
        assertTrue(ProceduralWallpaperGenerator.findByKey("arctic").isLight)
        assertEquals(29, WidgetRegistry.catalog.size)
        val favs = WidgetRegistry.filter(WidgetCategory.ALL, "", true, setOf("analog_clock", "uv_aqi"))
        assertEquals(2, favs.size)
    }

    @Test
    fun legacyAliasesAndMaterialSyncAndBackupValidatorWork() {
        assertEquals("digital_pill", WidgetRegistry.resolveByIdOrAlias("digital_pill_clock")?.id)
        assertEquals("flip_date", WidgetRegistry.resolveByIdOrAlias("flip_date_clock")?.id)
        assertEquals("five_day", WidgetRegistry.resolveByIdOrAlias("five_day_forecast")?.id)
        assertEquals(WidgetRegistry.catalog.size, WidgetRegistry.count)

        assertEquals(GlassMaterial.SMOKED, com.liquidglass.widgets.core.glass.GlassPreset.SMOKED_DARK.toGlassMaterial())
        assertEquals(GlassMaterial.CLEAR, com.liquidglass.widgets.core.glass.GlassPreset.LIQUID_CLEAR.toGlassMaterial())

        assertEquals(60L, com.liquidglass.widgets.core.data.SyncWorkers.effectiveIntervalMinutes(30, batterySaver = true))
        assertEquals(30L, com.liquidglass.widgets.core.data.SyncWorkers.effectiveIntervalMinutes(30, batterySaver = false))

        val validBackup = """
            {
              "version": 1,
              "snapshot": {"theme":"midnight","material":"Frosted","finish":"Frosted","opacity":28,"blur":26,"rounding":24},
              "appearance": "DARK",
              "dynamicColor": true,
              "widgetSize": "AUTO",
              "refreshMinutes": 60,
              "batterySaver": true,
              "city": "Mumbai",
              "useFahrenheit": false,
              "use24HourClock": true,
              "dateFormat": "EEE, MMM d",
              "baseCurrency": "INR",
              "targetCurrency": "USD",
              "bedsideMode": "Standard Dim",
              "bedsideEnabled": false,
              "bedsideQuickTile": true,
              "presets": []
            }
        """.trimIndent()
        val parsed = com.liquidglass.widgets.core.data.BackupValidator.parseAndValidate(validBackup).getOrThrow()
        assertEquals("Mumbai", parsed.city)
        assertFalse(parsed.proPreview)

        assertTrue(com.liquidglass.widgets.core.data.BackupValidator.parseAndValidate("{\"version\":99}").isFailure)
        assertTrue(com.liquidglass.widgets.core.data.BackupValidator.parseAndValidate("{bad").isFailure)

        listOf("smart_stack", "tasks", "notes", "pomodoro", "shortcuts_dock", "media_player", "agenda").forEach { id ->
            assertTrue("Missing P1 widget $id", WidgetRegistry.resolveByIdOrAlias(id) != null)
        }
        assertTrue(com.liquidglass.widgets.core.data.SmartStackConfig().slides.isNotEmpty())
        assertEquals(6, com.liquidglass.widgets.core.data.SmartStackConfig.ALL_SLIDES.size)
    }
}
