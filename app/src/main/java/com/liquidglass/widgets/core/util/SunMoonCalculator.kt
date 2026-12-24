package com.liquidglass.widgets.core.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.floor

/**
 * Computes solar arc progression and astronomical moon phase without external libraries.
 */
object SunMoonCalculator {

    data class MoonInfo(val phaseFraction: Float, val name: String, val illuminationPct: Int)

    private const val SYNODIC_MONTH_DAYS = 29.53058867
    private const val KNOWN_NEW_MOON_EPOCH_SEC = 947182440L // 2000-01-06 18:14 UTC

    fun solarProgress(
        sunriseIso: String?,
        sunsetIso: String?,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Float, Boolean> {
        if (sunriseIso.isNullOrBlank() || sunsetIso.isNullOrBlank()) {
            return 0.52f to true
        }
        return runCatching {
            val sr = LocalDateTime.parse(sunriseIso).atZone(zoneId).toInstant().toEpochMilli()
            val ss = LocalDateTime.parse(sunsetIso).atZone(zoneId).toInstant().toEpochMilli()
            if (ss <= sr) return 0.5f to true
            when {
                nowMillis < sr -> 0.03f to false
                nowMillis > ss -> 0.97f to false
                else -> ((nowMillis - sr).toFloat() / (ss - sr).toFloat()).coerceIn(0f, 1f) to true
            }
        }.getOrDefault(0.52f to true)
    }

    fun formatIsoClock(iso: String?, use24Hour: Boolean): String {
        if (iso.isNullOrBlank()) return "--:--"
        return runCatching {
            val dt = LocalDateTime.parse(iso)
            val pattern = if (use24Hour) "HH:mm" else "h:mm a"
            dt.format(DateTimeFormatter.ofPattern(pattern))
        }.getOrDefault("--:--")
    }

    fun moonPhase(epochSeconds: Long = Instant.now().epochSecond): MoonInfo {
        val daysSince = (epochSeconds - KNOWN_NEW_MOON_EPOCH_SEC) / 86400.0
        val cycles = daysSince / SYNODIC_MONTH_DAYS
        val phase = (cycles - floor(cycles)).toFloat().coerceIn(0f, 1f)
        val illum = ((1.0 - kotlin.math.cos(phase * 2.0 * Math.PI)) / 2.0 * 100.0).toInt().coerceIn(0, 100)
        val name = when {
            phase < 0.06f || phase >= 0.94f -> "New Moon"
            phase < 0.22f -> "Waxing Crescent"
            phase < 0.28f -> "First Quarter"
            phase < 0.46f -> "Waxing Gibbous"
            phase < 0.54f -> "Full Moon"
            phase < 0.72f -> "Waning Gibbous"
            phase < 0.78f -> "Last Quarter"
            else -> "Waning Crescent"
        }
        return MoonInfo(phaseFraction = phase, name = name, illuminationPct = illum)
    }
}
