package com.liquidglass.widgets

import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.studio.Access
import com.liquidglass.widgets.studio.PrismaticColors
import com.liquidglass.widgets.studio.PrismaticTypography
import com.liquidglass.widgets.studio.missingCoreRuntimeAccess
import com.liquidglass.widgets.studio.runtimeAccessList
import com.liquidglass.widgets.studio.requestableAccess
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiPolishAndPermissionsTest {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Test
    fun legacyStudioUiPrefsDefaultsPermissionsBannerDismissedFalse() {
        val raw = """{"onboardingDone":true,"appearance":"DARK","dynamicColor":false}"""
        val decoded = json.decodeFromString(StudioUiPrefs.serializer(), raw)
        assertTrue(decoded.onboardingDone)
        assertFalse(decoded.permissionsBannerDismissed)
    }

    @Test
    fun prismaticTypographyRaisesLabelLargeForButtons() {
        val type = PrismaticTypography.build()
        assertTrue("Expected labelLarge >= 14sp, was ${type.labelLarge.fontSize}", type.labelLarge.fontSize >= 14.sp)
        assertTrue(type.labelMedium.fontSize >= 12.sp)
        assertTrue(PrismaticColors.Dark.glassFillTop.alpha in 0.5f..0.95f)
        assertTrue(PrismaticColors.Light.glassFillTop.alpha in 0.5f..0.95f)
    }

    @Test
    fun missingCoreRuntimeAccessRespectsHardwareStepSensor() {
        assertEquals(
            listOf(Access.LOCATION, Access.ACTIVITY),
            missingCoreRuntimeAccess(emptySet(), hasStepSensor = true)
        )
        assertEquals(
            listOf(Access.LOCATION),
            missingCoreRuntimeAccess(emptySet(), hasStepSensor = false)
        )
        assertTrue(
            missingCoreRuntimeAccess(setOf(Access.LOCATION, Access.ACTIVITY), hasStepSensor = true).isEmpty()
        )
    }

    @Test
    fun recommendedAccessDoesNotAskForNearbyDevices() {
        assertTrue(missingCoreRuntimeAccess(setOf(Access.LOCATION), hasStepSensor = false).isEmpty())
        assertEquals(listOf(Access.ACTIVITY), missingCoreRuntimeAccess(setOf(Access.LOCATION), true))
        assertEquals(listOf(Access.LOCATION), runtimeAccessList(hasStepSensor = false, hasBluetooth = false))
        assertEquals(listOf(Access.LOCATION, Access.BLUETOOTH), runtimeAccessList(false, true))
    }

    @Test
    fun runtimeAccessListNeverRequestsPreciseLocation() {
        val list = runtimeAccessList(hasStepSensor = true)
        assertTrue(Access.LOCATION in list)
        assertTrue(Access.ACTIVITY in list)
        assertTrue(Access.BLUETOOTH in list)
        assertTrue(list.none { it.permission?.contains("FINE_LOCATION") == true })
    }

    @Test
    fun partialGrantOnlyRequestsEligibleActivity() {
        val both = missingCoreRuntimeAccess(emptySet(), hasStepSensor = true)
        val location = requireNotNull(Access.LOCATION.permission)
        assertEquals(listOf(Access.ACTIVITY), requestableAccess(both, setOf(Access.LOCATION), emptySet()))
        assertEquals(listOf(Access.ACTIVITY), requestableAccess(both, emptySet(), setOf(location)))
        assertEquals(listOf(Access.LOCATION), requestableAccess(both, setOf(Access.ACTIVITY), emptySet()))
        assertTrue(requestableAccess(both, setOf(Access.ACTIVITY), setOf(location)).isEmpty())
    }

    @Test
    fun unavailableSensorOrSpecialAccessCannotBecomeRuntimePrompt() {
        val items = missingCoreRuntimeAccess(emptySet(), false) + listOf(Access.DND, Access.WRITE, Access.USAGE)
        assertEquals(listOf(Access.LOCATION), requestableAccess(items + items, emptySet(), emptyList()))
    }
}
