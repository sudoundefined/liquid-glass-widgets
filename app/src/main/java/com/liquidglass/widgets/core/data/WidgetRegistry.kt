package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.widgets.health.BreathingWidget
import com.liquidglass.widgets.widgets.health.CountdownWidget
import com.liquidglass.widgets.widgets.health.DailyQuotesWidget
import com.liquidglass.widgets.widgets.health.PhotoFrameWidget
import com.liquidglass.widgets.widgets.health.StepCounterWidget
import com.liquidglass.widgets.widgets.health.WaterHabitWidget
import com.liquidglass.widgets.widgets.system.BatteryRingsWidget
import com.liquidglass.widgets.widgets.system.NetworkSpeedWidget
import com.liquidglass.widgets.widgets.system.QuickTogglesWidget
import com.liquidglass.widgets.widgets.system.RamMonitorWidget
import com.liquidglass.widgets.widgets.system.StorageGaugeWidget
import com.liquidglass.widgets.widgets.time.AnalogClockWidget
import com.liquidglass.widgets.widgets.time.DigitalPillClockWidget
import com.liquidglass.widgets.widgets.time.FlipDateClockWidget
import com.liquidglass.widgets.widgets.time.WorldClockWidget
import com.liquidglass.widgets.widgets.utility.CalculatorWidget
import com.liquidglass.widgets.widgets.utility.CurrencyUnitWidget
import com.liquidglass.widgets.widgets.utility.DataUsageWidget
import com.liquidglass.widgets.widgets.utility.ScreenTimeWidget
import com.liquidglass.widgets.widgets.custom.CustomBuilderWidget
import com.liquidglass.widgets.widgets.media.MediaPlayerWidget
import com.liquidglass.widgets.widgets.productivity.AgendaWidget
import com.liquidglass.widgets.widgets.productivity.ExpenseRingWidget
import com.liquidglass.widgets.widgets.productivity.NotesWidget
import com.liquidglass.widgets.widgets.productivity.PomodoroWidget
import com.liquidglass.widgets.widgets.productivity.TasksWidget
import com.liquidglass.widgets.widgets.smart.SmartStackWidget
import com.liquidglass.widgets.widgets.utility.ShortcutsDockWidget
import com.liquidglass.widgets.widgets.weather.CityCompareWidget
import com.liquidglass.widgets.widgets.weather.CurrentWeatherWidget
import com.liquidglass.widgets.widgets.weather.FiveDayForecastWidget
import com.liquidglass.widgets.widgets.weather.HourlyForecastWidget
import com.liquidglass.widgets.widgets.weather.RainRadarWidget
import com.liquidglass.widgets.widgets.weather.SunMoonArcWidget
import com.liquidglass.widgets.widgets.weather.UvAqiWidget

enum class WidgetCategory(val label: String, val dotColorHex: Long) {
    ALL("All", 0xFFB8F3DF),
    TIME("Time", 0xFF8FBDFF),
    WEATHER("Weather", 0xFFF9D06E),
    SYSTEM("System", 0xFF78E1B7),
    HEALTH("Health", 0xFFF4A3C6),
    UTILITY("Utility", 0xFF8FBDFF),
    PRODUCTIVITY("Productivity", 0xFFA3A3FB),
    CUSTOM("Custom", 0xFFB6A6D5)
}

data class WidgetCatalogEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val sizeLabel: String,
    val category: WidgetCategory,
    val providerClass: Class<*>,
    val legacyIds: Set<String> = emptySet(),
    val supportedSizes: List<String> = sizeLabel.split("/").map { it.trim() },
    val permissionNote: String = "No permissions required",
    val dataSourceNote: String = "Local"
)

