package com.liquidglass.widgets

import com.liquidglass.widgets.core.billing.LocalPreviewBillingBridge
import com.liquidglass.widgets.core.billing.ProCatalog
import com.liquidglass.widgets.core.billing.ProTier
import com.liquidglass.widgets.core.data.CustomWidgetMetric
import com.liquidglass.widgets.core.data.CustomWidgetTapAction
import com.liquidglass.widgets.core.data.CustomWidgetTemplate
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class P3FeaturesTest {

    @Test
    fun customBuilderWidgetIsRegisteredAs35thWidget() {
        assertEquals(35, WidgetRegistry.count)
        assertNotNull(WidgetRegistry.resolveByIdOrAlias("custom_builder"))
    }

    @Test
    fun scaledSpClampsTextScaleSafely() {
        assertEquals(12f, BaseGlassWidgetProvider.scaledSp(12f, 100), 0.001f)
        assertEquals(10.8f, BaseGlassWidgetProvider.scaledSp(12f, 90), 0.001f)
        assertEquals(13.2f, BaseGlassWidgetProvider.scaledSp(12f, 110), 0.001f)
        // Clamps extreme values cleanly
        assertEquals(10.2f, BaseGlassWidgetProvider.scaledSp(12f, 40), 0.001f)
        assertEquals(14.4f, BaseGlassWidgetProvider.scaledSp(12f, 200), 0.001f)
    }

    @Test
    fun customWidgetTemplateRoundTripsAndLegacyOverrideDefaultsTextScale() {
        val tmpl = CustomWidgetTemplate(
            title = "FOCUS",
            subtitle = "Deep work block",
            metric = CustomWidgetMetric.CUSTOM_TEXT,
            customValue = "Ship P3",
            showKicker = true,
            tapAction = CustomWidgetTapAction.REFRESH
        )
        val encoded = Json.encodeToString(CustomWidgetTemplate.serializer(), tmpl)
        assertEquals(tmpl, Json.decodeFromString(CustomWidgetTemplate.serializer(), encoded))

        val legacyJson = """{"photoCaption":"Trip"}"""
        val decoded = lenientJson.decodeFromString(WidgetConfigOverride.serializer(), legacyJson)
        assertEquals(100, decoded.textScalePct)
    }

    private companion object {
        val lenientJson = Json { ignoreUnknownKeys = true }
    }

    @Test
    fun proEntitlementBridgeIsHonestAndCoreWidgetsStayFree() {
        assertFalse(LocalPreviewBillingBridge.isPlayBillingConnected)
        assertEquals(ProTier.FREE, LocalPreviewBillingBridge.activeTier())
        assertEquals(34, ProCatalog.coreWidgetCountAlwaysFree)
        assertTrue(ProCatalog.features.any { it.includedInFree })
        assertTrue(ProCatalog.features.any { !it.includedInFree })
    }
}
