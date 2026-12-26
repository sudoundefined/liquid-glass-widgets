package com.liquidglass.widgets.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches live currency rates from Frankfurter (keyless) with open.er-api.com fallback
 * and 6-hour caching for minimal battery drain. Zero fabricated offline rates.
 */
class CurrencyRepository(private val prefs: GlassPreferencesRepository) {

    companion object {
        const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

        val supportedCurrencies = listOf("INR", "USD", "EUR", "GBP", "JPY", "AED", "SGD", "AUD", "CAD")

        fun parseFrankfurter(base: String, target: String, json: String): Double? = runCatching {
            JSONObject(json).optJSONObject("rates")?.optDouble(target)?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        }.getOrNull()

        fun parseOpenErApi(target: String, json: String): Double? = runCatching {
            JSONObject(json).optJSONObject("rates")?.optDouble(target)?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        }.getOrNull()

        fun isCacheFresh(updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
            updatedAtMs > 0L && (nowMs - updatedAtMs) < CACHE_TTL_MS
    }

    suspend fun getRate(base: String, target: String, forceRefresh: Boolean = false): CurrencySnapshot =
        withContext(Dispatchers.IO) {
            val cached = prefs.getCurrencyCache()
            val matchesPair = cached.base == base && cached.target == target
            if (!forceRefresh && matchesPair && cached.hasData && isCacheFresh(cached.updatedAtMs)) {
                return@withContext cached
            }
            if (base == target) {
                val parity = CurrencySnapshot(
                    base = base, target = target, rate = 1.0,
                    amount = cached.amount, source = "Parity",
                    updatedAtMs = System.currentTimeMillis(),
                    lastError = null
                )
                prefs.saveCurrencyCache(parity)
                return@withContext parity
            }

            // Primary: Frankfurter
            val frankRate = runCatching {
                val json = httpGet("https://api.frankfurter.app/latest?from=$base&to=$target")
                parseFrankfurter(base, target, json)
            }.getOrNull()

            if (frankRate != null) {
                val snap = CurrencySnapshot(
                    base = base, target = target, rate = frankRate,
                    amount = cached.amount, source = "Frankfurter",
                    updatedAtMs = System.currentTimeMillis(),
                    lastError = null
                )
                prefs.saveCurrencyCache(snap)
                return@withContext snap
            }

            // Fallback: open.er-api.com
            val erRate = runCatching {
                val json = httpGet("https://open.er-api.com/v6/latest/$base")
                parseOpenErApi(target, json)
            }.getOrNull()

            if (erRate != null) {
                val snap = CurrencySnapshot(
                    base = base, target = target, rate = erRate,
                    amount = cached.amount, source = "ExchangeRate-API",
                    updatedAtMs = System.currentTimeMillis(),
                    lastError = null
                )
                prefs.saveCurrencyCache(snap)
                return@withContext snap
            }

            // Honest offline / error state: reuse cached rate ONLY for matching pair with real timestamp
            val result = if (matchesPair && cached.hasData) {
                cached.copy(lastError = "Offline — cached rate")
            } else {
                CurrencySnapshot(
                    base = base,
                    target = target,
                    rate = null,
                    amount = cached.amount,
                    source = "",
                    updatedAtMs = 0L,
                    lastError = "Rate unavailable"
                )
            }
            prefs.saveCurrencyCache(result)
            result
        }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", ExternalApiInfo.USER_AGENT)
        }
        return try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