object WidgetRegistry {
    val catalog: List<WidgetCatalogEntry> = listOf(
        // Time & Date (4)
        WidgetCatalogEntry("analog_clock", "Analog Clock", "Glass dial & luminous second hand", "2×2", WidgetCategory.TIME, AnalogClockWidget::class.java),
        WidgetCatalogEntry("digital_pill", "Digital Pill Clock", "Capsule clock, date & next alarm", "4×1 / 4×2", WidgetCategory.TIME, DigitalPillClockWidget::class.java, legacyIds = setOf("digital_pill_clock")),
        WidgetCatalogEntry("world_clock", "World Clock", "Four time zones with local times", "4×2", WidgetCategory.TIME, WorldClockWidget::class.java),
        WidgetCatalogEntry("flip_date", "Flip Clock & Date", "Split flip tiles or minimal date", "2×2 / 4×2", WidgetCategory.TIME, FlipDateClockWidget::class.java, legacyIds = setOf("flip_date_clock")),

        // Weather (7)
        WidgetCatalogEntry("current_weather", "Current Weather", "Local conditions at a glance", "2×2 / 4×1 / 4×2", WidgetCategory.WEATHER, CurrentWeatherWidget::class.java, permissionNote = "Optional Location", dataSourceNote = "Open-Meteo"),
        WidgetCatalogEntry("hourly_forecast", "Hourly Forecast", "6-hour strip & rain chance", "4×2", WidgetCategory.WEATHER, HourlyForecastWidget::class.java, permissionNote = "Optional Location", dataSourceNote = "Open-Meteo"),
        WidgetCatalogEntry("five_day", "5-Day Forecast", "Gradient temperature range bars", "4×2 / 4×4", WidgetCategory.WEATHER, FiveDayForecastWidget::class.java, legacyIds = setOf("five_day_forecast"), permissionNote = "Optional Location", dataSourceNote = "Open-Meteo"),
        WidgetCatalogEntry("uv_aqi", "UV & Air Quality", "UV index, AQI, humidity & wind", "2×2 / 4×2", WidgetCategory.WEATHER, UvAqiWidget::class.java, permissionNote = "Optional Location", dataSourceNote = "Open-Meteo"),
        WidgetCatalogEntry("sun_moon_arc", "Sun & Moon Arc", "Solar path, sunrise & moon phase", "2×2 / 4×2", WidgetCategory.WEATHER, SunMoonArcWidget::class.java, permissionNote = "Optional Location", dataSourceNote = "Open-Meteo"),
        WidgetCatalogEntry("rain_radar", "Rain Radar", "Hourly rain chance ring & 4h strip", "4×2", WidgetCategory.WEATHER, RainRadarWidget::class.java, permissionNote = "Optional Location", dataSourceNote = "Open-Meteo"),
        WidgetCatalogEntry("city_compare", "City Compare", "Dual-city live weather side-by-side", "4×2", WidgetCategory.WEATHER, CityCompareWidget::class.java, permissionNote = "Optional Location", dataSourceNote = "Open-Meteo"),

        // System & Battery (5)
        WidgetCatalogEntry("battery_rings", "Battery Rings", "Phone & connected device power", "2×2 / 4×2", WidgetCategory.SYSTEM, BatteryRingsWidget::class.java, permissionNote = "Optional Bluetooth", dataSourceNote = "BatteryManager"),
        WidgetCatalogEntry("storage_gauge", "Storage Gauge", "Used & free internal storage ring", "2×2", WidgetCategory.SYSTEM, StorageGaugeWidget::class.java, dataSourceNote = "StatFs"),
        WidgetCatalogEntry("ram_monitor", "RAM Monitor", "Live memory usage & refresh tap", "2×2", WidgetCategory.SYSTEM, RamMonitorWidget::class.java, dataSourceNote = "ActivityManager"),
        WidgetCatalogEntry("quick_toggles", "Quick Toggles", "Torch, DND, ringer & rotate pills", "4×1 / 4×2", WidgetCategory.SYSTEM, QuickTogglesWidget::class.java, permissionNote = "Optional DND / Write"),
        WidgetCatalogEntry("network_speed", "Network Status", "Active transport & session bytes", "2×2", WidgetCategory.SYSTEM, NetworkSpeedWidget::class.java, dataSourceNote = "TrafficStats"),

        // Health & Lifestyle (6)
        WidgetCatalogEntry("step_counter", "Step Counter", "Daily steps & activity goal ring", "2×2 / 4×2", WidgetCategory.HEALTH, StepCounterWidget::class.java, permissionNote = "Optional Activity", dataSourceNote = "Step Sensor"),
        WidgetCatalogEntry("water_habit", "Water & Habit", "+250ml hydration & habit check", "2×2 / 4×2", WidgetCategory.HEALTH, WaterHabitWidget::class.java),
        WidgetCatalogEntry("photo_frame", "Photo Frame", "Frosted squircle frame & rotation", "2×2 / 4×4", WidgetCategory.HEALTH, PhotoFrameWidget::class.java, permissionNote = "Photo Picker"),
        WidgetCatalogEntry("daily_quotes", "Daily Quotes", "Curated quotes with tap shuffle", "2×2 / 4×2", WidgetCategory.HEALTH, DailyQuotesWidget::class.java),
        WidgetCatalogEntry("countdown", "Event Countdown", "Days remaining & progress pill", "2×2 / 4×2", WidgetCategory.HEALTH, CountdownWidget::class.java),
        WidgetCatalogEntry("breathing", "4-7-8 Breathing", "Tap-guided calm breathing cue ring", "2×2", WidgetCategory.HEALTH, BreathingWidget::class.java),

        // Smart Utility (5)
        WidgetCatalogEntry("calculator", "Calculator", "Quick calculations on home screen", "4×4", WidgetCategory.UTILITY, CalculatorWidget::class.java),
        WidgetCatalogEntry("screen_time", "Screen Time", "Today's usage ring & top 3 apps", "2×2 / 4×2", WidgetCategory.UTILITY, ScreenTimeWidget::class.java, permissionNote = "Optional Usage Access", dataSourceNote = "UsageStats"),
        WidgetCatalogEntry("data_usage", "Data Usage", "Daily & monthly Wi-Fi vs mobile", "2×2 / 4×1 / 4×2", WidgetCategory.UTILITY, DataUsageWidget::class.java, permissionNote = "Optional Usage Access", dataSourceNote = "NetworkStats"),
        WidgetCatalogEntry("currency_unit", "Currency & Units", "Live rates & unit converter", "2×2 / 4×2", WidgetCategory.UTILITY, CurrencyUnitWidget::class.java, dataSourceNote = "Frankfurter / er-api"),
        WidgetCatalogEntry("shortcuts_dock", "Shortcuts Dock", "Phone, Camera, Web & Studio pills", "4×1", WidgetCategory.UTILITY, ShortcutsDockWidget::class.java),

        // Productivity, Smart & Custom (8)
        WidgetCatalogEntry("smart_stack", "Glascend Stack", "Rotating weather, clock, battery & more", "4×2", WidgetCategory.CUSTOM, SmartStackWidget::class.java, dataSourceNote = "Multi-source"),
        WidgetCatalogEntry("tasks", "Tasks Checklist", "Interactive 3-item local checklist", "2×2 / 4×2", WidgetCategory.PRODUCTIVITY, TasksWidget::class.java),
        WidgetCatalogEntry("notes", "Glass Notes", "3-note frosted deck with tap-cycle", "2×2 / 4×2", WidgetCategory.PRODUCTIVITY, NotesWidget::class.java),
        WidgetCatalogEntry("pomodoro", "Pomodoro Focus", "Native focus/break countdown timer", "4×2", WidgetCategory.PRODUCTIVITY, PomodoroWidget::class.java),
        WidgetCatalogEntry("agenda", "Agenda Shortcut", "Date card opening Calendar app", "2×2 / 4×2", WidgetCategory.PRODUCTIVITY, AgendaWidget::class.java),
        WidgetCatalogEntry("expense_ring", "Expense Ring", "Daily budget ring with currency symbol", "4×2", WidgetCategory.PRODUCTIVITY, ExpenseRingWidget::class.java),
        WidgetCatalogEntry("media_player", "Media Controls", "Universal play, pause & skip keys", "4×2", WidgetCategory.CUSTOM, MediaPlayerWidget::class.java, dataSourceNote = "AudioManager"),
        WidgetCatalogEntry("custom_builder", "Custom Card", "User-configured glass widget template", "2×2 / 4×2", WidgetCategory.CUSTOM, CustomBuilderWidget::class.java, dataSourceNote = "Builder template")
    )

