package com.liquidglass.widgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.BatteryManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import com.liquidglass.widgets.core.data.*
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.Access
import com.liquidglass.widgets.studio.readAccess
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class HotfixRegressionTest {
    @Test fun setupPreviewAndSaveAgree() {
        val choices = OnboardingChoices(GlassMaterial.SMOKED, 0.64f)
        val base = GlassStyleConfig(wallpaperUri = "content://local/photo", customMeshSpecId = "custom")
        val glass = choices.glass(base)
        assertEquals(GlassMaterial.SMOKED, glass.glassMaterial)
        assertEquals(GlassMaterial.SMOKED.toLegacyPreset(), glass.preset)
        assertEquals(0.64f, glass.opacity, 0.001f)
        assertEquals(base.proceduralWallpaperId, glass.proceduralWallpaperId)
        assertEquals(base.wallpaperUri, glass.wallpaperUri)
        assertEquals(base.customMeshSpecId, glass.customMeshSpecId)
        assertEquals(base, OnboardingChoices().glass(base))
        assertEquals(base.copy(opacity = 0.5f), OnboardingChoices(opacity = 0.5f).glass(base))
    }

    @Test fun pinAndFinishPreserveOtherFieldsInEitherOrder() = runBlocking {
        val repo = GlassPreferencesRepository(RuntimeEnvironment.getApplication())
        val base = StudioUiPrefs(favoriteWidgetIds = setOf("notes"), refreshMinutes = 120,
            appearance = AppAppearance.DARK, dynamicColor = false, appliedThemeKey = "sunset")
        repo.saveUiPrefs(base)
        val choices = OnboardingChoices(GlassMaterial.CLEAR, 0.3f)
        repo.saveOnboarding(choices, finish = false)
        assertFalse(repo.getUiPrefs().onboardingDone)
        assertEquals(GlassMaterial.CLEAR, repo.getGlassConfig().glassMaterial)
        repo.updateAddedWidgets(setOf("analog_clock"))
        repo.saveOnboarding(choices, finish = true)
        assertEquals(setOf("analog_clock"), repo.getUiPrefs().addedWidgetIds)
        repo.updateAddedWidgets(setOf("analog_clock", "notes"))
        assertEquals(base.copy(onboardingDone = true, addedWidgetIds = setOf("analog_clock", "notes")), repo.getUiPrefs())
    }

    @Test fun setupCannotReopenOrOverwriteAppearance() {
        val base = StudioUiPrefs(onboardingDone = true, appearance = AppAppearance.LIGHT,
            dynamicColor = false, appliedThemeKey = "aurora")
        val choices = OnboardingChoices(opacity = 5f)
        assertEquals(base, choices.ui(base, finish = false))
        assertEquals(base, choices.ui(base, finish = true))
        assertEquals(0.85f, choices.glass(GlassStyleConfig()).opacity, 0.001f)
    }

    @Test fun previewCacheReadDoesNotRenderAndRespectsEviction() {
        val generator = ProceduralWallpaperGenerator
        val id = generator.presets.first().id
        generator.clearCache()
        try {
            assertNull(generator.cachedPreset(id, 320, 192))
            val image = generator.generate(id, 320, 192)
            assertSame(image, generator.cachedPreset(id, 320, 192))
            assertNull(generator.cachedPreset(id, 512, 256))
        } finally {
            generator.clearCache()
        }
        assertNull(generator.cachedPreset(id, 320, 192))
    }

    @Test fun permissionSnapshotReflectsGrantAndRevocation() {
        val app = RuntimeEnvironment.getApplication()
        val sys = SystemStatsProvider(app, GlassPreferencesRepository(app))
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertTrue(Access.LOCATION in readAccess(app, sys))
        shadowOf(app).denyPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertFalse(Access.LOCATION in readAccess(app, sys))
    }

    @Test fun plugTransitionsAndFullChargeAreDistinct() {
        val ac = BatteryManager.BATTERY_PLUGGED_AC
        assertEquals(PhonePower.CHARGING, PhonePower.resolve(BatteryManager.BATTERY_STATUS_CHARGING, ac))
        assertEquals(PhonePower.DISCHARGING, PhonePower.resolve(BatteryManager.BATTERY_STATUS_CHARGING, 0))
        assertEquals(PhonePower.FULL, PhonePower.resolve(BatteryManager.BATTERY_STATUS_FULL, ac))
        assertEquals(PhonePower.DISCHARGING, PhonePower.resolve(BatteryManager.BATTERY_STATUS_FULL, 0))
        assertEquals(PhonePower.PAUSED, PhonePower.resolve(BatteryManager.BATTERY_STATUS_NOT_CHARGING, ac))
        assertEquals(PhonePower.DISCHARGING, PhonePower.resolve(BatteryManager.BATTERY_STATUS_DISCHARGING, ac))
        assertEquals(PhonePower.UNKNOWN, PhonePower.resolve(-1, -1))
    }

    @Test fun batteryLevelAndStateAreIndependent() {
        val intent = Intent(Intent.ACTION_BATTERY_CHANGED)
            .putExtra(BatteryManager.EXTRA_LEVEL, 50).putExtra(BatteryManager.EXTRA_SCALE, 200)
            .putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            .putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_WIRELESS)
        val first = BatteryUpdates.phoneBattery(intent)
        assertEquals(25, first.levelPct)
        assertTrue(first.isCharging)
        assertEquals(first, BatteryUpdates.phoneBattery(intent))
        intent.putExtra(BatteryManager.EXTRA_PLUGGED, 0)
        assertNotEquals(first, BatteryUpdates.phoneBattery(intent))
        intent.putExtra(BatteryManager.EXTRA_SCALE, 0)
        assertFalse(BatteryUpdates.phoneBattery(intent).isAvailable)
        assertFalse(BatteryUpdates.phoneBattery(null).isAvailable)
    }

    @Test fun everyPinBundleInflatesItsOwnOfflineImage() {
        val app = RuntimeEnvironment.getApplication()
        val layouts = mutableSetOf<Int>()
        WidgetRegistry.catalog.forEach { entry ->
            val bundle = WidgetPickerPreview.extras(app, entry.providerClass)
            val views = requireNotNull(bundle.getParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, RemoteViews::class.java))
            assertTrue(entry.title, layouts.add(views.layoutId))
            val view = views.apply(app, FrameLayout(app)) as ImageView
            assertNotNull(entry.title, view.drawable)
            assertFalse(view.contentDescription.isNullOrBlank())
        }
        assertEquals(35, layouts.size)
    }
}
