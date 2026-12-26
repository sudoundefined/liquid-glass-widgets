package com.liquidglass.widgets

import android.appwidget.AppWidgetManager
import com.liquidglass.widgets.core.data.BackupValidator
import com.liquidglass.widgets.core.data.CurrencyRepository
import com.liquidglass.widgets.core.data.DataState
import com.liquidglass.widgets.core.data.DataStateResolver
import com.liquidglass.widgets.core.data.PomodoroState
import com.liquidglass.widgets.core.data.PresetValidator
import com.liquidglass.widgets.core.data.StepRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.data.WeatherSnapshot
import com.liquidglass.widgets.core.data.WidgetOwnershipValidator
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
class RcRegressionTest {

    @Test
    fun stepCounterHandlesNormalIncreaseRebootAndRollover() {
        // Normal same-day increase
        val (d1, b1, s1) = StepRepository.computeDailySteps("2026-12-26", 1000L, 200L, "2026-12-26", 1500L)
        assertEquals("2026-12-26", d1)
        assertEquals(1000L, b1)
        assertEquals(500L, s1)

        // Reboot without BOOT_COMPLETED broadcast (raw dropped below storedBaseline)
        val (d2, b2, s2) = StepRepository.computeDailySteps("2026-12-26", 1000L, 500L, "2026-12-26", 120L)
        assertEquals("2026-12-26", d2)
        assertEquals(120L, b2)
        assertEquals(620L, s2)

        // Post-boot marker (-1L) same day preserves pre-reboot steps
        val (d3, b3, s3) = StepRepository.computeDailySteps("2026-12-26", -1L, 620L, "2026-12-26", 10L)
        assertEquals("2026-12-26", d3)
        assertEquals(10L, b3)
        assertEquals(620L, s3)

        // Next calendar day resets count to 0
        val (d4, b4, s4) = StepRepository.computeDailySteps("2026-12-26", 1000L, 620L, "2026-12-27", 5000L)
        assertEquals("2026-12-27", d4)
        assertEquals(5000L, b4)
        assertEquals(0L, s4)
    }

    @Test
    fun worldClockFormatsAllTimezoneOffsetShapes() {
        assertEquals("UTC", WorldClockWidget.formatUtcOffset("Z"))
        assertEquals("UTC", WorldClockWidget.formatUtcOffset("+00:00"))
        assertEquals("UTC+05:30", WorldClockWidget.formatUtcOffset("+05:30"))
        assertEquals("UTC+05:45", WorldClockWidget.formatUtcOffset("+05:45"))
        assertEquals("UTC-03:30", WorldClockWidget.formatUtcOffset("-03:30"))
        assertEquals("UTC+09", WorldClockWidget.formatUtcOffset("+09:00"))
        assertEquals("UTC-08", WorldClockWidget.formatUtcOffset("-08:00"))
    }

    @Test
    fun currencyAndWeatherCacheExpirationBoundaries() {
        val now = 100_000_000L
        assertFalse(CurrencyRepository.isCacheFresh(0L, now))
        assertTrue(CurrencyRepository.isCacheFresh(now - CurrencyRepository.CACHE_TTL_MS + 1L, now))
        assertFalse(CurrencyRepository.isCacheFresh(now - CurrencyRepository.CACHE_TTL_MS, now))
        assertFalse(CurrencyRepository.isCacheFresh(now - CurrencyRepository.CACHE_TTL_MS - 1L, now))

        val key = WeatherRepository.cityLocationKey("Delhi", 28.61, 77.21)
        val fresh = WeatherSnapshot(cityName = "Delhi", currentTempC = 22.0, updatedAtMs = now - 60_000L, locationKey = key)
        val stale = fresh.copy(updatedAtMs = now - WeatherRepository.CACHE_TTL_MS - 1L)
        assertTrue(WeatherRepository.isCacheValidForLocation(fresh, key, now))
        assertFalse(WeatherRepository.isCacheValidForLocation(stale, key, now))
        assertEquals(DataState.FRESH, DataStateResolver.resolve(true, fresh.updatedAtMs, WeatherRepository.CACHE_TTL_MS, nowMs = now).state)
        assertEquals(DataState.STALE, DataStateResolver.resolve(true, stale.updatedAtMs, WeatherRepository.CACHE_TTL_MS, nowMs = now).state)
    }

