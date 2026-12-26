package com.liquidglass.widgets.core.util

import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
enum class UnitConversionMode(val label: String, val fromUnit: String, val toUnit: String) {
    CURRENCY("Currency", "INR", "USD"),
    TEMP("Temperature", "°C", "°F"),
    DISTANCE("Distance", "km", "mi"),
    WEIGHT("Weight", "kg", "lb"),
    VOLUME("Volume", "L", "gal"),
    SPEED("Speed", "km/h", "mph");

    fun next(): UnitConversionMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

object UnitConverter {
    fun celsiusToFahrenheit(c: Double): Double = c * 9.0 / 5.0 + 32.0
    fun kmhToMph(kmh: Double): Double = kmh * 0.621371
    fun kmToMiles(km: Double): Double = km * 0.621371
    fun kgToLbs(kg: Double): Double = kg * 2.20462
    fun litersToGallons(l: Double): Double = l * 0.264172

    fun convertValue(mode: UnitConversionMode, value: Double): Double = when (mode) {
        UnitConversionMode.CURRENCY -> value
        UnitConversionMode.TEMP -> celsiusToFahrenheit(value)
        UnitConversionMode.DISTANCE -> kmToMiles(value)
        UnitConversionMode.WEIGHT -> kgToLbs(value)
        UnitConversionMode.VOLUME -> litersToGallons(value)
        UnitConversionMode.SPEED -> kmhToMph(value)
    }

    fun formatTemp(celsius: Double?, useFahrenheit: Boolean): String {
        if (celsius == null || !celsius.isFinite()) return "—"
        val v = if (useFahrenheit) celsiusToFahrenheit(celsius) else celsius
        return "${v.roundToInt()}°"
    }

    fun formatWind(kmh: Double?, useMph: Boolean): String {
        if (kmh == null || !kmh.isFinite()) return "—"
        val v = if (useMph) kmhToMph(kmh) else kmh
        return "${v.roundToInt()} ${if (useMph) "mph" else "km/h"}"
    }

    fun formatCompactBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.0f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.1f GB", gb)
    }

    fun formatDurationMinutes(minutes: Long): String {
        val h = minutes / 60L
        val m = minutes % 60L
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}
