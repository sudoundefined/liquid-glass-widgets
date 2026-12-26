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
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Fetches zero-API-key forecast, air quality, and geocoding data from Open-Meteo.
 * Uses coarse location only (privacy-first) with strict cache identity and zero fabricated defaults.
 */
class WeatherRepository(
    private val context: Context,
    private val prefs: GlassPreferencesRepository
) {
    companion object {
        const val CACHE_TTL_MS = 30L * 60L * 1000L

        fun cityLocationKey(cityName: String, lat: Double, lon: Double): String =
            String.format(Locale.US, "city:%s:%.2f,%.2f", cityName.trim().lowercase(Locale.US), lat, lon)

        fun gpsLocationKey(lat: Double, lon: Double): String =
            String.format(Locale.US, "gps:%.2f,%.2f", lat, lon)

        fun parseForecastAndAqi(
            cityName: String,
            forecastJson: String,
            aqiJson: String?,
            updatedAtMs: Long = System.currentTimeMillis(),
            locationKey: String = "",
            resolvedLat: Double? = null,
            resolvedLon: Double? = null,
            isGpsResolved: Boolean = false
        ): WeatherSnapshot {
            val root = JSONObject(forecastJson)
            val current = root.optJSONObject("current")
                ?: throw IllegalArgumentException("Missing 'current' weather object")
            if (!current.has("temperature_2m") || current.isNull("temperature_2m")) {
                throw IllegalArgumentException("Missing 'temperature_2m' in weather payload")
            }
            val currentTemp = current.getDouble("temperature_2m")
            if (currentTemp.isNaN() || currentTemp.isInfinite()) {
                throw IllegalArgumentException("Invalid temperature value")
            }
            val feelsLike = current.optDouble("apparent_temperature", Double.NaN)
                .takeIf { !it.isNaN() && !it.isInfinite() } ?: currentTemp
            val humidity = if (current.has("relative_humidity_2m") && !current.isNull("relative_humidity_2m")) {
                current.optInt("relative_humidity_2m", 0).coerceIn(0, 100)
            } else 0
            val wind = current.optDouble("wind_speed_10m", Double.NaN)
                .takeIf { !it.isNaN() && !it.isInfinite() && it >= 0.0 } ?: 0.0
            val wmo = if (current.has("weather_code") && !current.isNull("weather_code")) {
                current.optInt("weather_code", 0)
            } else 0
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
                    val hTemp = temps?.optDouble(i, Double.NaN) ?: Double.NaN
                    if (hTemp.isNaN() || hTemp.isInfinite()) continue
                    hourly.add(
                        HourlyPoint(
                            timeIso = times?.optString(i).orEmpty(),
                            tempC = hTemp,
                            weatherCode = codes?.optInt(i, wmo) ?: wmo,
                            precipPct = precip?.optInt(i, 0)?.coerceIn(0, 100) ?: 0,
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
                    val minC = mins?.optDouble(i, Double.NaN) ?: Double.NaN
                    val maxC = maxs?.optDouble(i, Double.NaN) ?: Double.NaN
                    if (minC.isNaN() || maxC.isNaN() || minC.isInfinite() || maxC.isInfinite()) continue
                    val uv = uvs?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() && !it.isInfinite() && it >= 0.0 } ?: 0.0
                    if (i == 0) uvMaxToday = uv
                    daily.add(
                        DailyPoint(
                            dateIso = dates?.optString(i).orEmpty(),
                            minC = minC,
                            maxC = maxC,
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
                lastError = null,
                locationKey = locationKey,
                resolvedLat = resolvedLat,
                resolvedLon = resolvedLon,
                isGpsResolved = isGpsResolved,
                permissionMissing = false
            )
        }

        fun parseGeocoding(json: String): List<GeoCity> {
            val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
            return buildList {
                for (i in 0 until results.length()) {
                    val o = results.optJSONObject(i) ?: continue
                    val lat = o.optDouble("latitude", Double.NaN)
                    val lon = o.optDouble("longitude", Double.NaN)
                    val name = o.optString("name").trim()
                    if (name.isEmpty() || lat.isNaN() || lon.isNaN()) continue
                    add(
                        GeoCity(
                            name = name,
                            admin1 = o.optString("admin1"),
                            country = o.optString("country"),
                            latitude = lat,
                            longitude = lon
                        )
                    )
                }
            }
        }

        fun isCacheFresh(updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
            updatedAtMs > 0L && (nowMs - updatedAtMs) < CACHE_TTL_MS

        fun isCacheValidForLocation(
            cached: WeatherSnapshot,
            expectedKey: String,
            nowMs: Long = System.currentTimeMillis()
        ): Boolean = cached.hasData &&
            cached.locationKey.isNotBlank() &&
            cached.locationKey == expectedKey &&
            isCacheFresh(cached.updatedAtMs, nowMs)

        /** Pure JVM helper returning validated city cache key only when coords are resolved. */
        fun locationKeyForInstance(override: WidgetConfigOverride): String? {
            val city = override.instanceCityName?.trim().orEmpty()
            val lat = override.instanceLat
            val lon = override.instanceLon
            if (city.isEmpty() || lat == null || lon == null) return null
            if (lat.isNaN() || lon.isNaN() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            return cityLocationKey(city, lat, lon)
        }

        /** Pure JVM helper to deduplicate weather instance requests by resolved locationKey. */
        fun groupInstancesByLocationKey(
            instances: List<Pair<Int, WidgetConfigOverride>>
        ): Map<String, List<Pair<Int, WidgetConfigOverride>>> {
            val grouped = linkedMapOf<String, MutableList<Pair<Int, WidgetConfigOverride>>>()
            instances.forEach { pair ->
                val key = locationKeyForInstance(pair.second) ?: return@forEach
                grouped.getOrPut(key) { mutableListOf() }.add(pair)
            }
            return grouped
        }
    }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /**
     * Reads weather strictly for a specific widget instance.
     * NEVER substitutes global weather under an instance's custom city name.
     */
    suspend fun getWeatherForWidget(
        appWidgetId: Int,
        forceRefresh: Boolean = false
    ): WeatherSnapshot = withContext(Dispatchers.IO) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) {
            return@withContext getWeather(forceRefresh = forceRefresh)
        }
        val ov = prefs.getWidgetOverride(appWidgetId)
        val instCity = ov.instanceCityName?.trim().orEmpty()
        if (instCity.isEmpty()) {
            return@withContext getWeather(forceRefresh = forceRefresh)
        }
        val locKey = locationKeyForInstance(ov)
            ?: return@withContext WeatherSnapshot(
                cityName = instCity,
                updatedAtMs = 0L,
                lastError = "Re-select city in Configure to verify coordinates"
            )
        val cached = prefs.getInstanceWeatherCache(appWidgetId)
        val matchingCache = cached?.takeIf { it.locationKey == locKey }
        if (!forceRefresh) {
            return@withContext matchingCache ?: WeatherSnapshot(
                cityName = instCity,
                updatedAtMs = 0L,
                lastError = "Waiting for sync",
                locationKey = locKey,
                resolvedLat = ov.instanceLat,
                resolvedLon = ov.instanceLon
            )
        }
        val fetched = fetchWeatherForLocation(
            cityName = instCity,
            lat = ov.instanceLat!!,
            lon = ov.instanceLon!!,
            locationKey = locKey,
            existingCache = matchingCache,
            includeForecastAndAqi = true
        )
        prefs.saveInstanceWeatherCache(appWidgetId, fetched)
        if (fetched.hasData && fetched.lastError == null) {
            prefs.recordFetchSuccess(appWidgetId, fetched.updatedAtMs)
        }
        fetched
    }

    suspend fun fetchWeatherForLocation(
        cityName: String,
        lat: Double,
        lon: Double,
        locationKey: String = cityLocationKey(cityName, lat, lon),
        existingCache: WeatherSnapshot? = null,
        includeForecastAndAqi: Boolean = true
    ): WeatherSnapshot = withContext(Dispatchers.IO) {
        runCatching {
            val forecastUrl = if (includeForecastAndAqi) {
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                    "&hourly=temperature_2m,precipitation_probability,weather_code,is_day" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max" +
                    "&forecast_days=5&forecast_hours=12&timezone=auto"
            } else {
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                    "&timezone=auto"
            }
            val forecastJson = httpGet(forecastUrl)
            val aqiJson = if (includeForecastAndAqi) {
                val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality" +
                    "?latitude=$lat&longitude=$lon&current=us_aqi&timezone=auto"
                runCatching { httpGet(aqiUrl) }.getOrNull()
            } else null

            parseForecastAndAqi(
                cityName = cityName,
                forecastJson = forecastJson,
                aqiJson = aqiJson,
                locationKey = locationKey,
                resolvedLat = lat,
                resolvedLon = lon,
                isGpsResolved = false
            )
        }.getOrElse { err ->
            if (existingCache != null && existingCache.hasData && existingCache.locationKey == locationKey) {
                existingCache.copy(lastError = err.message ?: "Offline")
            } else {
                WeatherSnapshot(
                    cityName = cityName,
                    updatedAtMs = 0L,
                    lastError = err.message ?: "Offline",
                    locationKey = locationKey,
                    resolvedLat = lat,
                    resolvedLon = lon
                )
            }
        }
    }

    /**
     * Fetches weather for all placed weather widget instances that specify custom cities,
     * deduplicating HTTP requests when multiple widgets share the same city coordinates.
     */
    suspend fun syncDeduplicatedInstanceCities(
        instances: List<Pair<Int, WidgetConfigOverride>>,
        globalSnapshot: WeatherSnapshot? = null
    ): Int = withContext(Dispatchers.IO) {
        val grouped = groupInstancesByLocationKey(instances)
        var fetchedCount = 0
        grouped.forEach { (locKey, group) ->
            val firstOv = group.first().second
            val city = firstOv.instanceCityName!!.trim()
            val lat = firstOv.instanceLat!!
            val lon = firstOv.instanceLon!!
            val reuseGlobal = globalSnapshot != null &&
                globalSnapshot.hasData &&
                globalSnapshot.lastError == null &&
                globalSnapshot.locationKey == locKey
            val snap = if (reuseGlobal) {
                globalSnapshot!!.copy(cityName = city)
            } else {
                val existing = group.mapNotNull { (id, _) ->
                    prefs.getInstanceWeatherCache(id)?.takeIf { it.locationKey == locKey && it.hasData }
                }.maxByOrNull { it.updatedAtMs }
                fetchedCount++
                fetchWeatherForLocation(
                    cityName = city,
                    lat = lat,
                    lon = lon,
                    locationKey = locKey,
                    existingCache = existing,
                    includeForecastAndAqi = true
                )
            }
            group.forEach { (widgetId, _) ->
                prefs.saveInstanceWeatherCache(widgetId, snap)
                if (snap.hasData && snap.lastError == null) {
                    prefs.recordFetchSuccess(widgetId, snap.updatedAtMs)
                }
            }
        }
        fetchedCount
    }

    suspend fun getWeather(forceRefresh: Boolean = false): WeatherSnapshot = withContext(Dispatchers.IO) {
        val cached = prefs.getWeatherCache()
        val units = prefs.getUnitsConfig()

        val lat: Double
        val lon: Double
        val label: String
        val locKey: String
        val gpsUsed: Boolean

        if (units.useGpsLocation) {
            if (!hasLocationPermission()) {
                val missing = WeatherSnapshot(
                    cityName = "Location required",
                    updatedAtMs = 0L,
                    lastError = "Enable Location permission or pick a city in Settings",
                    permissionMissing = true
                )
                prefs.saveWeatherCache(missing)
                return@withContext missing
            }
            val loc = resolveBestLocation()
            if (loc == null) {
                val unavailable = if (cached.isGpsResolved && cached.hasData) {
                    cached.copy(lastError = "GPS unavailable — showing cached reading")
                } else {
                    WeatherSnapshot(
                        cityName = "Current Location",
                        updatedAtMs = 0L,
                        lastError = "Unable to obtain current location"
                    )
                }
                prefs.saveWeatherCache(unavailable)
                return@withContext unavailable
            }
            lat = loc.latitude
            lon = loc.longitude
            label = "Current Location"
            locKey = gpsLocationKey(lat, lon)
            gpsUsed = true
        } else {
            lat = units.latitude
            lon = units.longitude
            label = units.cityName.ifBlank { "Selected City" }
            locKey = cityLocationKey(label, lat, lon)
            gpsUsed = false
        }

        if (!forceRefresh && isCacheValidForLocation(cached, locKey)) {
            return@withContext cached
        }

        return@withContext runCatching {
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
            val snapshot = parseForecastAndAqi(
                cityName = label,
                forecastJson = forecastJson,
                aqiJson = aqiJson,
                locationKey = locKey,
                resolvedLat = lat,
                resolvedLon = lon,
                isGpsResolved = gpsUsed
            )
            prefs.saveWeatherCache(snapshot)
            snapshot
        }.getOrElse { err ->
            val failed = if (cached.hasData && cached.locationKey == locKey) {
                cached.copy(lastError = err.message ?: "Offline")
            } else {
                WeatherSnapshot(
                    cityName = label,
                    updatedAtMs = 0L,
                    lastError = err.message ?: "Offline",
                    locationKey = locKey
                )
            }
            prefs.saveWeatherCache(failed)
            failed
        }
    }

    suspend fun getSecondaryWeather(forceRefresh: Boolean = false): WeatherSnapshot = withContext(Dispatchers.IO) {
        val units = prefs.getUnitsConfig()
        val city = units.secondaryCityName.trim()
        if (city.isEmpty()) return@withContext WeatherSnapshot()
        val cached = prefs.getSecondaryWeatherCache()
        val locKey = cityLocationKey(city, units.secondaryLat, units.secondaryLon)
        if (!forceRefresh && isCacheValidForLocation(cached, locKey)) {
            return@withContext cached
        }
        val fetched = fetchWeatherForLocation(
            cityName = city,
            lat = units.secondaryLat,
            lon = units.secondaryLon,
            locationKey = locKey,
            existingCache = cached.takeIf { it.locationKey == locKey },
            includeForecastAndAqi = false
        )
        prefs.saveSecondaryWeatherCache(fetched)
        fetched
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
        if (!hasLocationPermission()) return null

        val fused = runCatching {
            suspendCancellableCoroutine<Location?> { cont ->
                val client = LocationServices.getFusedLocationProviderClient(context)
                client.lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }.getOrNull()
        if (fused != null) return fused

        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", ExternalApiInfo.USER_AGENT)
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val maxChars = 512 * 1024
            conn.inputStream.bufferedReader().use { reader ->
                val buf = CharArray(maxChars + 1)
                var total = 0
                while (total < buf.size) {
                    val read = reader.read(buf, total, buf.size - total)
                    if (read <= 0) break
                    total += read
                }
                if (total > maxChars) throw IllegalStateException("Response too large")
                String(buf, 0, total)
            }
        } finally {
            conn.disconnect()
        }
    }
}
