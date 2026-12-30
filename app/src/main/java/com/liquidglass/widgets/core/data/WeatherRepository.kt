package com.liquidglass.widgets.core.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CancellationException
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

        const val MEASUREMENT_SCHEMA = 1
        private val wmoCodes = setOf(0,1,2,3,45,48,51,53,55,56,57,61,63,65,66,67,71,73,75,77,80,81,82,85,86,95,96,99)
        private fun validInt(value: Double, range: IntRange): Int? =
            value.takeIf { it.isFinite() && it == it.toInt().toDouble() && it.toInt() in range }?.toInt()
        private fun validWmo(value: Double): Int? = validInt(value, 0..99)?.takeIf { it in wmoCodes }
        private fun validDay(value: Double): Boolean? = validInt(value, 0..1)?.let { it == 1 }
        fun validCoordinates(lat: Double, lon: Double): Boolean = lat in -90.0..90.0 && lon in -180.0..180.0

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
            val feelsLike = current.optDouble("apparent_temperature", Double.NaN).takeIf { it.isFinite() }
            val humidity = validInt(current.optDouble("relative_humidity_2m", Double.NaN), 0..100)
            val wind = current.optDouble("wind_speed_10m", Double.NaN).takeIf { it.isFinite() && it >= 0 }
            val wmo = validWmo(current.optDouble("weather_code", Double.NaN))
            val isDay = validDay(current.optDouble("is_day", Double.NaN))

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
                            weatherCode = validWmo(codes?.optDouble(i, Double.NaN) ?: Double.NaN),
                            precipPct = validInt(precip?.optDouble(i, Double.NaN) ?: Double.NaN, 0..100),
                            isDay = validDay(days?.optDouble(i, Double.NaN) ?: Double.NaN)
                        )
                    )
                }
            }

            val dailyObj = root.optJSONObject("daily")
            val daily = mutableListOf<DailyPoint>()
            var uvMaxToday: Double? = null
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
                    val uv = uvs?.optDouble(i, Double.NaN)?.takeIf { it.isFinite() && it >= 0.0 }
                    if (i == 0) uvMaxToday = uv
                    daily.add(
                        DailyPoint(
                            dateIso = dates?.optString(i).orEmpty(),
                            minC = minC,
                            maxC = maxC,
                            weatherCode = validWmo(codes?.optDouble(i, Double.NaN) ?: Double.NaN),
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
                        validInt(cur.optDouble("us_aqi", Double.NaN), 0..500)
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
                permissionMissing = false,
                measurementSchema = MEASUREMENT_SCHEMA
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
                    if (name.isEmpty() || !validCoordinates(lat, lon)) continue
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
            updatedAtMs > 0L && nowMs >= updatedAtMs && (nowMs - updatedAtMs) < CACHE_TTL_MS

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
        val matchingCache = cached?.takeIf { it.locationKey == locKey && it.measurementSchema == MEASUREMENT_SCHEMA }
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
        if (locationKeyForInstance(prefs.getWidgetOverride(appWidgetId)) == locKey) prefs.saveInstanceWeatherCache(appWidgetId, fetched)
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
            if (err is CancellationException) throw err
            if (existingCache != null && existingCache.hasData && existingCache.locationKey == locationKey) {
                existingCache.copy(lastError = "Offline — showing cached reading")
            } else {
                WeatherSnapshot(
                    cityName = cityName,
                    updatedAtMs = 0L,
                    lastError = "Weather unavailable",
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
                if (locationKeyForInstance(prefs.getWidgetOverride(widgetId)) != locKey) return@forEach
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

        if (!forceRefresh) {
            if (units.useGpsLocation && !hasLocationPermission()) {
                return@withContext WeatherSnapshot(cityName = "Location required", permissionMissing = true,
                    lastError = "Enable Location permission or pick a city in Settings")
            }
            val expected = if (units.useGpsLocation) null else cityLocationKey(units.cityName.ifBlank { "Selected City" }, units.latitude, units.longitude)
            return@withContext cached.takeIf {
                it.hasData && it.measurementSchema == MEASUREMENT_SCHEMA &&
                    (if (units.useGpsLocation) it.isGpsResolved else it.locationKey == expected)
            } ?: WeatherSnapshot(cityName = if (units.useGpsLocation) "Current Location" else units.cityName, lastError = "Waiting for sync")
        }

        if (units.useGpsLocation) {
            if (!hasLocationPermission()) {
                val missing = WeatherSnapshot(
                    cityName = "Location required",
                    updatedAtMs = 0L,
                    lastError = "Enable Location permission or pick a city in Settings",
                    permissionMissing = true
                )
                if (prefs.getUnitsConfig().samePrimaryLocation(units)) prefs.saveWeatherCache(missing)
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
                if (prefs.getUnitsConfig().samePrimaryLocation(units)) prefs.saveWeatherCache(unavailable)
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
            if (prefs.getUnitsConfig().samePrimaryLocation(units)) prefs.saveWeatherCache(snapshot)
            snapshot
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            val failed = if (cached.hasData && cached.locationKey == locKey) {
                cached.copy(lastError = "Offline — showing cached reading")
            } else {
                WeatherSnapshot(
                    cityName = label,
                    updatedAtMs = 0L,
                    lastError = "Weather unavailable",
                    locationKey = locKey
                )
            }
            if (prefs.getUnitsConfig().samePrimaryLocation(units)) prefs.saveWeatherCache(failed)
            failed
        }
    }

    suspend fun getSecondaryWeather(forceRefresh: Boolean = false): WeatherSnapshot = withContext(Dispatchers.IO) {
        val units = prefs.getUnitsConfig()
        val city = units.secondaryCityName.trim()
        if (city.isEmpty()) return@withContext WeatherSnapshot()
        val cached = prefs.getSecondaryWeatherCache()
        val locKey = cityLocationKey(city, units.secondaryLat, units.secondaryLon)
        if (!forceRefresh) {
            return@withContext cached.takeIf {
                it.hasData && it.measurementSchema == MEASUREMENT_SCHEMA && it.locationKey == locKey
            } ?: WeatherSnapshot(cityName = city, lastError = "Waiting for sync")
        }
        val fetched = fetchWeatherForLocation(
            cityName = city,
            lat = units.secondaryLat,
            lon = units.secondaryLon,
            locationKey = locKey,
            existingCache = cached.takeIf { it.locationKey == locKey },
            includeForecastAndAqi = false
        )
        if (prefs.getUnitsConfig().let { it.secondaryCityName == units.secondaryCityName && it.secondaryLat == units.secondaryLat && it.secondaryLon == units.secondaryLon }) prefs.saveSecondaryWeatherCache(fetched)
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
        if (fused != null && isRecentLocation(fused)) return fused

        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?.takeIf { isRecentLocation(it) }
        }.getOrNull()
    }

    private fun isRecentLocation(location: Location): Boolean =
        (android.os.SystemClock.elapsedRealtime() - location.elapsedRealtimeNanos / 1_000_000L) in 0..30 * 60_000L &&
            validCoordinates(location.latitude, location.longitude)

    private fun UnitsConfig.samePrimaryLocation(other: UnitsConfig): Boolean =
        useGpsLocation == other.useGpsLocation && cityName == other.cityName &&
            latitude == other.latitude && longitude == other.longitude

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
