package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.util.Locale

/**
 * Displays real Open-Meteo hourly precipitation probability with honest empty/offline state.
 */
class RainRadarWidget : BaseGlassWidgetProvider() {

    override suspend fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: GlassStyleConfig,
        palette: GlassPalette,
        prefs: GlassPreferencesRepository,
        widthDp: Float,
        heightDp: Float,
        isWide: Boolean
    ): RemoteViews {
        val forecastTint = if (GalleryGlass.matches(config)) GalleryGlass.blue else palette.accentColor
        val rv = RemoteViews(context.packageName, R.layout.widget_rain_radar)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val wx = com.liquidglass.widgets.core.data.WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId)
        val maxRain = wx.hourly.mapNotNull { it.precipPct }.maxOrNull()
        val hasHourly = wx.hasData && maxRain != null
        val cityHeader = wx.cityName.ifBlank { prefs.getUnitsConfig().cityName }.uppercase(Locale.US)

        rv.setImageViewBitmap(
            R.id.rain_ring,
            CanvasGaugeRenderer.renderRing(
                sizePx = 160,
                progress = if (hasHourly) ((maxRain ?: 0) / 100f).coerceIn(0f, 1f) else 0f,
                centerLabel = if (hasHourly) "$maxRain%" else "—",
                subLabel = "",
                accentStart = forecastTint,
                accentEnd = forecastTint,
                palette = palette
            )
        )
        rv.setContentDescription(
            R.id.rain_ring,
            if (hasHourly && maxRain != null) context.getString(R.string.widget_ui_rain_percent, maxRain)
            else context.getString(R.string.widget_ui_rain_unavailable)
        )
        rv.setTextViewText(R.id.rain_kicker, "RAIN FORECAST · $cityHeader")
        rv.setTextColor(R.id.rain_kicker, forecastTint)

        val summary = when {
            !hasHourly -> if (!wx.lastError.isNullOrBlank()) "Offline · tap to retry" else "No rain data yet"
            (maxRain ?: 0) >= 50 -> "Umbrella advised today"
            (maxRain ?: 0) >= 20 -> "Light showers possible"
            wx.hourly.any { it.precipPct == null } -> "Partial rain data"
            else -> "Low rain risk in forecast"
        }
        rv.setTextViewText(R.id.rain_summary, summary)
        rv.setTextColor(R.id.rain_summary, palette.primaryText)

        val strip = if (hasHourly) {
            wx.hourly.take(4).joinToString(" · ") { pt ->
                val hh = if (pt.timeIso.length >= 13) "${pt.timeIso.substring(11, 13)}h" else pt.timeIso
                "$hh ${pt.precipPct?.let { "$it%" } ?: "—"}"
            }
        } else {
            "Tap to load hourly rain forecast"
        }
        rv.setTextViewText(R.id.rain_strip, strip)
        rv.setTextColor(R.id.rain_strip, palette.secondaryText)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId, requestCodeOffset = 1)
        )
        return rv
    }
}
