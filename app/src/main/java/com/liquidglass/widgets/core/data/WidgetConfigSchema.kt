package com.liquidglass.widgets.core.data

/**
 * Widget-specific configuration sections shown inside [com.liquidglass.widgets.studio.WidgetConfigActivity].
 *
 * Common controls (widget preview, custom widget label, Glass Preset, Surface Finish,
 * Text Scale, and Smart Contrast override) are always shown for every widget.
 */
enum class WidgetConfigSection {
    WEATHER_CITY,
    FLIP_MODE,
    CONVERTER_MODE,
    PHOTO_ALBUM,
    CUSTOM_QUOTE,
    COUNTDOWN_EVENT,
    TASKS_LIST,
    NOTES_DECK,
    CUSTOM_TEMPLATE
}

object WidgetConfigSchema {

    private val WEATHER_WIDGET_IDS = setOf(
        "current_weather",
        "hourly_forecast",
        "five_day",
        "uv_aqi",
        "sun_moon_arc",
        "rain_radar",
        "city_compare",
        "smart_stack",
        "custom_builder"
    )

    /**
     * Resolves the ordered list of widget-specific configuration sections for [entry].
     * Unknown/null providers receive only common appearance & label controls.
     */
    fun sectionsFor(entry: WidgetCatalogEntry?): List<WidgetConfigSection> {
        if (entry == null) return emptyList()
        return buildList {
            if (entry.id == "custom_builder") add(WidgetConfigSection.CUSTOM_TEMPLATE)
            if (entry.id == "tasks") add(WidgetConfigSection.TASKS_LIST)
            if (entry.id == "notes") add(WidgetConfigSection.NOTES_DECK)
            if (entry.id == "photo_frame") add(WidgetConfigSection.PHOTO_ALBUM)
            if (entry.id == "countdown") add(WidgetConfigSection.COUNTDOWN_EVENT)
            if (entry.id == "daily_quotes" || entry.id == "smart_stack") add(WidgetConfigSection.CUSTOM_QUOTE)
            if (entry.id == "flip_date") add(WidgetConfigSection.FLIP_MODE)
            if (entry.id == "currency_unit") add(WidgetConfigSection.CONVERTER_MODE)
            if (entry.id in WEATHER_WIDGET_IDS) add(WidgetConfigSection.WEATHER_CITY)
        }
    }

    fun sectionsForProviderClassName(className: String?): List<WidgetConfigSection> {
        if (className.isNullOrBlank()) return emptyList()
        val entry = WidgetRegistry.catalog.firstOrNull { it.providerClass.name == className }
        return sectionsFor(entry)
    }

    fun entryForProviderClassName(className: String?): WidgetCatalogEntry? {
        if (className.isNullOrBlank()) return null
        return WidgetRegistry.catalog.firstOrNull { it.providerClass.name == className }
    }
}
