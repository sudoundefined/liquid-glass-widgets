package com.liquidglass.widgets

import com.liquidglass.widgets.core.data.CurrencyRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class WeatherAndCurrencyParserTest {

    @Test
    fun parsesOpenMeteoForecastAndAqi() {
        val forecast = """
            {
              "current": {
                "temperature_2m": 28.4,
                "apparent_temperature": 30.1,
                "relative_humidity_2m": 62,
                "wind_speed_10m": 14.5,
                "weather_code": 2,
                "is_day": 1
              },
              "hourly": {
                "time": ["2026-12-23T08:00", "2026-12-23T09:00"],
                "temperature_2m": [24.0, 26.5],
                "weather_code": [1, 2],
                "precipitation_probability": [10, 25],
                "is_day": [1, 1]
              },
              "daily": {
                "time": ["2026-12-23"],
                "temperature_2m_min": [18.5],
                "temperature_2m_max": [29.8],
                "weather_code": [2],
                "uv_index_max": [6.4],
                "sunrise": ["2026-12-23T06:38"],
                "sunset": ["2026-12-23T17:58"]
              }
            }
        """.trimIndent()
        val aqi = """{"current": {"us_aqi": 54}}"""

        val snap = WeatherRepository.parseForecastAndAqi("Bengaluru", forecast, aqi, updatedAtMs = 1000L)
        assertEquals("Bengaluru", snap.cityName)
        assertEquals(28.4, snap.currentTempC, 0.01)
        assertEquals(54, snap.usAqi)
        assertTrue(snap.hasData)
        assertEquals(2, snap.hourly.size)
        assertEquals(1, snap.daily.size)
        assertEquals(6.4, snap.uvIndex!!, 0.01)

        val snapNoAqi = WeatherRepository.parseForecastAndAqi("Bengaluru", forecast, null, updatedAtMs = 1000L)
        assertEquals(null, snapNoAqi.usAqi)
        assertFalse(com.liquidglass.widgets.core.data.WeatherSnapshot().hasData)
    }

    @Test
    fun parsesGeocodingAndCurrencyResponses() {
        val geoJson = """
            {"results": [{"name": "Mumbai", "admin1": "Maharashtra", "country": "India", "latitude": 19.076, "longitude": 72.877}]}
        """.trimIndent()
        val cities = WeatherRepository.parseGeocoding(geoJson)
        assertEquals(1, cities.size)
        assertEquals("Mumbai, Maharashtra, India", cities[0].displayLabel)

        val frank = """{"amount":1.0,"base":"INR","rates":{"USD":0.0119}}"""
        val er = """{"result":"success","rates":{"USD":0.0121}}"""
        assertEquals(0.0119, CurrencyRepository.parseFrankfurter("INR", "USD", frank)!!, 0.0001)
        assertEquals(0.0121, CurrencyRepository.parseOpenErApi("USD", er)!!, 0.0001)
        assertNotNull(CurrencyRepository.parseOpenErApi("USD", er))
    }

    @Test
    fun checksCacheFreshnessWindows() {
        val now = 100_000_000L
        assertTrue(WeatherRepository.isCacheFresh(now - 10 * 60_000L, now))
        assertFalse(WeatherRepository.isCacheFresh(now - 35 * 60_000L, now))
        assertTrue(CurrencyRepository.isCacheFresh(now - 2 * 3_600_000L, now))
        assertFalse(CurrencyRepository.isCacheFresh(now - 7 * 3_600_000L, now))
    }
}
