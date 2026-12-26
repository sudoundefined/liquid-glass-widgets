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
         * Pure delta helper handling day rollover and post-reboot counter resets.
         */
        fun computeDailySteps(
            storedDate: String,
            storedBaseline: Long,
            storedToday: Long,
            todayDate: String,
            rawCounterValue: Long
        ): Triple<String, Long, Long> {
            // New calendar day -> reset baseline and count to 0
            if (storedDate != todayDate) {
                return Triple(todayDate, rawCounterValue, 0L)
            }
            // Post-reboot reset on the same day -> preserve pre-reboot steps without double-counting
            if (storedBaseline < 0L) {
                return Triple(todayDate, rawCounterValue, storedToday.coerceAtLeast(0L))
            }
            // Reboot occurred -> hardware counter reset below previous baseline
            return if (rawCounterValue < storedBaseline) {
                val updated = (storedToday + rawCounterValue).coerceAtLeast(0L)
                Triple(todayDate, rawCounterValue, updated)
            } else {
                val delta = (rawCounterValue - storedBaseline).coerceAtLeast(storedToday)
                Triple(todayDate, storedBaseline, delta)
            }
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
        val (sDate, sBase, sToday) = prefs.getStepSensorState()
        val raw = readSingleHardwareStepCounter()
        if (raw == null) {
            val shown = if (sDate == todayKey) sToday else 0L
            return@withContext StepSummary(steps = shown, goal = goal, sourceLabel = "Sensor")
        }

        val (newDate, newBase, newToday) = computeDailySteps(sDate, sBase, sToday, todayKey, raw)
        prefs.saveStepSensorState(newDate, newBase, newToday)
        StepSummary(steps = newToday, goal = goal, sourceLabel = "Sensor")
    }

    suspend fun resetBaselineAfterBoot() {
        val todayKey = LocalDate.now().toString()
        val (storedDate, _, sToday) = prefs.getStepSensorState()
        val keepToday = if (storedDate == todayKey) sToday else 0L
        prefs.saveStepSensorState(todayKey, -1L, keepToday)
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
