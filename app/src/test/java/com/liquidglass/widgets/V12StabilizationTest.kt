package com.liquidglass.widgets

import android.appwidget.AppWidgetManager
import com.liquidglass.widgets.core.billing.ProCatalog
import com.liquidglass.widgets.core.data.BackupValidator
import com.liquidglass.widgets.core.data.BatteryAccessory
import com.liquidglass.widgets.core.data.CurrencySnapshot
import com.liquidglass.widgets.core.data.DataState
import com.liquidglass.widgets.core.data.DataStateResolver
import com.liquidglass.widgets.core.data.HydrationState
import com.liquidglass.widgets.core.data.PomodoroState
import com.liquidglass.widgets.core.data.PresetValidator
import com.liquidglass.widgets.core.data.RamStats
import com.liquidglass.widgets.core.data.StepRepository
import com.liquidglass.widgets.core.data.StorageStats
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.data.WeatherSnapshot
import com.liquidglass.widgets.core.data.WidgetOwnershipValidator
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.StudioViewModel
import com.liquidglass.widgets.widgets.time.WorldClockWidget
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
class V12StabilizationTest {

    @Test
    fun noFabricatedDefaultsInCoreModels() {
        val currency = CurrencySnapshot()
        assertNull(currency.rate)
        assertFalse(currency.hasData)
        assertEquals(DataState.UNAVAILABLE, currency.status().state)

        val hydration = HydrationState()
        assertEquals(0, hydration.consumedMl)

        val battery = BatteryAccessory("Phone", levelPct = null)
        assertFalse(battery.isAvailable)

        val storage = StorageStats(null, null)
        assertFalse(storage.isAvailable)
        assertEquals(0L, storage.freeBytes)

        val ram = RamStats(null, null)
        assertFalse(ram.isAvailable)
        assertEquals(0L, ram.availableBytes)
    }

    @Test
    fun weatherParserRejectsMissingTemperatureInsteadOfFabricating() {
        val badJson = """{"current":{"relative_humidity_2m":50}}"""
        val result = runCatching {
            WeatherRepository.parseForecastAndAqi("TestCity", badJson, null)
        }
        assertTrue(result.isFailure)
    }

    @Test
    fun weatherCacheIdentityInvalidatesOnLocationChange() {
        val now = 1_000_000L
        val keyA = WeatherRepository.cityLocationKey("Bengaluru", 12.97, 77.59)
        val keyB = WeatherRepository.cityLocationKey("Mumbai", 19.07, 72.87)
        val cached = WeatherSnapshot(
            cityName = "Bengaluru",
            currentTempC = 25.0,
            updatedAtMs = now - 60_000L,
            locationKey = keyA
        )
        assertTrue(WeatherRepository.isCacheValidForLocation(cached, keyA, now))
        assertFalse(WeatherRepository.isCacheValidForLocation(cached, keyB, now))
        assertFalse(WeatherRepository.isCacheValidForLocation(cached.copy(locationKey = ""), keyA, now))
    }

    @Test
    fun dataStateResolverCoversAllFiveStates() {
        val now = 10_000_000L
        assertEquals(DataState.FRESH, DataStateResolver.resolve(true, now - 1000L, 60_000L, true, null, now).state)
        assertEquals(DataState.STALE, DataStateResolver.resolve(true, now - 120_000L, 60_000L, true, null, now).state)
        assertEquals(DataState.STALE, DataStateResolver.resolve(true, now - 1000L, 60_000L, true, "Timeout", now).state)
        assertEquals(DataState.UNAVAILABLE, DataStateResolver.resolve(false, 0L, 60_000L, true, null, now).state)
        assertEquals(DataState.ERROR, DataStateResolver.resolve(false, 0L, 60_000L, true, "HTTP 503", now).state)
        assertEquals(DataState.PERMISSION_REQUIRED, DataStateResolver.resolve(false, 0L, 60_000L, false, "Denied", now).state)
    }

    @Test
    fun backupValidatorEnforcesBoundsSanitizationAndVersioning() {
        val oversized = "{${"a".repeat(BackupValidator.MAX_BACKUP_CHARS + 10)}}"
        assertTrue(BackupValidator.parseAndValidate(oversized).isFailure)

        val v1Json = """
            {
              "name": "My\u0000 Backup",
              "version": 1,
              "snapshot": {"theme":"dusk","material":"Adaptive","finish":"Frosted","opacity":30,"blur":20,"rounding":24,"accent":"INVALID"},
              "appearance": "DARK",
              "dynamicColor": true,
              "widgetSize": "AUTO",
              "refreshMinutes": 30,
              "batterySaver": false,
              "city": "Pune",
              "useFahrenheit": false,
              "use24HourClock": true,
              "dateFormat": "BAD_FMT",
              "baseCurrency": "ZZZ",
              "targetCurrency": "EUR",
              "bedsideMode": "Extra Dim",
              "bedsideEnabled": true,
              "bedsideQuickTile": true,
              "presets": [
                {"id":"dup","name":"One","state":{"theme":"midnight","material":"Clear","finish":"Crystal","opacity":20,"blur":10,"rounding":20}},
                {"id":"dup","name":"Two","state":{"theme":"aurora","material":"Smoked","finish":"Frosted","opacity":50,"blur":24,"rounding":24}}
              ]
            }
        """.trimIndent()
        val parsed = BackupValidator.parseAndValidate(v1Json).getOrThrow()
        assertEquals("sunset", parsed.snapshot.theme)
        assertEquals("Dynamic", parsed.snapshot.accent)
        assertEquals("EEE, MMM d", parsed.dateFormat)
        assertEquals("USD", parsed.baseCurrency)
        assertEquals(2, parsed.presets.map { it.id }.toSet().size)
        assertFalse(parsed.proPreview)

        val futureJson = v1Json.replace("\"version\": 1", "\"version\": 99")
        assertTrue(BackupValidator.parseAndValidate(futureJson).isFailure)
    }

