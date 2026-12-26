package com.liquidglass.widgets.core.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.coroutines.resume

data class StepSummary(
    val steps: Long,
    val goal: Long = 10_000L,
    val sourceLabel: String = "Sensor",
    val hasPermission: Boolean = true
) {
    val distanceKm: Double get() = steps * 0.00076
    val caloriesKcal: Int get() = (steps * 0.04).toInt()
    val progress: Float get() = if (goal > 0L) (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f) else 0f
}

data class StepCounterState(
    val dateKey: String,
    val baseline: Long,
    val todaySteps: Long,
    val carryOverSteps: Long = 0L
)

/**
 * Reads today's step count exclusively from the on-device hardware Sensor.TYPE_STEP_COUNTER
 * (Health Connect deferred beyond v1.0 pending Play Health apps eligibility).
 */
class StepRepository(
    private val context: Context,
    private val prefs: GlassPreferencesRepository
) {
    companion object {
        /**
         * Pure delta helper preserving pre-reboot same-day steps AND incrementing accurately
         * on subsequent post-reboot sensor readings via [StepCounterState.carryOverSteps].
         */
        fun computeDailyState(
            state: StepCounterState,
            todayDate: String,
            rawCounterValue: Long
        ): StepCounterState {
            val safeRaw = rawCounterValue.coerceAtLeast(0L)
            // New calendar day -> reset baseline, carry-over, and count to 0
            if (state.dateKey != todayDate) {
                return StepCounterState(todayDate, safeRaw, 0L, 0L)
            }
            // First reading after same-day BOOT_COMPLETED -> anchor baseline at safeRaw and keep carry-over
            if (state.baseline < 0L) {
                val carry = maxOf(state.carryOverSteps, state.todaySteps).coerceAtLeast(0L)
                return StepCounterState(todayDate, safeRaw, carry, carry)
            }
            // Hardware counter dropped unexpectedly below baseline (reboot without BOOT_COMPLETED)
            return if (safeRaw < state.baseline) {
                val carry = state.todaySteps.coerceAtLeast(state.carryOverSteps).coerceAtLeast(0L)
                val updated = (carry + safeRaw).coerceAtLeast(0L)
                StepCounterState(todayDate, safeRaw, updated, updated)
            } else {
                val delta = (safeRaw - state.baseline).coerceAtLeast(0L)
                val total = (state.carryOverSteps.coerceAtLeast(0L) + delta).coerceAtLeast(state.todaySteps)
                StepCounterState(todayDate, state.baseline, total, state.carryOverSteps.coerceAtLeast(0L))
            }
        }

        /**
         * Backward-compatible 3-tuple wrapper kept for existing callers/tests.
         */
        fun computeDailySteps(
            storedDate: String,
            storedBaseline: Long,
            storedToday: Long,
            todayDate: String,
            rawCounterValue: Long
        ): Triple<String, Long, Long> {
            val next = computeDailyState(
                StepCounterState(storedDate, storedBaseline, storedToday, carryOverSteps = 0L),
                todayDate,
                rawCounterValue
            )
            return Triple(next.dateKey, next.baseline, next.todaySteps)
        }
    }

    suspend fun getTodaySteps(goal: Long = 10_000L): StepSummary = withContext(Dispatchers.IO) {
        val hasActPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasActPerm) {
            return@withContext StepSummary(steps = 0L, goal = goal, sourceLabel = "Tap to Allow", hasPermission = false)
        }

        val todayKey = LocalDate.now().toString()
        val current = prefs.getStepCounterState()
        val raw = readSingleHardwareStepCounter()
        if (raw == null) {
            val shown = if (current.dateKey == todayKey) current.todaySteps else 0L
            return@withContext StepSummary(steps = shown, goal = goal, sourceLabel = "Sensor")
        }

        val next = computeDailyState(current, todayKey, raw)
        prefs.saveStepCounterState(next)
        StepSummary(steps = next.todaySteps, goal = goal, sourceLabel = "Sensor")
    }

    suspend fun resetBaselineAfterBoot() {
        val todayKey = LocalDate.now().toString()
        val current = prefs.getStepCounterState()
        val keepToday = if (current.dateKey == todayKey) current.todaySteps.coerceAtLeast(0L) else 0L
        prefs.saveStepCounterState(
            StepCounterState(
                dateKey = todayKey,
                baseline = -1L,
                todaySteps = keepToday,
                carryOverSteps = keepToday
            )
        )
    }

    fun hasStepSensor(): Boolean {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        return sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    private suspend fun readSingleHardwareStepCounter(): Long? = withTimeoutOrNull(1800L) {
        suspendCancellableCoroutine { cont ->
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            if (sensor == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    sm.unregisterListener(this)
                    val valLong = event?.values?.firstOrNull()?.toLong()
                    if (cont.isActive) cont.resume(valLong)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            cont.invokeOnCancellation { sm.unregisterListener(listener) }
        }
    }
}
