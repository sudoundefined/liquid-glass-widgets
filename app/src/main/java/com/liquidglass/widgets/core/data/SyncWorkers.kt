package com.liquidglass.widgets.core.data

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.liquidglass.widgets.widgets.health.StepCounterWidget
import com.liquidglass.widgets.widgets.smart.SmartStackWidget
import com.liquidglass.widgets.widgets.custom.CustomBuilderWidget
import com.liquidglass.widgets.widgets.productivity.PomodoroWidget
import com.liquidglass.widgets.widgets.utility.CurrencyUnitWidget
import com.liquidglass.widgets.widgets.weather.CityCompareWidget
import com.liquidglass.widgets.widgets.weather.CurrentWeatherWidget
import com.liquidglass.widgets.widgets.weather.FiveDayForecastWidget
import com.liquidglass.widgets.widgets.weather.HourlyForecastWidget
import com.liquidglass.widgets.widgets.weather.RainRadarWidget
import com.liquidglass.widgets.widgets.weather.SunMoonArcWidget
import com.liquidglass.widgets.widgets.weather.UvAqiWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = GlassPreferencesRepository(applicationContext)
        val repo = WeatherRepository(applicationContext, prefs)
        // The exact consumers are shared with scheduling, including custom templates and stacks.
        val mgr = AppWidgetManager.getInstance(applicationContext)
        val wxIds = SyncWorkers.weatherProviders.flatMap { provider ->
            mgr.getAppWidgetIds(ComponentName(applicationContext, provider)).filter { id ->
                when (provider) {
                    SmartStackWidget::class.java -> "WEATHER" in prefs.getSmartStackConfig(id).slides
                    CustomBuilderWidget::class.java -> prefs.getCustomTemplateForWidget(id).blocks.any { it.type == CustomBlockType.WEATHER }
                    else -> true
                }
            }
        }.distinct()
        if (wxIds.isEmpty()) return Result.success()
        val snap = if (wxIds.any { prefs.getWidgetOverride(it).instanceCityName.isNullOrBlank() })
            repo.getWeather(forceRefresh = true) else WeatherSnapshot()
        val secondary = if (SyncWorkers.hasWidgets(applicationContext, listOf(CityCompareWidget::class.java)))
            repo.getSecondaryWeather(forceRefresh = true) else null
        val instances: List<Pair<Int, WidgetConfigOverride>> = buildList {
            for (id in wxIds) {
                val ov = prefs.getWidgetOverride(id)
                if (!ov.instanceCityName.isNullOrBlank()) add(id to ov)
            }
        }
        if (instances.isNotEmpty()) {
            repo.syncDeduplicatedInstanceCities(instances, globalSnapshot = snap)
        }
        if (snap.hasData && snap.lastError == null) {
            wxIds.forEach { id ->
                val ov = prefs.getWidgetOverride(id)
                if (ov.instanceCityName.isNullOrBlank()) {
                    prefs.recordFetchSuccess(id, snap.updatedAtMs)
                }
            }
        }

        SyncWorkers.refreshProviders(
            applicationContext,
            SyncWorkers.weatherProviders
        )
        val instanceFailed = instances.any { (id, _) -> prefs.getInstanceWeatherCache(id)?.lastError != null }
        return if (((!snap.permissionMissing && snap.lastError != null) || secondary?.lastError != null || instanceFailed) && runAttemptCount < 3) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}

class CurrencySyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = GlassPreferencesRepository(applicationContext)
        if (!SyncWorkers.hasWidgets(applicationContext, SyncWorkers.currencyProviders)) return Result.success()
        val units = prefs.getUnitsConfig()
        val snap = CurrencyRepository(prefs).getRate(units.baseCurrency, units.targetCurrency, forceRefresh = true)
        SyncWorkers.refreshProviders(applicationContext, listOf(CurrencyUnitWidget::class.java))
        return if (snap.lastError != null && runAttemptCount < 3) Result.retry() else Result.success()
    }
}

class HealthSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = GlassPreferencesRepository(applicationContext)
        if (!SyncWorkers.hasWidgets(applicationContext, SyncWorkers.healthProviders)) return Result.success()
        StepRepository(applicationContext, prefs).getTodaySteps()
        SyncWorkers.refreshProviders(applicationContext, SyncWorkers.healthProviders)
        return Result.success()
    }
}

class PomodoroFinishWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        SyncWorkers.refreshProviders(applicationContext, listOf(PomodoroWidget::class.java))
        return Result.success()
    }
}

object SyncWorkers {
    val weatherProviders: List<Class<*>> = listOf(CurrentWeatherWidget::class.java,
        HourlyForecastWidget::class.java, FiveDayForecastWidget::class.java, UvAqiWidget::class.java,
        SunMoonArcWidget::class.java, RainRadarWidget::class.java, CityCompareWidget::class.java,
        SmartStackWidget::class.java, CustomBuilderWidget::class.java)
    val currencyProviders: List<Class<*>> = listOf(CurrencyUnitWidget::class.java)
    val healthProviders: List<Class<*>> = listOf(StepCounterWidget::class.java, SmartStackWidget::class.java)
    fun hasWidgets(context: Context, providers: List<Class<*>>): Boolean {
        val mgr = AppWidgetManager.getInstance(context)
        return providers.any { mgr.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
    }


    fun effectiveIntervalMinutes(requestedMinutes: Int, batterySaver: Boolean): Long {
        val safe = requestedMinutes.coerceIn(30, 360)
        return (if (batterySaver) maxOf(safe, 60) else safe).toLong()
    }

    /** Non-blocking async scheduler safe from receivers & UI. */
    suspend fun scheduleAllAsync(context: Context, replace: Boolean = false) {
        val prefs = GlassPreferencesRepository(context.applicationContext)
        val ui = runCatching { prefs.getUiPrefs() }.getOrDefault(StudioUiPrefs())
        scheduleWithPrefs(context.applicationContext, ui, replace)
    }

    /** Launches scheduling asynchronously without ever blocking the caller thread (no runBlocking). */
    fun scheduleAll(context: Context, replace: Boolean = false) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            scheduleAllAsync(appCtx, replace)
        }
    }

    private fun scheduleWithPrefs(context: Context, ui: StudioUiPrefs, replace: Boolean) {
        BatteryUpdates.reconcile(context)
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

        if (hasWidgets(context, weatherProviders)) wm.enqueueUniquePeriodicWork("weather_sync", policy, weatherReq)
        else wm.cancelUniqueWork("weather_sync")
        if (hasWidgets(context, currencyProviders)) wm.enqueueUniquePeriodicWork("currency_sync", policy, currencyReq)
        else wm.cancelUniqueWork("currency_sync")
        if (hasWidgets(context, healthProviders)) wm.enqueueUniquePeriodicWork("health_sync", policy, healthReq)
        else wm.cancelUniqueWork("health_sync")
    }

    fun enqueueOneTimeWeatherSync(context: Context) {
        val req = OneTimeWorkRequestBuilder<WeatherSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("weather_sync_once", ExistingWorkPolicy.KEEP, req)
    }

    fun enqueueOneTimeCurrencySync(context: Context) {
        val req = OneTimeWorkRequestBuilder<CurrencySyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("currency_sync_once", ExistingWorkPolicy.KEEP, req)
    }

    fun schedulePomodoroCompletion(context: Context, appWidgetId: Int, delayMs: Long) {
        val safeDelay = delayMs.coerceAtLeast(1_000L)
        val req = OneTimeWorkRequestBuilder<PomodoroFinishWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("pomo_done_$appWidgetId", ExistingWorkPolicy.REPLACE, req)
    }

    fun cancelPomodoroCompletion(context: Context, appWidgetId: Int) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork("pomo_done_$appWidgetId")
    }

    fun refreshSingleWidget(context: Context, appWidgetId: Int, providerClass: Class<*>) {
        if (!WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, providerClass)) return
        val intent = Intent(context, providerClass).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
        }
        context.sendBroadcast(intent)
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
