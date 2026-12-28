package com.liquidglass.widgets

import android.content.Context
import android.view.Gravity
import androidx.test.core.app.ApplicationProvider
import com.liquidglass.widgets.core.data.BackupValidator
import com.liquidglass.widgets.core.data.BlockAlignment
import com.liquidglass.widgets.core.data.BlockLayoutOrientation
import com.liquidglass.widgets.core.data.CollectionWidgetSlot
import com.liquidglass.widgets.core.data.ConfigSourceTier
import com.liquidglass.widgets.core.data.CountdownEvent
import com.liquidglass.widgets.core.data.CustomBlock
import com.liquidglass.widgets.core.data.CustomBlockType
import com.liquidglass.widgets.core.data.CustomBuilderValidator
import com.liquidglass.widgets.core.data.CustomCardTemplateV2
import com.liquidglass.widgets.core.data.DataState
import com.liquidglass.widgets.core.data.GlasoraCollection
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.PomodoroState
import com.liquidglass.widgets.core.data.SmartStackConfig
import com.liquidglass.widgets.core.data.TaskItem
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.data.WeatherSnapshot
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.data.WidgetPinReceiver
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassBitmapCache
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.MeshNode
import com.liquidglass.widgets.core.glass.MeshWallpaperSpec
import com.liquidglass.widgets.core.glass.SafeImageDecoder
import com.liquidglass.widgets.core.glass.SmartContrastEngine
import com.liquidglass.widgets.core.glass.SurfaceFinish
import com.liquidglass.widgets.widgets.custom.CustomBuilderWidget
import com.liquidglass.widgets.widgets.productivity.NotesWidget
import com.liquidglass.widgets.widgets.productivity.TasksWidget
import com.liquidglass.widgets.widgets.time.DigitalPillClockWidget
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class V131RegressionTest {

    private val ctx: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun twoWeatherWidgetsWithDifferentCitiesStayIsolatedAndDeduplicate() = runTest {
        val prefs = GlassPreferencesRepository(ctx)
        val repo = WeatherRepository(ctx, prefs)

        val londonOv = WidgetConfigOverride(instanceCityName = "London", instanceLat = 51.51, instanceLon = -0.13)
        val tokyoOv = WidgetConfigOverride(instanceCityName = "Tokyo", instanceLat = 35.68, instanceLon = 139.65)
        val unverifiedOv = WidgetConfigOverride(instanceCityName = "Paris") // missing coords!

        prefs.saveWidgetOverride(11, londonOv)
        prefs.saveWidgetOverride(12, tokyoOv)
        prefs.saveWidgetOverride(13, londonOv)
        prefs.saveWidgetOverride(14, unverifiedOv)

        // Global weather should NEVER leak under widget 12 or widget 14
        val globalSnap = WeatherSnapshot(
            cityName = "Bengaluru",
            currentTempC = 29.0,
            updatedAtMs = System.currentTimeMillis(),
            locationKey = WeatherRepository.cityLocationKey("Bengaluru", 12.97, 77.59)
        )
        prefs.saveWeatherCache(globalSnap)

        val londonKey = WeatherRepository.locationKeyForInstance(londonOv)!!
        val londonSnap = WeatherSnapshot(
            cityName = "London",
            currentTempC = 11.5,
            updatedAtMs = System.currentTimeMillis(),
            locationKey = londonKey,
            measurementSchema = WeatherRepository.MEASUREMENT_SCHEMA
        )
        prefs.saveInstanceWeatherCache(11, londonSnap)

        // Deduplication groups London (11 & 13) into 1 request, Tokyo (12) into 1, ignores unverified (14)
        val grouped = WeatherRepository.groupInstancesByLocationKey(
            listOf(11 to londonOv, 12 to tokyoOv, 13 to londonOv, 14 to unverifiedOv)
        )
        assertEquals(2, grouped.size)
        assertEquals(2, grouped[londonKey]?.size)
        assertNull(WeatherRepository.locationKeyForInstance(unverifiedOv))

        val w11 = repo.getWeatherForWidget(11, forceRefresh = false)
        assertEquals("London", w11.cityName)
        assertEquals(11.5, w11.currentTempC, 0.01)

        val w12 = repo.getWeatherForWidget(12, forceRefresh = false)
        assertEquals("Tokyo", w12.cityName)
        assertFalse("Tokyo widget must not show global Bengaluru weather", w12.hasData)

        val w14 = repo.getWeatherForWidget(14, forceRefresh = false)
        assertEquals("Paris", w14.cityName)
        assertFalse("Unverified city label must not show global weather", w14.hasData)
    }

    @Test
    fun twoIndependentCustomBuilderTemplatesWithMultipleBlocksRenderNatively() = runTest {
        val prefs = GlassPreferencesRepository(ctx)
        val tplA = CustomCardTemplateV2(
            id = "tpl_a",
            name = "Focus Vertical",
            orientation = BlockLayoutOrientation.VERTICAL,
            alignment = BlockAlignment.START,
            materialOverride = GlassMaterial.OBSIDIAN,
            blocks = listOf(
                CustomBlock("b1", CustomBlockType.TEXT, text = "DEEP WORK", sizeSp = 10, bold = true),
                CustomBlock("b2", CustomBlockType.TIME, sizeSp = 28, bold = true),
                CustomBlock("b3", CustomBlockType.PROGRESS, progressPct = 72),
                CustomBlock("b4", CustomBlockType.BATTERY, sizeSp = 14),
                CustomBlock("b5", CustomBlockType.ICON, iconKey = "bolt", sizeSp = 14)
            )
        )
        val tplB = CustomCardTemplateV2(
            id = "tpl_b",
            name = "Travel Horizontal",
            orientation = BlockLayoutOrientation.HORIZONTAL,
            alignment = BlockAlignment.CENTER,
            materialOverride = GlassMaterial.PEARL,
            photoUri = "https://evil.example/image.png",
            blocks = listOf(
                CustomBlock("c1", CustomBlockType.DATE, sizeSp = 14, bold = true),
                CustomBlock("c2", CustomBlockType.WEATHER, sizeSp = 14),
                CustomBlock("c3", CustomBlockType.COUNTDOWN, sizeSp = 12),
                CustomBlock("c4", CustomBlockType.IMAGE)
            )
        )
        prefs.saveCustomTemplatesV2(listOf(tplA, tplB))
        prefs.saveWidgetOverride(21, WidgetConfigOverride(customTemplateId = "tpl_a"))
        prefs.saveWidgetOverride(22, WidgetConfigOverride(customTemplateId = "tpl_b"))

        val stored = prefs.getCustomTemplatesV2()
        assertEquals(2, stored.size)
        assertNull("Unsafe https photoUri must be stripped", stored.first { it.id == "tpl_b" }.photoUri)

        assertEquals("⚡", CustomBuilderWidget.resolveIconGlyph("bolt"))
        assertEquals(
            "Launch · 5d left",
            CustomBuilderWidget.resolveCountdownLabel(
                listOf(CountdownEvent("ev1", "Launch", 1_000_000L + 5L * 86_400_000L, 1_000_000L)),
                "ev1",
                nowMs = 1_000_000L
            )
        )
        assertEquals(Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL, CustomBuilderWidget.mapGravity(BlockAlignment.CENTER, BlockLayoutOrientation.HORIZONTAL))

        val provider = CustomBuilderWidget()
        val cfg = GlassStyleConfig()
        val pal = GlassPaletteResolver.resolve(ctx, cfg)
        val rvA = provider.buildRemoteViews(ctx, 21, cfg, pal, prefs, 180f, 160f, false)
        val rvB = provider.buildRemoteViews(ctx, 22, cfg, pal, prefs, 280f, 120f, true)
        assertNotNull(rvA)
        assertNotNull(rvB)
    }

    @Test
    fun duplicatePinCallbackCopiesOnlyOnConfirmedNewOwnedIdAndNeverOnCancel() = runTest {
        // Canceled pin (no new ID) -> null
        assertNull(
            WidgetPinReceiver.resolveConfirmedNewWidgetId(
                existingIds = intArrayOf(10, 11),
                currentIds = intArrayOf(10, 11),
                isOwned = { true }
            )
        )
        // Ambiguous (2 unexpected IDs at once) -> null
        assertNull(
            WidgetPinReceiver.resolveConfirmedNewWidgetId(
                existingIds = intArrayOf(10),
                currentIds = intArrayOf(10, 12, 13),
                isOwned = { true }
            )
        )
        // Foreign/unowned candidate -> null
        assertNull(
            WidgetPinReceiver.resolveConfirmedNewWidgetId(
                existingIds = intArrayOf(10),
                currentIds = intArrayOf(10, 12),
                isOwned = { false }
            )
        )
        // Exactly 1 confirmed new owned ID -> returns it
        assertEquals(
            12,
            WidgetPinReceiver.resolveConfirmedNewWidgetId(
                existingIds = intArrayOf(10),
                currentIds = intArrayOf(10, 12),
                explicitlyProvidedId = 12,
                isOwned = { it == 12 }
            )
        )

        // Full clone test: copies config & content, stops running Pomodoro, zeroes timestamps
        val prefs = GlassPreferencesRepository(ctx)
        prefs.saveWidgetOverride(
            10,
            WidgetConfigOverride(
                customLabel = "Desk Clock",
                preset = GlassPreset.SMOKED_DARK,
                opacityPct = 70,
                lastRefreshRequestedMs = 100L,
                lastFetchSuccessMs = 200L,
                lastRenderSuccessMs = 300L
            )
        )
        prefs.saveTasksForWidget(10, listOf(TaskItem("Ship v1.3.1", false)))
        prefs.saveNotesForWidget(10, listOf("Note A", "Note B"))
        prefs.saveSmartStackConfig(10, SmartStackConfig(listOf("CLOCK", "WEATHER"), 1))
        prefs.savePomodoroState(10, PomodoroState(running = true, isBreak = true, remainingMs = 1234L))

        prefs.duplicateWidgetConfig(10, 12)
        val cloned = prefs.getWidgetOverride(12)
        assertEquals("Desk Clock", cloned.customLabel)
        assertEquals(GlassPreset.SMOKED_DARK, cloned.preset)
        assertEquals(0L, cloned.lastRefreshRequestedMs)
        assertEquals(0L, cloned.lastFetchSuccessMs)
        assertEquals(0L, cloned.lastRenderSuccessMs)
        assertEquals(listOf(TaskItem("Ship v1.3.1", false)), prefs.getTasksForWidget(12))
        assertEquals(listOf("Note A", "Note B"), prefs.getNotesForWidget(12))
        assertEquals(listOf("CLOCK", "WEATHER"), prefs.getSmartStackConfig(12).slides)
        assertFalse("Cloned Pomodoro must start paused", prefs.getPomodoroState(12).running)
    }

    @Test
    fun widgetTypeDefaultsActuallyInheritInNativeResolution() = runTest {
        val prefs = GlassPreferencesRepository(ctx)
        prefs.saveGlassConfig(GlassStyleConfig(glassMaterial = GlassMaterial.FROSTED, opacity = 0.35f))
        prefs.saveTypeDefault("digital_pill", WidgetConfigOverride(preset = GlassPreset.SMOKED_DARK, opacityPct = 68))

        assertEquals("digital_pill", DigitalPillClockWidget().widgetTypeId())

        val fromType = prefs.resolveEffectiveGlassConfig(31, "digital_pill")
        assertEquals(ConfigSourceTier.WIDGET_TYPE_DEFAULT, fromType.sourceTier)
        assertEquals(GlassMaterial.SMOKED, fromType.config.glassMaterial)
        assertEquals(0.68f, fromType.config.opacity, 0.001f)

        prefs.saveWidgetOverride(31, WidgetConfigOverride(preset = GlassPreset.LIQUID_CLEAR, opacityPct = 22))
        val fromInstance = prefs.resolveEffectiveGlassConfig(31, "digital_pill")
        assertEquals(ConfigSourceTier.INSTANCE_OVERRIDE, fromInstance.sourceTier)
        assertEquals(GlassMaterial.CLEAR, fromInstance.config.glassMaterial)
        assertEquals(0.22f, fromInstance.config.opacity, 0.001f)
    }

    @Test
    fun failedRefreshAndStaleTimestampsStayHonest() = runTest {
        val prefs = GlassPreferencesRepository(ctx)
        prefs.recordRefreshRequested(51, 1000L)
        prefs.recordRenderSuccess(51, 2000L)

        val ov = prefs.getWidgetOverride(51)
        assertEquals(1000L, ov.lastRefreshRequestedMs)
        assertEquals(0L, ov.lastFetchSuccessMs)
        assertEquals(2000L, ov.lastRenderSuccessMs)

        val twoHoursAgo = System.currentTimeMillis() - (2L * 60L * 60L * 1000L)
        val staleSnap = WeatherSnapshot(
            cityName = "London",
            currentTempC = 9.0,
            updatedAtMs = twoHoursAgo,
            lastError = "Offline"
        )
        assertEquals(DataState.STALE, staleSnap.status().state)
        assertEquals(DataState.UNAVAILABLE, WeatherSnapshot(cityName = "London").status().state)
    }

    @Test
    fun customMeshRenderingUpdatesPaletteAndInvalidatesCacheKey() {
        val darkMesh = MeshWallpaperSpec(
            id = "mesh_1",
            name = "Dark Mesh",
            baseStartArgb = 0xFF0A1020L,
            baseEndArgb = 0xFF101828L,
            nodes = listOf(MeshNode("n1", 0.2f, 0.2f, 0xFF182848L, 0.6f))
        ).sanitized()
        val editedMesh = darkMesh.copy(
            nodes = listOf(MeshNode("n1", 0.7f, 0.6f, 0xFFEAF6FFL, 0.8f))
        ).sanitized()

        assertNotEquals(darkMesh.contentSignature(), editedMesh.contentSignature())

        val cfgA = GlassStyleConfig(customMeshSpecId = "mesh_1", customMeshSignature = darkMesh.contentSignature())
        val cfgB = GlassStyleConfig(customMeshSpecId = "mesh_1", customMeshSignature = editedMesh.contentSignature())
        assertNotEquals(
            GlassBitmapCache.cardKey(200, 100, 24f, cfgA, true, false, 0xFFB8F3DF.toInt()),
            GlassBitmapCache.cardKey(200, 100, 24f, cfgB, true, false, 0xFFB8F3DF.toInt())
        )

        val lightPal = GlassPaletteResolver.resolveInternal(cfgB, systemDark = true, meshSpec = editedMesh)
        assertFalse("Light mesh backdrop should select dark ink palette", lightPal.isDark)
        assertNotNull(lightPal.contrastRatioPrimary)
    }

    @Test
    fun smartContrastReportsNullWhenOffAndMeasuresSecondaryAndAccent() {
        val offCfg = GlassStyleConfig(smartContrastEnabled = false, highContrastGlass = false)
        val offPal = GlassPaletteResolver.resolveInternal(offCfg, systemDark = true)
        assertNull("Unmeasured contrast must be null, never fabricated 7.0", offPal.contrastRatioPrimary)
        assertNull(offPal.contrastRatioSecondary)
        assertNull(offPal.contrastRatioAccent)

        val onCfg = GlassStyleConfig(smartContrastEnabled = true, highContrastGlass = false)
        val onPal = GlassPaletteResolver.resolveInternal(onCfg, systemDark = true)
        assertNotNull(onPal.contrastRatioPrimary)
        assertNotNull(onPal.contrastRatioSecondary)
        assertNotNull(onPal.contrastRatioAccent)
        assertTrue(onPal.contrastRatioPrimary!! >= SmartContrastEngine.WCAG_AA_NORMAL)
        assertTrue(onPal.contrastRatioSecondary!! >= SmartContrastEngine.WCAG_AA_LARGE)
    }

    @Test
    fun contrastCompositesTransparentInkAndUsesNormalTextThreshold() {
        val engine = SmartContrastEngine
        val black = 0xFF000000.toInt()
        assertEquals(1.0, engine.contrastRatio(0x00FFFFFF, black), 0.001)
        assertTrue(engine.contrastRatio(0x80FFFFFF.toInt(), black) < 7.0)
        assertEquals(21.0, engine.contrastRatio(0xFFFFFFFF.toInt(), black), 0.001)
        val decision = engine.resolveDecision(black, 0xFF777777.toInt(), true, false)
        assertFalse(decision.copy(contrastRatioSecondary = 3.5).meetsSecondaryAa)
    }

    @Test
    fun estimatedAccentRatioUsesActualPaletteInk() {
        for (systemDark in listOf(false, true)) {
            for (material in listOf(GlassMaterial.CLEAR, GlassMaterial.FROSTED, GlassMaterial.SMOKED)) {
                val cfg = GlassStyleConfig(
                    glassMaterial = material,
                    accentKey = "Mint",
                    smartContrastEnabled = true
                )
                val palette = GlassPaletteResolver.resolveInternal(cfg, systemDark = systemDark)
                assertEquals(
                    SmartContrastEngine.contrastRatio(palette.accentColor, palette.effectiveBgArgb!!),
                    palette.contrastRatioAccent!!,
                    0.001
                )
            }
        }
    }

    @Test
    fun backupV3ExportsAndRestoresCollectionsTemplatesMeshesAndTypeDefaultsAtomically() = runTest {
        val srcPrefs = GlassPreferencesRepository(ctx)
        val customCol = GlasoraCollection(
            id = "col_test",
            name = "Test Set",
            subtitle = "Backup roundtrip",
            wallpaperKey = "aurora",
            material = GlassMaterial.CRYSTAL,
            finish = SurfaceFinish.CRYSTAL,
            opacityPct = 28,
            blurDp = 18,
            cornerRadiusDp = 24,
            accentKey = "Cyan",
            widgets = listOf(CollectionWidgetSlot("digital_pill", "4×1", 4, 1))
        )
        val customTpl = CustomCardTemplateV2(
            id = "tpl_backup",
            name = "Saved Card",
            blocks = listOf(
                CustomBlock("b1", CustomBlockType.TEXT, text = "HELLO", sizeSp = 12, bold = true),
                CustomBlock("b2", CustomBlockType.PROGRESS, progressPct = 45)
            )
        )
        val mesh = MeshWallpaperSpec(id = "mesh_bk", name = "Backup Mesh").sanitized()
        srcPrefs.saveCustomCollections(listOf(customCol))
        srcPrefs.saveCustomTemplatesV2(listOf(customTpl))
        srcPrefs.saveCustomMeshSpecs(listOf(mesh))
        srcPrefs.saveTypeDefault("tasks", WidgetConfigOverride(opacityPct = 55))
        srcPrefs.saveGlassConfig(GlassStyleConfig(customMeshSpecId = "mesh_bk", customMeshSignature = mesh.contentSignature()))

        val exportedJson = srcPrefs.exportBackupJson()
        val parsed = BackupValidator.parseAndValidate(exportedJson).getOrThrow()
        assertEquals(3, parsed.version)
        assertEquals("Test Set", parsed.customCollections.first().name)
        assertEquals("Saved Card", parsed.customTemplatesV2.first().name)
        assertEquals("Backup Mesh", parsed.customMeshSpecs.first().name)
        assertEquals(55, parsed.typeDefaults["tasks"]?.opacityPct)
        assertEquals("mesh_bk", parsed.activeCustomMeshSpecId)

        // Legacy v1 JSON still passes v3 validator seamlessly
        val legacyV1Json = """
            {"version":1,"snapshot":{"theme":"midnight","material":"Adaptive","finish":"Frosted","opacity":28,"blur":24,"rounding":24},"appearance":"DARK","dynamicColor":true,"widgetSize":"AUTO","refreshMinutes":30,"batterySaver":false,"city":"Pune","useFahrenheit":false,"use24HourClock":true,"dateFormat":"EEE, MMM d","baseCurrency":"INR","targetCurrency":"USD","bedsideMode":"Standard Dim","bedsideEnabled":false,"bedsideQuickTile":true}
        """.trimIndent()
        val legacyParsed = BackupValidator.parseAndValidate(legacyV1Json).getOrThrow()
        assertEquals("Pune", legacyParsed.city)
        assertTrue(legacyParsed.customCollections.isEmpty())
    }

    @Test
    fun emptyTaskAndNoteListsPersistIntentionallyWithoutPlaceholders() = runTest {
        val prefs = GlassPreferencesRepository(ctx)
        prefs.saveTasksForWidget(41, listOf(TaskItem("Temp task")))
        prefs.saveNotesForWidget(41, listOf("Temp note"))

        prefs.clearTasksForWidget(41)
        prefs.clearNotesForWidget(41)

        assertTrue(prefs.getTasksForWidget(41).isEmpty())
        assertTrue(prefs.getNotesForWidget(41).isEmpty())
        prefs.cycleNoteNext(41) // must not crash on empty list
        assertEquals(0, prefs.getNoteIndex(41))

        val pal = GlassPaletteResolver.resolve(ctx, GlassStyleConfig())
        assertNotNull(TasksWidget().buildRemoteViews(ctx, 41, GlassStyleConfig(), pal, prefs, 180f, 160f, false))
        assertNotNull(NotesWidget().buildRemoteViews(ctx, 41, GlassStyleConfig(), pal, prefs, 180f, 160f, false))
    }

    @Test
    fun safeImageDecoderRejectsUnsafeSchemesAndComputesBoundedSampleSize() {
        assertFalse(SafeImageDecoder.isSafeContentUri("https://example.com/a.png"))
        assertFalse(SafeImageDecoder.isSafeContentUri("file:///sdcard/a.png"))
        assertFalse(SafeImageDecoder.isSafeContentUri("intent://scan/#Intent;end"))
        assertFalse(SafeImageDecoder.isSafeContentUri(""))
        assertTrue(SafeImageDecoder.isSafeContentUri("content://media/picker/0/image/123"))

        val sample = SafeImageDecoder.computeInSampleSize(8000, 6000, 1024)
        assertTrue("Expected >=4x downsampling for 48MP image, got $sample", sample >= 4)
        assertEquals(1, SafeImageDecoder.computeInSampleSize(512, 512, 1024))
    }

    @Test
    fun upgradePreservesExistingLegacyJsonWithoutDataLoss() {
        val json = Json { ignoreUnknownKeys = true }
        val legacyOv = json.decodeFromString(
            WidgetConfigOverride.serializer(),
            """{"customLabel":"My Clock","opacityPct":42,"lastRefreshedMs":1700000000000}"""
        )
        assertEquals("My Clock", legacyOv.customLabel)
        assertEquals(42, legacyOv.opacityPct)
        assertEquals(1700000000000L, legacyOv.lastRefreshedMs)
        assertEquals(0L, legacyOv.lastRefreshRequestedMs)
        assertEquals(0L, legacyOv.lastFetchSuccessMs)
        assertEquals(0L, legacyOv.lastRenderSuccessMs)

        val legacyCfg = json.decodeFromString(
            GlassStyleConfig.serializer(),
            """{"opacity":0.5,"cornerRadiusDp":22.0,"customMeshSpecId":"mesh_old"}"""
        )
        assertEquals("mesh_old", legacyCfg.customMeshSpecId)
        assertNull(legacyCfg.customMeshSignature)
        assertEquals(35, WidgetRegistry.count)
    }

    @Test
    fun stepCounterCarryOverIncrementsAccuratelyAfterReboot() = runTest {
        // Pre-reboot: 1200 steps accumulated on 2026-12-26
        val preBoot = com.liquidglass.widgets.core.data.StepCounterState(
            dateKey = "2026-12-26", baseline = 1000L, todaySteps = 1200L, carryOverSteps = 0L
        )
        // Simulate BOOT_COMPLETED marker (-1L) preserving carry-over
        val postBootMarker = preBoot.copy(baseline = -1L, carryOverSteps = 1200L)
        // First sensor reading after reboot (counter reset to 50)
        val afterBoot1 = com.liquidglass.widgets.core.data.StepRepository.computeDailyState(
            postBootMarker, "2026-12-26", rawCounterValue = 50L
        )
        assertEquals(50L, afterBoot1.baseline)
        assertEquals(1200L, afterBoot1.todaySteps)
        assertEquals(1200L, afterBoot1.carryOverSteps)

        // Subsequent walk of +200 steps (raw = 250) MUST climb to 1400 immediately
        val afterBoot2 = com.liquidglass.widgets.core.data.StepRepository.computeDailyState(
            afterBoot1, "2026-12-26", rawCounterValue = 250L
        )
        assertEquals(1400L, afterBoot2.todaySteps)

        // Unexpected counter drop without BOOT_COMPLETED (raw = 40) preserves 1400 and adds 40
        val unexpectedDrop = com.liquidglass.widgets.core.data.StepRepository.computeDailyState(
            afterBoot2, "2026-12-26", rawCounterValue = 40L
        )
        assertEquals(1440L, unexpectedDrop.todaySteps)
        assertEquals(1440L, unexpectedDrop.carryOverSteps)
        val afterDropWalk = com.liquidglass.widgets.core.data.StepRepository.computeDailyState(
            unexpectedDrop, "2026-12-26", rawCounterValue = 140L
        )
        assertEquals(1540L, afterDropWalk.todaySteps)

        // New calendar day resets carryOver and todaySteps cleanly to 0
        val nextDay = com.liquidglass.widgets.core.data.StepRepository.computeDailyState(
            afterDropWalk, "2026-12-27", rawCounterValue = 5000L
        )
        assertEquals(0L, nextDay.todaySteps)
        assertEquals(0L, nextDay.carryOverSteps)
        assertEquals(5000L, nextDay.baseline)
    }

    @Test
    fun dynamicUserAgentMatchesBuildConfigVersion() {
        val ua = com.liquidglass.widgets.core.data.ExternalApiInfo.USER_AGENT
        assertTrue(
            "Expected User-Agent to start with Glascend/${BuildConfig.VERSION_NAME}, got $ua",
            ua.startsWith("Glascend/${BuildConfig.VERSION_NAME} ")
        )
    }

    @Test
    fun stabilizationMissingWeatherValuesStayUnavailableAndFutureCacheIsNotFresh() {
        val json = """{"current":{"temperature_2m":23},"hourly":{"time":["2026-12-26T12:00"],"temperature_2m":[24]},"daily":{"time":["2026-12-26"],"temperature_2m_min":[20],"temperature_2m_max":[25]}}"""
        val snap = WeatherRepository.parseForecastAndAqi("Test", json, """{"current":{"us_aqi":"invalid"}}""")
        assertNull(snap.feelsLikeC)
        assertNull(snap.humidityPct)
        assertNull(snap.windKmh)
        assertNull(snap.weatherCode)
        assertNull(snap.isDay)
        assertNull(snap.uvIndex)
        assertNull(snap.usAqi)
        assertNull(snap.hourly.single().precipPct)
        assertNull(snap.hourly.single().weatherCode)
        assertEquals(WeatherRepository.MEASUREMENT_SCHEMA, snap.measurementSchema)
        assertFalse(WeatherRepository.isCacheFresh(2000L, 1000L))
    }

    @Test
    fun stabilizationBackupReadIsBoundedAndRejectsDeepNesting() {
        assertEquals("{}", BackupValidator.readBounded(java.io.ByteArrayInputStream("{}".toByteArray())))
        assertTrue(runCatching {
            BackupValidator.readBounded(java.io.ByteArrayInputStream(ByteArray(BackupValidator.MAX_BACKUP_BYTES + 1)))
        }.isFailure)
        assertTrue(BackupValidator.parseAndValidate("[".repeat(40) + "]".repeat(40)).isFailure)
    }

    @Test
    fun stabilizationLegacyBackupRetainsVerifiedLocationAndReplaceClearsTypeDefaults() = runTest {
        val prefs = GlassPreferencesRepository(ctx)
        val units = com.liquidglass.widgets.core.data.UnitsConfig(cityName = "London", latitude = 51.5, longitude = -0.12, useGpsLocation = false)
        prefs.saveUnitsConfig(units)
        prefs.saveTypeDefault("digital_pill", WidgetConfigOverride(opacityPct = 55))
        val backup = BackupValidator.parseAndValidate(prefs.exportBackupJson()).getOrThrow()
            .copy(city = "Invalid city", typeDefaults = emptyMap(), customTemplatesV2 = emptyList())
        prefs.applyBackupPayload(backup, replacePresets = true)
        assertEquals(units.cityName, prefs.getUnitsConfig().cityName)
        assertEquals(units.latitude, prefs.getUnitsConfig().latitude, 0.0)
        assertEquals(units.longitude, prefs.getUnitsConfig().longitude, 0.0)
        assertNull(prefs.getTypeDefault("digital_pill"))
    }

    @Test
    fun stabilizationPinRequiresExplicitFreshOwnedId() {
        val old = intArrayOf(10, 11)
        val current = intArrayOf(10, 11, 12)
        assertNull(WidgetPinReceiver.resolveConfirmedNewWidgetId(old, current, isOwned = { true }))
        assertNull(WidgetPinReceiver.resolveConfirmedNewWidgetId(old, current, 11) { true })
        assertNull(WidgetPinReceiver.resolveConfirmedNewWidgetId(old, current, 13) { true })
        assertEquals(12, WidgetPinReceiver.resolveConfirmedNewWidgetId(old, current, 12) { it == 12 })
    }

    @Test
    fun stabilizationFullDraftUndoAndStyleResetPreserveContent() {
        val vm = com.liquidglass.widgets.studio.StudioViewModel()
        val before = GlassStyleConfig(specularIntensity = 0.23f, grainEnabled = false, wallpaperUri = "content://example/one")
        val after = before.copy(specularIntensity = 0.91f, grainEnabled = true, wallpaperUri = "content://example/two")
        vm.syncPersistedBaseline(before)
        vm.updateDraft(after, recordUndo = true)
        assertTrue(vm.undo())
        assertEquals(before, vm.state.value.draft)
        assertTrue(vm.redo())
        assertEquals(after, vm.state.value.draft)
        val instance = WidgetConfigOverride(customLabel = "Desk", customTemplateId = "saved", visualConfig = after)
        assertEquals("Desk", instance.withoutVisualOverrides().customLabel)
        assertEquals("saved", instance.withoutVisualOverrides().customTemplateId)
        assertNull(instance.withoutVisualOverrides().visualConfig)
    }

    @Test
    fun stabilizationPomodoroBootChangeUsesWallClock() {
        val state = PomodoroState(running = true, endElapsedMs = 900_000L, endEpochMs = 200_000L, bootCount = 2)
        assertEquals(10_000L, state.computeRemainingMs(190_000L, 1000L, currentBootCount = 3))
    }

    @Test
    fun stabilizationRemapsWidgetContentWithoutResettingIt() = runTest {
        val prefs = GlassPreferencesRepository(ctx)
        prefs.saveWidgetOverride(601, WidgetConfigOverride(customLabel = "Remap"))
        prefs.saveTasksForWidget(601, listOf(TaskItem("Keep me")))
        prefs.saveNotesForWidget(601, listOf("Keep note"))
        prefs.remapWidgetIds(intArrayOf(601), intArrayOf(602))
        assertEquals("Remap", prefs.getWidgetOverride(602).customLabel)
        assertEquals(listOf(TaskItem("Keep me")), prefs.getTasksForWidget(602))
        assertEquals(listOf("Keep note"), prefs.getNotesForWidget(602))
        assertNull(prefs.getWidgetOverride(601).customLabel)
    }
}
