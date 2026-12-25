package com.liquidglass.widgets.core.data

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.liquidglass.widgets.widgets.health.StepCounterWidget
import com.liquidglass.widgets.widgets.utility.CurrencyUnitWidget
import com.liquidglass.widgets.widgets.weather.CityCompareWidget
import com.liquidglass.widgets.widgets.weather.CurrentWeatherWidget
import com.liquidglass.widgets.widgets.weather.FiveDayForecastWidget
import com.liquidglass.widgets.widgets.weather.HourlyForecastWidget
import com.liquidglass.widgets.widgets.weather.RainRadarWidget
import com.liquidglass.widgets.widgets.weather.SunMoonArcWidget
import com.liquidglass.widgets.widgets.weather.UvAqiWidget
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = GlassPreferencesRepository(applicationContext)
        val repo = WeatherRepository(applicationContext, prefs)
        val snap = repo.getWeather(forceRefresh = true)
        repo.getSecondaryWeather(forceRefresh = true)
        SyncWorkers.refreshProviders(
            applicationContext,
            listOf(
                CurrentWeatherWidget::class.java,
                HourlyForecastWidget::class.java,
                FiveDayForecastWidget::class.java,
                UvAqiWidget::class.java,
                SunMoonArcWidget::class.java,
                RainRadarWidget::class.java,
                CityCompareWidget::class.java
            )
        )
        return if (snap.lastError != null && runAttemptCount < 3) Result.retry() else Result.success()
    }
}

class CurrencySyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = GlassPreferencesRepository(applicationContext)
        val units = prefs.getUnitsConfig()
        val snap = CurrencyRepository(prefs).getRate(units.baseCurrency, units.targetCurrency, forceRefresh = true)
        SyncWorkers.refreshProviders(applicationContext, listOf(CurrencyUnitWidget::class.java))
        return if (snap.source == "Offline Cache" && runAttemptCount < 3) Result.retry() else Result.success()
    }
}

class HealthSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = GlassPreferencesRepository(applicationContext)
        StepRepository(applicationContext, prefs).getTodaySteps()
        SyncWorkers.refreshProviders(applicationContext, listOf(StepCounterWidget::class.java))
        return Result.success()
    }
}

object SyncWorkers {

    fun effectiveIntervalMinutes(requestedMinutes: Int, batterySaver: Boolean): Long {
        val safe = requestedMinutes.coerceIn(30, 360)
        return (if (batterySaver) maxOf(safe, 60) else safe).toLong()
    }

    fun scheduleAll(context: Context, replace: Boolean = false) {
        val prefs = GlassPreferencesRepository(context)
        val ui = runCatching { runBlocking { prefs.getUiPrefs() } }.getOrDefault(StudioUiPrefs())
        val intervalMin = effectiveIntervalMinutes(ui.refreshMinutes, ui.batterySaver)
        val policy = if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP

        val wm = WorkManager.getInstance(context)
        val netConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val weatherReq = PeriodicWorkRequestBuilder<WeatherSyncWorker>(intervalMin, TimeUnit.MINUTES)
            .setConstraints(netConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        val currencyReq = PeriodicWorkRequestBuilder<CurrencySyncWorker>(maxOf(360L, intervalMin), TimeUnit.MINUTES)
            .setConstraints(netConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        val healthReq = PeriodicWorkRequestBuilder<HealthSyncWorker>(intervalMin, TimeUnit.MINUTES)
            .build()

        wm.enqueueUniquePeriodicWork("weather_sync", policy, weatherReq)
        wm.enqueueUniquePeriodicWork("currency_sync", policy, currencyReq)
        wm.enqueueUniquePeriodicWork("health_sync", policy, healthReq)
    }

    fun refreshProviders(context: Context, providers: List<Class<*>>) {
        val mgr = AppWidgetManager.getInstance(context)
        providers.forEach { cls ->
            val cn = ComponentName(context, cls)
            val ids = mgr.getAppWidgetIds(cn)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, cls).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    fun refreshAllWidgets(context: Context) {
        refreshProviders(context, WidgetRegistry.allProviderClasses)
    }
}
