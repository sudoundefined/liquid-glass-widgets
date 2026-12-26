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
        private const val MAX_HTTP_RESPONSE_CHARS = 256 * 1024
        private val ISO_CODE_REGEX = Regex("^[A-Z]{3}$")

        val supportedCurrencies = listOf("INR", "USD", "EUR", "GBP", "JPY", "AED", "SGD", "AUD", "CAD")

        fun parseFrankfurter(base: String, target: String, json: String): Double? = runCatching {
            JSONObject(json).optJSONObject("rates")?.optDouble(target)?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        }.getOrNull()

        fun parseOpenErApi(target: String, json: String): Double? = runCatching {
            JSONObject(json).optJSONObject("rates")?.optDouble(target)?.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
        }.getOrNull()

        fun isCacheFresh(updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
            updatedAtMs > 0L && nowMs >= updatedAtMs && (nowMs - updatedAtMs) < CACHE_TTL_MS
    }

    suspend fun getRate(base: String, target: String, forceRefresh: Boolean = false): CurrencySnapshot =
        withContext(Dispatchers.IO) {
            val safeBase = base.trim().uppercase().takeIf { ISO_CODE_REGEX.matches(it) } ?: "USD"
            val safeTarget = target.trim().uppercase().takeIf { ISO_CODE_REGEX.matches(it) } ?: "EUR"
            val cached = prefs.getCurrencyCache()
            val matchesPair = cached.base == safeBase && cached.target == safeTarget
            if (!forceRefresh && matchesPair && cached.hasData && isCacheFresh(cached.updatedAtMs)) {
                return@withContext cached
            }
            if (safeBase == safeTarget) {
                val parity = CurrencySnapshot(
                    base = safeBase, target = safeTarget, rate = 1.0,
                    amount = cached.amount, source = "Parity",
                    updatedAtMs = System.currentTimeMillis(),
                    lastError = null
                )
                prefs.saveCurrencyCache(parity)
                return@withContext parity
            }

            if (!forceRefresh) {
                return@withContext if (matchesPair && cached.hasData) cached
                else CurrencySnapshot(base = safeBase, target = safeTarget, amount = cached.amount, lastError = "Waiting for sync")
            }

            // Primary: Frankfurter (canonical commercial-friendly v2 host serving /v1 format)
            val frankRate = runCatching {
                val json = httpGet("https://api.frankfurter.dev/v1/latest?from=$safeBase&to=$safeTarget")
                parseFrankfurter(safeBase, safeTarget, json)
            }.getOrNull()

            if (frankRate != null) {
                val snap = CurrencySnapshot(
                    base = safeBase, target = safeTarget, rate = frankRate,
                    amount = cached.amount, source = "Frankfurter",
                    updatedAtMs = System.currentTimeMillis(),
                    lastError = null
                )
                prefs.saveCurrencyCache(snap)
                return@withContext snap
            }

            // Fallback: open.er-api.com
            val erRate = runCatching {
                val json = httpGet("https://open.er-api.com/v6/latest/$safeBase")
                parseOpenErApi(safeTarget, json)
            }.getOrNull()

            if (erRate != null) {
                val snap = CurrencySnapshot(
                    base = safeBase, target = safeTarget, rate = erRate,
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
                    base = safeBase,
                    target = safeTarget,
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
            conn.inputStream.bufferedReader().use { reader ->
                val buf = CharArray(MAX_HTTP_RESPONSE_CHARS + 1)
                var total = 0
                while (total < buf.size) {
                    val read = reader.read(buf, total, buf.size - total)
                    if (read <= 0) break
                    total += read
                }
                if (total > MAX_HTTP_RESPONSE_CHARS) {
                    throw IllegalStateException("Response too large")
                }
                String(buf, 0, total)
            }
        } finally {
            conn.disconnect()
        }
    }
}
