package com.liquidglass.widgets.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.liquidglass.widgets.core.data.CurrencyRepository
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.util.CalculatorEngine
import com.liquidglass.widgets.widgets.health.DailyQuotesWidget
import com.liquidglass.widgets.widgets.health.PhotoFrameWidget
import com.liquidglass.widgets.widgets.health.StepCounterWidget
import com.liquidglass.widgets.widgets.health.WaterHabitWidget
import com.liquidglass.widgets.widgets.system.BatteryRingsWidget
import com.liquidglass.widgets.widgets.system.QuickTogglesWidget
import com.liquidglass.widgets.widgets.system.RamMonitorWidget
import com.liquidglass.widgets.widgets.utility.CalculatorWidget
import com.liquidglass.widgets.widgets.utility.CurrencyUnitWidget
import com.liquidglass.widgets.widgets.weather.CurrentWeatherWidget
import com.liquidglass.widgets.widgets.weather.FiveDayForecastWidget
import com.liquidglass.widgets.widgets.weather.HourlyForecastWidget
import com.liquidglass.widgets.widgets.weather.SunMoonArcWidget
import com.liquidglass.widgets.widgets.weather.UvAqiWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles all instant on-widget interactive button taps using goAsync() so
 * updates feel crisp directly on the Android home screen.
 */
class WidgetActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_WATER_ADD = "com.liquidglass.widgets.ACTION_WATER_ADD"
        const val ACTION_WATER_SUB = "com.liquidglass.widgets.ACTION_WATER_SUB"
        const val ACTION_HABIT_TOGGLE = "com.liquidglass.widgets.ACTION_HABIT_TOGGLE"
        const val ACTION_QUOTE_SHUFFLE = "com.liquidglass.widgets.ACTION_QUOTE_SHUFFLE"
        const val ACTION_PHOTO_NEXT = "com.liquidglass.widgets.ACTION_PHOTO_NEXT"
        const val ACTION_CALC_KEY = "com.liquidglass.widgets.ACTION_CALC_KEY"
        const val ACTION_CURRENCY_SWAP = "com.liquidglass.widgets.ACTION_CURRENCY_SWAP"
        const val ACTION_CONVERTER_MODE = "com.liquidglass.widgets.ACTION_CONVERTER_MODE"
        const val ACTION_REFRESH_WEATHER = "com.liquidglass.widgets.ACTION_REFRESH_WEATHER"
        const val ACTION_REFRESH_SYSTEM = "com.liquidglass.widgets.ACTION_REFRESH_SYSTEM"
        const val ACTION_REFRESH_STEPS = "com.liquidglass.widgets.ACTION_REFRESH_STEPS"
        const val ACTION_TOGGLE_TORCH = "com.liquidglass.widgets.ACTION_TOGGLE_TORCH"
        const val ACTION_TOGGLE_DND = "com.liquidglass.widgets.ACTION_TOGGLE_DND"
        const val ACTION_TOGGLE_RINGER = "com.liquidglass.widgets.ACTION_TOGGLE_RINGER"
        const val ACTION_TOGGLE_ROTATE = "com.liquidglass.widgets.ACTION_TOGGLE_ROTATE"
        const val EXTRA_CALC_KEY = "extra_calc_key"
        private const val WEATHER_REFRESH_DEBOUNCE_MS = 15_000L
        @Volatile private var lastManualWeatherRefreshMs: Long = 0L
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = GlassPreferencesRepository(context)
                val sys = SystemStatsProvider(context, prefs)
                when (intent.action) {
                    ACTION_WATER_ADD -> {
                        val s = prefs.getHydrationState()
                        prefs.saveHydrationState(s.copy(consumedMl = (s.consumedMl + 250).coerceAtMost(8000)))
                        SyncWorkers.refreshProviders(context, listOf(WaterHabitWidget::class.java))
                    }
                    ACTION_WATER_SUB -> {
                        val s = prefs.getHydrationState()
                        prefs.saveHydrationState(s.copy(consumedMl = (s.consumedMl - 250).coerceAtLeast(0)))
                        SyncWorkers.refreshProviders(context, listOf(WaterHabitWidget::class.java))
                    }
                    ACTION_HABIT_TOGGLE -> {
                        val s = prefs.getHydrationState()
                        prefs.saveHydrationState(s.copy(habitDoneToday = !s.habitDoneToday))
                        SyncWorkers.refreshProviders(context, listOf(WaterHabitWidget::class.java))
                    }
                    ACTION_QUOTE_SHUFFLE -> {
                        prefs.shuffleQuote()
                        SyncWorkers.refreshProviders(context, listOf(DailyQuotesWidget::class.java))
                    }
                    ACTION_PHOTO_NEXT -> {
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            val ov = prefs.getWidgetOverride(appWidgetId)
                            val count = ov.photoUris.size.coerceAtLeast(1)
                            prefs.saveWidgetOverride(appWidgetId, ov.copy(activePhotoIndex = (ov.activePhotoIndex + 1) % count))
                        }
                        SyncWorkers.refreshProviders(context, listOf(PhotoFrameWidget::class.java))
                    }
                    ACTION_CALC_KEY -> {
                        val key = intent.getStringExtra(EXTRA_CALC_KEY) ?: return@launch
                        val next = CalculatorEngine.press(prefs.getCalculatorState(), key)
                        prefs.saveCalculatorState(next)
                        SyncWorkers.refreshProviders(context, listOf(CalculatorWidget::class.java))
                    }
                    ACTION_CURRENCY_SWAP -> {
                        val units = prefs.getUnitsConfig()
                        val swapped = units.copy(baseCurrency = units.targetCurrency, targetCurrency = units.baseCurrency)
                        prefs.saveUnitsConfig(swapped)
                        CurrencyRepository(prefs).getRate(swapped.baseCurrency, swapped.targetCurrency, forceRefresh = true)
                        SyncWorkers.refreshProviders(context, listOf(CurrencyUnitWidget::class.java))
                    }
                    ACTION_CONVERTER_MODE -> {
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            val ov = prefs.getWidgetOverride(appWidgetId)
                            prefs.saveWidgetOverride(appWidgetId, ov.copy(converterMode = ov.converterMode.next()))
                        }
                        SyncWorkers.refreshProviders(context, listOf(CurrencyUnitWidget::class.java))
                    }
                    ACTION_REFRESH_WEATHER -> {
                        val now = System.currentTimeMillis()
                        val shouldForce = (now - lastManualWeatherRefreshMs) >= WEATHER_REFRESH_DEBOUNCE_MS
                        if (shouldForce) {
                            lastManualWeatherRefreshMs = now
                            WeatherRepository(context, prefs).getWeather(forceRefresh = true)
                        }
                        SyncWorkers.refreshProviders(
                            context,
                            listOf(
                                CurrentWeatherWidget::class.java,
                                HourlyForecastWidget::class.java,
                                FiveDayForecastWidget::class.java,
                                UvAqiWidget::class.java,
                                SunMoonArcWidget::class.java
                            )
                        )
                    }
                    ACTION_REFRESH_SYSTEM -> {
                        SyncWorkers.refreshProviders(context, listOf(BatteryRingsWidget::class.java, RamMonitorWidget::class.java))
                    }
                    ACTION_REFRESH_STEPS -> {
                        SyncWorkers.refreshProviders(context, listOf(StepCounterWidget::class.java))
                    }
                    ACTION_TOGGLE_TORCH -> {
                        sys.toggleTorch()
                        SyncWorkers.refreshProviders(context, listOf(QuickTogglesWidget::class.java))
                    }
                    ACTION_TOGGLE_DND -> {
                        sys.toggleDnd()
                        SyncWorkers.refreshProviders(context, listOf(QuickTogglesWidget::class.java))
                    }
                    ACTION_TOGGLE_RINGER -> {
                        sys.cycleRingerMode()
                        SyncWorkers.refreshProviders(context, listOf(QuickTogglesWidget::class.java))
                    }
                    ACTION_TOGGLE_ROTATE -> {
                        sys.toggleAutoRotate()
                        SyncWorkers.refreshProviders(context, listOf(QuickTogglesWidget::class.java))
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
