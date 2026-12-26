package com.liquidglass.widgets

import com.liquidglass.widgets.core.data.WidgetCategory
import com.liquidglass.widgets.core.data.WidgetConfigSchema
import com.liquidglass.widgets.core.data.WidgetConfigSection
import com.liquidglass.widgets.core.data.WidgetRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetConfigSchemaTest {

    @Test
    fun commonOnlyWidgetsDoNotShowUnrelatedSections() {
        val commonOnlyIds = listOf(
            "analog_clock",
            "digital_pill",
            "world_clock",
            "battery_rings",
            "storage_gauge",
            "ram_monitor",
            "quick_toggles",
            "network_speed",
            "step_counter",
            "water_habit",
            "breathing",
            "calculator",
            "screen_time",
            "data_usage",
            "shortcuts_dock",
            "pomodoro",
            "agenda",
            "expense_ring",
            "media_player"
        )
        for (id in commonOnlyIds) {
            val entry = WidgetRegistry.resolveByIdOrAlias(id)!!
            assertTrue(
                "Expected no widget-specific sections for $id, got ${WidgetConfigSchema.sectionsFor(entry)}",
                WidgetConfigSchema.sectionsFor(entry).isEmpty()
            )
        }
    }

    @Test
    fun eachConfigurableWidgetShowsOnlyItsRelevantSections() {
        assertEquals(
            listOf(WidgetConfigSection.FLIP_MODE),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("flip_date"))
        )
        assertEquals(
            listOf(WidgetConfigSection.CONVERTER_MODE),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("currency_unit"))
        )
        assertEquals(
            listOf(WidgetConfigSection.PHOTO_ALBUM),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("photo_frame"))
        )
        assertEquals(
            listOf(WidgetConfigSection.CUSTOM_QUOTE),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("daily_quotes"))
        )
        assertEquals(
            listOf(WidgetConfigSection.COUNTDOWN_EVENT),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("countdown"))
        )
        assertEquals(
            listOf(WidgetConfigSection.TASKS_LIST),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("tasks"))
        )
        assertEquals(
            listOf(WidgetConfigSection.NOTES_DECK),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("notes"))
        )
        assertEquals(
            listOf(WidgetConfigSection.CUSTOM_QUOTE, WidgetConfigSection.WEATHER_CITY),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("smart_stack"))
        )
        assertEquals(
            listOf(WidgetConfigSection.CUSTOM_TEMPLATE, WidgetConfigSection.WEATHER_CITY),
            WidgetConfigSchema.sectionsFor(WidgetRegistry.resolveByIdOrAlias("custom_builder"))
        )
    }

    @Test
    fun allWeatherCategoryWidgetsExposeWeatherCitySection() {
        val weatherEntries = WidgetRegistry.catalog.filter { it.category == WidgetCategory.WEATHER }
        assertEquals(7, weatherEntries.size)
        for (entry in weatherEntries) {
            assertEquals(
                listOf(WidgetConfigSection.WEATHER_CITY),
                WidgetConfigSchema.sectionsFor(entry)
            )
            assertEquals(
                entry,
                WidgetConfigSchema.entryForProviderClassName(entry.providerClass.name)
            )
        }
    }

    @Test
    fun nullOrUnknownProviderFallsBackToCommonControlsOnly() {
        assertTrue(WidgetConfigSchema.sectionsFor(null).isEmpty())
        assertTrue(WidgetConfigSchema.sectionsForProviderClassName(null).isEmpty())
        assertTrue(WidgetConfigSchema.sectionsForProviderClassName("com.example.UnknownWidget").isEmpty())
    }
}