    val count: Int get() = catalog.size

    val allProviderClasses: List<Class<*>> = catalog.map { it.providerClass }

    fun resolveByIdOrAlias(id: String): WidgetCatalogEntry? =
        catalog.firstOrNull { it.id == id || id in it.legacyIds }

    fun filter(
        category: WidgetCategory,
        query: String,
        favoritesOnly: Boolean,
        favoriteIds: Set<String>
    ): List<WidgetCatalogEntry> {
        val q = query.trim().lowercase()
        val canonicalFavs = favoriteIds.mapNotNull { resolveByIdOrAlias(it)?.id }.toSet()
        return catalog.filter { entry ->
            val catOk = when (category) {
                WidgetCategory.ALL -> true
                WidgetCategory.PRODUCTIVITY -> entry.category == WidgetCategory.PRODUCTIVITY || entry.id in setOf("countdown", "screen_time", "world_clock")
                WidgetCategory.CUSTOM -> entry.category == WidgetCategory.CUSTOM || entry.id in setOf("photo_frame", "daily_quotes", "flip_date")
                else -> entry.category == category
            }
            val favOk = !favoritesOnly || entry.id in canonicalFavs
            val queryOk = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.subtitle.lowercase().contains(q) ||
                entry.category.label.lowercase().contains(q) ||
                entry.permissionNote.lowercase().contains(q)
            catOk && favOk && queryOk
        }
    }
}