    @Test
    fun currencyParsersRejectInvalidNonPositiveOrMalformedRates() {
        assertNull(CurrencyRepository.parseFrankfurter("USD", "INR", """{"rates":{"INR":0}}"""))
        assertNull(CurrencyRepository.parseFrankfurter("USD", "INR", """{"rates":{"INR":-84.0}}"""))
        assertNull(CurrencyRepository.parseFrankfurter("USD", "INR", """{"rates":{"EUR":0.9}}"""))
        assertNull(CurrencyRepository.parseFrankfurter("USD", "INR", """not-json"""))
        assertEquals(84.5, CurrencyRepository.parseOpenErApi("INR", """{"rates":{"INR":84.5}}""")!!, 0.001)
        assertNull(CurrencyRepository.parseOpenErApi("INR", """{"rates":{"INR":-1}}"""))
    }

    @Test
    fun backupImportRejectsMalformedCorruptAndOverLimitPayloads() {
        assertTrue(BackupValidator.parseAndValidate("").isFailure)
        assertTrue(BackupValidator.parseAndValidate("{broken").isFailure)
        assertTrue(BackupValidator.parseAndValidate("[]").isFailure)
        assertTrue(BackupValidator.parseAndValidate("""{"version":0,"snapshot":{}}""").isFailure)
        assertTrue(BackupValidator.parseAndValidate("""{"version":3,"snapshot":{}}""").isFailure)

        val presets = (1..120).joinToString(",") { idx ->
            """{"id":"p$idx","name":"P$idx","state":{"theme":"midnight","material":"Clear","finish":"Crystal","opacity":30,"blur":16,"rounding":24}}"""
        }
        val manyPresetsJson = """
            {
              "name": "Bulk",
              "version": 2,
              "snapshot": {"theme":"midnight","material":"Adaptive","finish":"Frosted","opacity":30,"blur":20,"rounding":24,"accent":"Dynamic"},
              "appearance": "DARK",
              "dynamicColor": true,
              "widgetSize": "AUTO",
              "refreshMinutes": 30,
              "batterySaver": false,
              "city": "Pune",
              "useFahrenheit": false,
              "use24HourClock": true,
              "dateFormat": "EEE, MMM d",
              "baseCurrency": "USD",
              "targetCurrency": "EUR",
              "bedsideMode": "Extra Dim",
              "bedsideEnabled": true,
              "bedsideQuickTile": true,
              "presets": [$presets]
            }
        """.trimIndent()
        val parsed = BackupValidator.parseAndValidate(manyPresetsJson).getOrThrow()
        assertEquals(BackupValidator.MAX_PRESETS, parsed.presets.size)

        assertTrue(PresetValidator.parseAndValidate("").isFailure)
        assertTrue(PresetValidator.parseAndValidate("{invalid").isFailure)
    }

    @Test
    fun pomodoroAndStudioStateRestorationBehaviors() {
        val paused = PomodoroState(running = false, isBreak = false, remainingMs = 45_000L, endEpochMs = 0L, endElapsedMs = 0L)
        assertEquals(45_000L, paused.computeRemainingMs(nowEpochMs = 1_000_000L, nowElapsedMs = 500_000L))

        val expired = PomodoroState(running = true, isBreak = false, remainingMs = 45_000L, endEpochMs = 1_000L, endElapsedMs = 5_000L)
        assertEquals(0L, expired.computeRemainingMs(nowEpochMs = 10_000L, nowElapsedMs = 10_000L))

        val legacyEpochFallback = PomodoroState(running = true, isBreak = false, remainingMs = 0L, endEpochMs = 50_000L, endElapsedMs = 0L)
        assertEquals(20_000L, legacyEpochFallback.computeRemainingMs(nowEpochMs = 30_000L, nowElapsedMs = 1_000L))

        val vm = StudioViewModel()
        val initial = GlassStyleConfig(opacity = 0.20f)
        vm.syncPersistedBaseline(initial)
        repeat(25) { step ->
            vm.updateDraft(initial.copy(opacity = 0.21f + step * 0.01f), recordUndo = true)
        }
        var undoCount = 0
        while (vm.undo()) undoCount++
        assertEquals(20, undoCount)

        vm.markApplied(vm.state.value.draft)
        assertFalse(vm.state.value.isDirty)
    }

    @Test
    fun widgetOwnershipRejectsInvalidIdsAndForeignPackages() {
        assertFalse(WidgetOwnershipValidator.isValidId(AppWidgetManager.INVALID_APPWIDGET_ID))
        assertFalse(WidgetOwnershipValidator.isValidId(0))
        assertFalse(WidgetOwnershipValidator.isValidId(-12))
        assertTrue(WidgetOwnershipValidator.isValidId(101))
        assertFalse(WidgetOwnershipValidator.isOwnedPackage(null, "com.liquidglass.widgets"))
        assertFalse(WidgetOwnershipValidator.isOwnedPackage("com.liquidglass.widgets.nightly", "com.liquidglass.widgets"))
        assertTrue(WidgetOwnershipValidator.isOwnedPackage("com.liquidglass.widgets", "com.liquidglass.widgets"))
    }
}
