package com.liquidglass.widgets.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.PomodoroState
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.data.WidgetOwnershipValidator
import com.liquidglass.widgets.widgets.health.BreathingWidget
import com.liquidglass.widgets.widgets.health.DailyQuotesWidget
import com.liquidglass.widgets.widgets.health.PhotoFrameWidget
import com.liquidglass.widgets.widgets.health.StepCounterWidget
import com.liquidglass.widgets.widgets.health.WaterHabitWidget
import com.liquidglass.widgets.widgets.media.MediaPlayerWidget
import com.liquidglass.widgets.widgets.productivity.ExpenseRingWidget
import com.liquidglass.widgets.widgets.productivity.NotesWidget
import com.liquidglass.widgets.widgets.productivity.PomodoroWidget
import com.liquidglass.widgets.widgets.productivity.TasksWidget
import com.liquidglass.widgets.widgets.smart.SmartStackWidget
import com.liquidglass.widgets.widgets.system.BatteryRingsWidget
import com.liquidglass.widgets.widgets.system.NetworkSpeedWidget
import com.liquidglass.widgets.widgets.system.QuickTogglesWidget
import com.liquidglass.widgets.widgets.system.RamMonitorWidget
import com.liquidglass.widgets.widgets.utility.CalculatorWidget
import com.liquidglass.widgets.widgets.utility.CurrencyUnitWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles all instant on-widget interactive button taps using goAsync().
 * Strictly validates appWidgetId ownership and NEVER performs network I/O directly
 * in the broadcast path (weather/currency refreshes delegate to WorkManager).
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
        const val ACTION_STACK_NEXT = "com.liquidglass.widgets.ACTION_STACK_NEXT"
        const val ACTION_TASK_TOGGLE = "com.liquidglass.widgets.ACTION_TASK_TOGGLE"
        const val ACTION_NOTE_NEXT = "com.liquidglass.widgets.ACTION_NOTE_NEXT"
        const val ACTION_POMO_TOGGLE = "com.liquidglass.widgets.ACTION_POMO_TOGGLE"
        const val ACTION_POMO_RESET = "com.liquidglass.widgets.ACTION_POMO_RESET"
        const val ACTION_POMO_MODE = "com.liquidglass.widgets.ACTION_POMO_MODE"
        const val ACTION_MEDIA_PREV = "com.liquidglass.widgets.ACTION_MEDIA_PREV"
        const val ACTION_MEDIA_PLAY_PAUSE = "com.liquidglass.widgets.ACTION_MEDIA_PLAY_PAUSE"
        const val ACTION_MEDIA_NEXT = "com.liquidglass.widgets.ACTION_MEDIA_NEXT"
        const val ACTION_EXPENSE_ADD = "com.liquidglass.widgets.ACTION_EXPENSE_ADD"
        const val ACTION_EXPENSE_RESET = "com.liquidglass.widgets.ACTION_EXPENSE_RESET"
        const val ACTION_REFRESH_NETWORK = "com.liquidglass.widgets.ACTION_REFRESH_NETWORK"
        const val ACTION_BREATH_NEXT = "com.liquidglass.widgets.ACTION_BREATH_NEXT"
        const val ACTION_REFRESH_CUSTOM_BUILDER = "com.liquidglass.widgets.ACTION_REFRESH_CUSTOM_BUILDER"
        const val EXTRA_CALC_KEY = "extra_calc_key"
        const val EXTRA_ITEM_INDEX = "extra_item_index"
        private const val WEATHER_REFRESH_DEBOUNCE_MS = 15_000L
        @Volatile private var lastManualWeatherRefreshMs: Long = 0L
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Reject explicit invalid/foreign appWidgetIds
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
                    !WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId)
                ) {
                    return@launch
                }

                val prefs = GlassPreferencesRepository(context)
                val sys = SystemStatsProvider(context, prefs)
                when (intent.action) {
                    ACTION_WATER_ADD -> {
                        prefs.updateHydrationState { it.copy(consumedMl = (it.consumedMl + 250).coerceAtMost(8000)) }
                        SyncWorkers.refreshProviders(context, listOf(WaterHabitWidget::class.java))
                    }
                    ACTION_WATER_SUB -> {
                        prefs.updateHydrationState { it.copy(consumedMl = (it.consumedMl - 250).coerceAtLeast(0)) }
                        SyncWorkers.refreshProviders(context, listOf(WaterHabitWidget::class.java))
                    }
                    ACTION_HABIT_TOGGLE -> {
                        prefs.updateHydrationState { it.copy(habitDoneToday = !it.habitDoneToday) }
                        SyncWorkers.refreshProviders(context, listOf(WaterHabitWidget::class.java))
                    }
                    ACTION_QUOTE_SHUFFLE -> {
                        prefs.shuffleQuote()
                        SyncWorkers.refreshProviders(context, listOf(DailyQuotesWidget::class.java))
                    }
                    ACTION_PHOTO_NEXT -> {
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, PhotoFrameWidget::class.java)) {
                            val ov = prefs.getWidgetOverride(appWidgetId)
                            val count = ov.photoUris.size.coerceAtLeast(1)
                            prefs.saveWidgetOverride(appWidgetId, ov.copy(activePhotoIndex = (ov.activePhotoIndex + 1) % count))
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, PhotoFrameWidget::class.java)
                        }
                    }
                    ACTION_CALC_KEY -> {
                        val key = intent.getStringExtra(EXTRA_CALC_KEY) ?: return@launch
                        prefs.updateCalculatorState { com.liquidglass.widgets.core.util.CalculatorEngine.press(it, key) }
                        SyncWorkers.refreshProviders(context, listOf(CalculatorWidget::class.java))
                    }
                    ACTION_CURRENCY_SWAP -> {
                        val units = prefs.getUnitsConfig()
                        val swapped = units.copy(baseCurrency = units.targetCurrency, targetCurrency = units.baseCurrency)
                        prefs.saveUnitsConfig(swapped)
                        SyncWorkers.enqueueOneTimeCurrencySync(context)
                        SyncWorkers.refreshProviders(context, listOf(CurrencyUnitWidget::class.java))
                    }
                    ACTION_CONVERTER_MODE -> {
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, CurrencyUnitWidget::class.java)) {
                            val ov = prefs.getWidgetOverride(appWidgetId)
                            prefs.saveWidgetOverride(appWidgetId, ov.copy(converterMode = ov.converterMode.next()))
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, CurrencyUnitWidget::class.java)
                        }
                    }
                    ACTION_REFRESH_WEATHER -> {
                        val now = System.currentTimeMillis()
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            prefs.recordRefreshRequested(appWidgetId, now)
                        }
                        if ((now - lastManualWeatherRefreshMs) >= WEATHER_REFRESH_DEBOUNCE_MS) {
                            lastManualWeatherRefreshMs = now
                            SyncWorkers.enqueueOneTimeWeatherSync(context)
                        }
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
                    ACTION_STACK_NEXT -> {
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, SmartStackWidget::class.java)) {
                            prefs.cycleSmartStackNext(appWidgetId)
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, SmartStackWidget::class.java)
                        }
                    }
                    ACTION_TASK_TOGGLE -> {
                        val idx = intent.getStringExtra(EXTRA_ITEM_INDEX)?.toIntOrNull() ?: return@launch
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, TasksWidget::class.java)) {
                            val tasks = prefs.getTasksForWidget(appWidgetId).toMutableList()
                            if (idx in tasks.indices) {
                                tasks[idx] = tasks[idx].copy(done = !tasks[idx].done)
                                prefs.saveTasksForWidget(appWidgetId, tasks)
                            }
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, TasksWidget::class.java)
                        }
                    }
                    ACTION_NOTE_NEXT -> {
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, NotesWidget::class.java)) {
                            prefs.cycleNoteNext(appWidgetId)
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, NotesWidget::class.java)
                        }
                    }
                    ACTION_POMO_TOGGLE -> {
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, PomodoroWidget::class.java)) {
                            val cur = prefs.getPomodoroState(appWidgetId)
                            val nowEpoch = System.currentTimeMillis()
                            val nowElapsed = SystemClock.elapsedRealtime()
                            val totalMs = if (cur.isBreak) 5 * 60_000L else 25 * 60_000L
                            val next = if (cur.running) {
                                val rem = cur.computeRemainingMs(nowEpoch, nowElapsed, android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1))
                                SyncWorkers.cancelPomodoroCompletion(context, appWidgetId)
                                cur.copy(running = false, remainingMs = rem, endEpochMs = 0L, endElapsedMs = 0L)
                            } else {
                                val rem = if (cur.remainingMs <= 0L) totalMs else cur.remainingMs
                                SyncWorkers.schedulePomodoroCompletion(context, appWidgetId, rem)
                                cur.copy(running = true, remainingMs = rem, endEpochMs = nowEpoch + rem, endElapsedMs = nowElapsed + rem, bootCount = android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1))
                            }
                            prefs.savePomodoroState(appWidgetId, next)
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, PomodoroWidget::class.java)
                        }
                    }
                    ACTION_POMO_RESET -> {
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, PomodoroWidget::class.java)) {
                            val cur = prefs.getPomodoroState(appWidgetId)
                            val totalMs = if (cur.isBreak) 5 * 60_000L else 25 * 60_000L
                            SyncWorkers.cancelPomodoroCompletion(context, appWidgetId)
                            prefs.savePomodoroState(appWidgetId, PomodoroState(running = false, isBreak = cur.isBreak, remainingMs = totalMs))
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, PomodoroWidget::class.java)
                        }
                    }
                    ACTION_POMO_MODE -> {
                        if (WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, PomodoroWidget::class.java)) {
                            val nextBreak = !prefs.getPomodoroState(appWidgetId).isBreak
                            val totalMs = if (nextBreak) 5 * 60_000L else 25 * 60_000L
                            SyncWorkers.cancelPomodoroCompletion(context, appWidgetId)
                            prefs.savePomodoroState(appWidgetId, PomodoroState(running = false, isBreak = nextBreak, remainingMs = totalMs))
                            SyncWorkers.refreshSingleWidget(context, appWidgetId, PomodoroWidget::class.java)
                        }
                    }
                    ACTION_MEDIA_PREV -> {
                        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                        SyncWorkers.refreshProviders(context, listOf(MediaPlayerWidget::class.java))
                    }
                    ACTION_MEDIA_PLAY_PAUSE -> {
                        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                        SyncWorkers.refreshProviders(context, listOf(MediaPlayerWidget::class.java))
                    }
                    ACTION_MEDIA_NEXT -> {
                        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                        SyncWorkers.refreshProviders(context, listOf(MediaPlayerWidget::class.java))
                    }
                    ACTION_EXPENSE_ADD -> {
                        val code = prefs.getUnitsConfig().baseCurrency
                        val step = intent.getStringExtra(EXTRA_ITEM_INDEX)?.toIntOrNull()
                            ?: com.liquidglass.widgets.core.util.CurrencyFormatter.quickAddStep(code)
                        prefs.updateExpenseState(code) { it.copy(spent = (it.spent.toLong() + step).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()) }
                        SyncWorkers.refreshProviders(context, listOf(ExpenseRingWidget::class.java))
                    }
                    ACTION_EXPENSE_RESET -> {
                        val code = prefs.getUnitsConfig().baseCurrency
                        prefs.updateExpenseState(code) { it.copy(spent = 0) }
                        SyncWorkers.refreshProviders(context, listOf(ExpenseRingWidget::class.java))
                    }
                    ACTION_REFRESH_NETWORK -> {
                        SyncWorkers.refreshProviders(context, listOf(NetworkSpeedWidget::class.java))
                    }
                    ACTION_BREATH_NEXT -> {
                        val cur = prefs.getBreathingState()
                        val nextPhase = (cur.phase + 1) % 3
                        val nextCycles = if (nextPhase == 0) cur.completedCycles + 1 else cur.completedCycles
                        prefs.saveBreathingState(cur.copy(phase = nextPhase, completedCycles = nextCycles))
                        SyncWorkers.refreshProviders(context, listOf(BreathingWidget::class.java))
                    }
                    ACTION_REFRESH_CUSTOM_BUILDER -> {
                        SyncWorkers.enqueueOneTimeWeatherSync(context)
                        SyncWorkers.refreshProviders(
                            context,
                            listOf(com.liquidglass.widgets.widgets.custom.CustomBuilderWidget::class.java)
                        )
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }
}
