package com.liquidglass.widgets

import com.liquidglass.widgets.core.util.SunMoonCalculator
import com.liquidglass.widgets.core.util.UnitConversionMode
import com.liquidglass.widgets.core.util.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class UnitConverterAndSunMoonTest {

    @Test
    fun convertsTemperatureDistanceAndBytes() {
        assertEquals(77.0, UnitConverter.convertValue(UnitConversionMode.TEMP, 25.0), 0.01)
        assertEquals(6.21, UnitConverter.convertValue(UnitConversionMode.DISTANCE, 10.0), 0.02)
        assertEquals("2h 5m", UnitConverter.formatDurationMinutes(125))
        assertEquals("1.5 GB", UnitConverter.formatCompactBytes((1.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("25°", UnitConverter.formatTemp(25.2, useFahrenheit = false))
    }

    @Test
    fun computesSolarArcAndMoonPhase() {
        val sr = "2026-12-23T06:00"
        val ss = "2026-12-23T18:00"
        val noonMs = LocalDateTime.parse("2026-12-23T12:00").toInstant(ZoneOffset.UTC).toEpochMilli()
        val (progress, isDay) = SunMoonCalculator.solarProgress(sr, ss, nowMillis = noonMs, zoneId = ZoneOffset.UTC)
        assertTrue(isDay)
        assertEquals(0.5f, progress, 0.01f)

        val moon = SunMoonCalculator.moonPhase(1766448000L)
        assertTrue(moon.phaseFraction in 0f..1f)
        assertTrue(moon.illuminationPct in 0..100)
    }
}
