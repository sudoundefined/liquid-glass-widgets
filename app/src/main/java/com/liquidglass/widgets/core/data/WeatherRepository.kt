package com.liquidglass.widgets.core.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

/**
 * Fetches zero-API-key forecast, air quality, and geocoding data from Open-Meteo.
 * Uses Play Services FusedLocationProviderClient with LocationManager fallback.
 */
class WeatherRepository(
    private val context: Context,
    private val prefs: GlassPreferencesRepository
) {
    companion object {
        const val CACHE_TTL_MS = 30L * 60L * 1000L

        fun parseForecastAndAqi(
            cityName: String,
            forecastJson: String,
            aqiJson: String?,
            updatedAtMs: Long = System.currentTimeMillis()
        ): WeatherSnapshot {
            val root = JSONObject(forecastJson)
            val current = root.getJSONObject("current")
            val currentTemp = current.optDouble("temperature_2m", 24.0)
            val feelsLike = current.optDouble("apparent_temperature", currentTemp)
            val humidity = current.optInt("relative_humidity_2m", 55)
            val wind = current.optDouble("wind_speed_10m", 10.0)
            val wmo = current.optInt("weather_code", 2)
            val isDay = current.optInt("is_day", 1) == 1

            val hourlyObj = root.optJSONObject("hourly")
            val hourly = mutableListOf<HourlyPoint>()
            if (hourlyObj != null) {
                val times = hourlyObj.optJSONArray("time")
                val temps = hourlyObj.optJSONArray("temperature_2m")
                val codes = hourlyObj.optJSONArray("weather_code")
                val precip = hourlyObj.optJSONArray("precipitation_probability")
                val days = hourlyObj.optJSONArray("is_day")
                val count = minOf(12, times?.length() ?: 0)
                for (i in 0 until count) {
                    hourly.add(
                        HourlyPoint(
                            timeIso = times?.optString(i).orEmpty(),
                            tempC = temps?.optDouble(i, currentTemp) ?: currentTemp,
                            weatherCode = codes?.optInt(i, wmo) ?: wmo,
                            precipPct = precip?.optInt(i, 0) ?: 0,
                            isDay = (days?.optInt(i, 1) ?: 1) == 1
                        )
                    )
                }
            }

            val dailyObj = root.optJSONObject("daily")
            val daily = mutableListOf<DailyPoint>()
            var uvMaxToday = 0.0
            if (dailyObj != null) {
                val dates = dailyObj.optJSONArray("time")
                val mins = dailyObj.optJSONArray("temperature_2m_min")
                val maxs = dailyObj.optJSONArray("temperature_2m_max")
                val codes = dailyObj.optJSONArray("weather_code")
                val uvs = dailyObj.optJSONArray("uv_index_max")
                val sunrises = dailyObj.optJSONArray("sunrise")
                val sunsets = dailyObj.optJSONArray("sunset")
                val count = minOf(5, dates?.length() ?: 0)
                for (i in 0 until count) {
                    val uv = uvs?.optDouble(i, 0.0) ?: 0.0
                    if (i == 0) uvMaxToday = uv
                    daily.add(
                        DailyPoint(
                            dateIso = dates?.optString(i).orEmpty(),
                            minC = mins?.optDouble(i, currentTemp - 4) ?: (currentTemp - 4),
                            maxC = maxs?.optDouble(i, currentTemp + 4) ?: (currentTemp + 4),
                            weatherCode = codes?.optInt(i, wmo) ?: wmo,
                            uvMax = uv,
                            sunriseIso = sunrises?.optString(i).orEmpty(),
                            sunsetIso = sunsets?.optString(i).orEmpty()
                        )
                    )
                }
            }

            val usAqi: Int? = runCatching {
                if (aqiJson.isNullOrBlank()) null
                else {
                    val cur = JSONObject(aqiJson).optJSONObject("current")
                    if (cur != null && cur.has("us_aqi") && !cur.isNull("us_aqi")) {
                        cur.optInt("us_aqi")
                    } else null
                }
            }.getOrNull()

            return WeatherSnapshot(
                cityName = cityName,
                currentTempC = currentTemp,
                feelsLikeC = feelsLike,
                humidityPct = humidity,
                windKmh = wind,
                weatherCode = wmo,
                isDay = isDay,
                uvIndex = uvMaxToday,
                usAqi = usAqi,
                hourly = hourly,
                daily = daily,
                updatedAtMs = updatedAtMs,
                lastError = null
            )
        }

        fun parseGeocoding(json: String): List<GeoCity> {
            val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
            return buildList {
                for (i in 0 until results.length()) {
                    val o = results.optJSONObject(i) ?: continue
                    add(
                        GeoCity(
                            name = o.optString("name"),
                            admin1 = o.optString("admin1"),
                            country = o.optString("country"),
                            latitude = o.optDouble("latitude"),
                            longitude = o.optDouble("longitude")
                        )
                    )
                }
            }
        }

        fun isCacheFresh(updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
            updatedAtMs > 0L && (nowMs - updatedAtMs) < CACHE_TTL_MS
    }

    suspend fun getWeather(forceRefresh: Boolean = false): WeatherSnapshot = withContext(Dispatchers.IO) {
        val cached = prefs.getWeatherCache()
        if (!forceRefresh && isCacheFresh(cached.updatedAtMs)) return@withContext cached

        val units = prefs.getUnitsConfig()
        val coords = if (units.useGpsLocation) {
            resolveBestLocation()?.let { it.latitude to it.longitude } ?: (units.latitude to units.longitude)
        } else {
            units.latitude to units.longitude
        }

        return@withContext runCatching {
            val lat = coords.first
            val lon = coords.second
            val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                "&hourly=temperature_2m,precipitation_probability,weather_code,is_day" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max" +
                "&forecast_days=5&forecast_hours=12&timezone=auto"
            val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality" +
                "?latitude=$lat&longitude=$lon&current=us_aqi&timezone=auto"

            val forecastJson = httpGet(forecastUrl)
            val aqiJson = runCatching { httpGet(aqiUrl) }.getOrNull()
            val snapshot = parseForecastAndAqi(units.cityName, forecastJson, aqiJson)
            prefs.saveWeatherCache(snapshot)
            snapshot
        }.getOrElse { err ->
            val failed = cached.copy(
                cityName = if (cached.hasData) cached.cityName else units.cityName,
                lastError = err.message ?: "Offline"
            )
            if (cached.hasData) {
                prefs.saveWeatherCache(failed)
            }
            failed
        }
    }

    suspend fun getSecondaryWeather(forceRefresh: Boolean = false): WeatherSnapshot = withContext(Dispatchers.IO) {
        val units = prefs.getUnitsConfig()
        val city = units.secondaryCityName.trim()
        if (city.isEmpty()) return@withContext WeatherSnapshot()
        val cached = prefs.getSecondaryWeatherCache()
        if (!forceRefresh && cached.cityName.equals(city, ignoreCase = true) && isCacheFresh(cached.updatedAtMs)) {
            return@withContext cached
        }
        return@withContext runCatching {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${units.secondaryLat}&longitude=${units.secondaryLon}" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                "&timezone=auto"
            val forecastJson = httpGet(url)
            val snap = parseForecastAndAqi(city, forecastJson, null)
            prefs.saveSecondaryWeatherCache(snap)
            snap
        }.getOrElse { err ->
            val failed = if (cached.cityName.equals(city, ignoreCase = true) && cached.hasData) {
                cached.copy(lastError = err.message ?: "Offline")
            } else {
                WeatherSnapshot(cityName = city, lastError = err.message ?: "Offline")
            }
            if (failed.hasData) prefs.saveSecondaryWeatherCache(failed)
            failed
        }
    }

    suspend fun searchCities(query: String): List<GeoCity> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val json = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json")
            parseGeocoding(json)
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveBestLocation(): Location? {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return null

        val fused = runCatching {
            suspendCancellableCoroutine<Location?> { cont ->
                val client = LocationServices.getFusedLocationProviderClient(context)
                client.lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }.getOrNull()
        if (fused != null) return fused

        // Fallback to standard LocationManager
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        }.getOrNull()
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "LiquidGlassWidgets/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