    @Test
    fun presetValidatorRejectsOversizedAndSanitizesAccent() {
        val huge = "x".repeat(PresetValidator.MAX_PRESET_CHARS + 5)
        assertTrue(PresetValidator.parseAndValidate(huge).isFailure)

        val valid = """{"name":"Ocean","theme":"arctic","material":"Clear","finish":"Crystal","opacity":20,"blur":12,"rounding":24,"accent":"unknown"}"""
        val preset = PresetValidator.parseAndValidate(valid).getOrThrow()
        assertEquals("Dynamic", preset.state.accent)
    }

    @Test
    fun worldClockFormatsHalfHourOffsetsAccurately() {
        assertEquals("UTC", WorldClockWidget.formatUtcOffset("Z"))
        assertEquals("UTC+05:30", WorldClockWidget.formatUtcOffset("+05:30"))
        assertEquals("UTC-04", WorldClockWidget.formatUtcOffset("-04:00"))
        assertEquals("UTC+09:30", WorldClockWidget.formatUtcOffset("+09:30"))
    }

    @Test
    fun stepBaselineResetAfterBootPreservesSameDayStepsAndResetsNewDay() {
        val (sameDate, sameBase, sameSteps) = StepRepository.computeDailySteps(
            storedDate = "2026-12-26",
            storedBaseline = -1L,
            storedToday = 1200L,
            todayDate = "2026-12-26",
            rawCounterValue = 50L
        )
        assertEquals("2026-12-26", sameDate)
        assertEquals(50L, sameBase)
        assertEquals(1200L, sameSteps)

        val (nextDate, nextBase, nextSteps) = StepRepository.computeDailySteps(
            storedDate = "2026-12-25",
            storedBaseline = -1L,
            storedToday = 1200L,
            todayDate = "2026-12-26",
            rawCounterValue = 50L
        )
        assertEquals("2026-12-26", nextDate)
        assertEquals(50L, nextBase)
        assertEquals(0L, nextSteps)
    }

    @Test
    fun pomodoroRemainingPrefersElapsedRealtime() {
        val state = PomodoroState(
            running = true,
            isBreak = false,
            remainingMs = 60_000L,
            endEpochMs = 9_999_999_999L,
            endElapsedMs = 150_000L
        )
        assertEquals(50_000L, state.computeRemainingMs(nowEpochMs = 1_000L, nowElapsedMs = 100_000L))
    }

    @Test
    fun dynamicAccentUsesProvidedMaterialYouColor() {
        val customAccent = 0xFFDC7850.toInt()
        val cfg = GlassStyleConfig(glassMaterial = GlassMaterial.ADAPTIVE, accentKey = "Dynamic")
        val palette = GlassPaletteResolver.resolveInternal(cfg, systemDark = true, accent = customAccent)
        assertEquals(customAccent, palette.accentColor)
    }

    @Test
    fun studioViewModelSupportsNonDestructiveDraftAndMultiStepUndoRedo() {
        val vm = StudioViewModel()
        val base = GlassStyleConfig(opacity = 0.28f, blurRadiusPx = 24f)
        vm.syncPersistedBaseline(base)
        assertFalse(vm.state.value.isDirty)

        vm.updateDraft(base.copy(opacity = 0.50f), recordUndo = true)
        vm.updateDraft(base.copy(opacity = 0.70f), recordUndo = true)
        assertTrue(vm.state.value.isDirty)
        assertEquals(0.70f, vm.state.value.draft.opacity, 0.001f)
        assertEquals(0.28f, vm.state.value.baseline.opacity, 0.001f)

        assertTrue(vm.undo())
        assertEquals(0.50f, vm.state.value.draft.opacity, 0.001f)
        assertTrue(vm.undo())
        assertEquals(0.28f, vm.state.value.draft.opacity, 0.001f)
        assertFalse(vm.state.value.isDirty)

        assertTrue(vm.redo())
        assertEquals(0.50f, vm.state.value.draft.opacity, 0.001f)

        vm.discardDraft()
        assertFalse(vm.state.value.isDirty)
        assertEquals(0.28f, vm.state.value.draft.opacity, 0.001f)
    }

    @Test
    fun ownershipValidatorAndWidgetCountParity() {
        assertFalse(WidgetOwnershipValidator.isValidId(AppWidgetManager.INVALID_APPWIDGET_ID))
        assertFalse(WidgetOwnershipValidator.isValidId(-5))
        assertTrue(WidgetOwnershipValidator.isValidId(42))
        assertTrue(WidgetOwnershipValidator.isOwnedPackage("com.liquidglass.widgets", "com.liquidglass.widgets"))
        assertFalse(WidgetOwnershipValidator.isOwnedPackage("com.evil.other", "com.liquidglass.widgets"))
        assertEquals(WidgetRegistry.count, ProCatalog.totalRegisteredWidgets)
    }
}
