package com.liquidglass.widgets.core.data

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews
import com.liquidglass.widgets.R

/** Offline, illustrative picker art. No widget ID, personal data, click intents or bitmap IPC. */
object WidgetPickerPreview {
    @JvmStatic
    fun layout(provider: Class<*>): Int = when (provider) {
        com.liquidglass.widgets.widgets.time.AnalogClockWidget::class.java -> R.layout.picker_analog_clock
        com.liquidglass.widgets.widgets.time.DigitalPillClockWidget::class.java -> R.layout.picker_digital_pill_clock
        com.liquidglass.widgets.widgets.time.WorldClockWidget::class.java -> R.layout.picker_world_clock
        com.liquidglass.widgets.widgets.time.FlipDateClockWidget::class.java -> R.layout.picker_flip_date_clock
        com.liquidglass.widgets.widgets.weather.CurrentWeatherWidget::class.java -> R.layout.picker_current_weather
        com.liquidglass.widgets.widgets.weather.HourlyForecastWidget::class.java -> R.layout.picker_hourly_forecast
        com.liquidglass.widgets.widgets.weather.FiveDayForecastWidget::class.java -> R.layout.picker_five_day_forecast
        com.liquidglass.widgets.widgets.weather.UvAqiWidget::class.java -> R.layout.picker_uv_aqi
        com.liquidglass.widgets.widgets.weather.SunMoonArcWidget::class.java -> R.layout.picker_sun_moon_arc
        com.liquidglass.widgets.widgets.system.BatteryRingsWidget::class.java -> R.layout.picker_battery_rings
        com.liquidglass.widgets.widgets.system.StorageGaugeWidget::class.java -> R.layout.picker_storage_gauge
        com.liquidglass.widgets.widgets.system.RamMonitorWidget::class.java -> R.layout.picker_ram_monitor
        com.liquidglass.widgets.widgets.system.QuickTogglesWidget::class.java -> R.layout.picker_quick_toggles
        com.liquidglass.widgets.widgets.health.StepCounterWidget::class.java -> R.layout.picker_step_counter
        com.liquidglass.widgets.widgets.health.WaterHabitWidget::class.java -> R.layout.picker_water_habit
        com.liquidglass.widgets.widgets.health.PhotoFrameWidget::class.java -> R.layout.picker_photo_frame
        com.liquidglass.widgets.widgets.health.DailyQuotesWidget::class.java -> R.layout.picker_daily_quotes
        com.liquidglass.widgets.widgets.health.CountdownWidget::class.java -> R.layout.picker_countdown
        com.liquidglass.widgets.widgets.utility.CalculatorWidget::class.java -> R.layout.picker_calculator
        com.liquidglass.widgets.widgets.utility.ScreenTimeWidget::class.java -> R.layout.picker_screen_time
        com.liquidglass.widgets.widgets.utility.DataUsageWidget::class.java -> R.layout.picker_data_usage
        com.liquidglass.widgets.widgets.utility.CurrencyUnitWidget::class.java -> R.layout.picker_currency_unit
        com.liquidglass.widgets.widgets.smart.SmartStackWidget::class.java -> R.layout.picker_smart_stack
        com.liquidglass.widgets.widgets.productivity.TasksWidget::class.java -> R.layout.picker_tasks
        com.liquidglass.widgets.widgets.productivity.NotesWidget::class.java -> R.layout.picker_notes
        com.liquidglass.widgets.widgets.productivity.PomodoroWidget::class.java -> R.layout.picker_pomodoro
        com.liquidglass.widgets.widgets.utility.ShortcutsDockWidget::class.java -> R.layout.picker_shortcuts_dock
        com.liquidglass.widgets.widgets.media.MediaPlayerWidget::class.java -> R.layout.picker_media_player
        com.liquidglass.widgets.widgets.productivity.AgendaWidget::class.java -> R.layout.picker_agenda
        com.liquidglass.widgets.widgets.productivity.ExpenseRingWidget::class.java -> R.layout.picker_expense_ring
        com.liquidglass.widgets.widgets.system.NetworkSpeedWidget::class.java -> R.layout.picker_network_speed
        com.liquidglass.widgets.widgets.health.BreathingWidget::class.java -> R.layout.picker_breathing
        com.liquidglass.widgets.widgets.weather.RainRadarWidget::class.java -> R.layout.picker_rain_radar
        com.liquidglass.widgets.widgets.weather.CityCompareWidget::class.java -> R.layout.picker_city_compare
        com.liquidglass.widgets.widgets.custom.CustomBuilderWidget::class.java -> R.layout.picker_custom_builder
        else -> 0
    }

    fun extras(context: Context, provider: Class<*>): Bundle {
        val id = layout(provider)
        return Bundle().apply {
            if (id != 0) putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, RemoteViews(context.packageName, id))
        }
    }
}
