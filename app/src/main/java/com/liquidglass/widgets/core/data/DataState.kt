package com.liquidglass.widgets.core.data

/**
 * Explicit data freshness and availability states shared across repositories,
 * widgets, companion previews, and diagnostics. Zero fabricated placeholder values.
 */
enum class DataState {
    FRESH,
    STALE,
    UNAVAILABLE,
    ERROR,
    PERMISSION_REQUIRED
}

data class DataStatus(
    val state: DataState,
    val updatedAtMs: Long = 0L,
    val message: String? = null
) {
    val shortBadge: String
        get() = when (state) {
            DataState.FRESH -> "Live"
            DataState.STALE -> "Stale"
            DataState.UNAVAILABLE -> "No data"
            DataState.ERROR -> "Error"
            DataState.PERMISSION_REQUIRED -> "Permission"
        }
}

object DataStateResolver {
    fun resolve(
        hasData: Boolean,
        updatedAtMs: Long,
        ttlMs: Long,
        hasPermission: Boolean = true,
        lastError: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): DataStatus {
        if (!hasPermission) {
            return DataStatus(DataState.PERMISSION_REQUIRED, updatedAtMs, lastError ?: "Permission required")
        }
        if (!hasData || updatedAtMs <= 0L) {
            return if (!lastError.isNullOrBlank()) {
                DataStatus(DataState.ERROR, 0L, lastError)
            } else {
                DataStatus(DataState.UNAVAILABLE, 0L, "No cached data yet")
            }
        }
        if (updatedAtMs > nowMs) return DataStatus(DataState.STALE, updatedAtMs, "Clock changed — refresh required")
        val ageMs = nowMs - updatedAtMs
        return when {
            !lastError.isNullOrBlank() -> DataStatus(DataState.STALE, updatedAtMs, lastError)
            ageMs < ttlMs -> DataStatus(DataState.FRESH, updatedAtMs, null)
            else -> DataStatus(DataState.STALE, updatedAtMs, "Cached ${ageMs / 60_000L}m ago")
        }
    }
}

object ExternalApiInfo {
    val USER_AGENT: String
        get() = "${com.liquidglass.widgets.core.GlasoraBrand.APP_NAME}/${com.liquidglass.widgets.BuildConfig.VERSION_NAME} (+https://github.com/sudoundefined/liquid-glass-widgets)"
    const val WEATHER_ATTRIBUTION = "Weather & Air Quality: Open-Meteo (CC BY 4.0, non-commercial free tier) & CAMS ENSEMBLE"
    const val CURRENCY_ATTRIBUTION = "Rates By Exchange Rate API (open.er-api.com) & Frankfurter (MIT / ECB reference rates)"
    const val FONTS_ATTRIBUTION = "Typography: Manrope & Roboto Flex (SIL Open Font License 1.1)"
}
