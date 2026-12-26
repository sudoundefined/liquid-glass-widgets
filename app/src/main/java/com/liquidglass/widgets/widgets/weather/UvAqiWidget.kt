package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class UvAqiWidget : BaseGlassWidgetProvider() {
    override fun supportsWideVariant(): Boolean = true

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
        val rv = RemoteViews(context.packageName, R.layout.widget_uv_aqi)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        val units = prefs.getUnitsConfig()
        val snap = WeatherRepository(context, prefs).getWeather(forceRefresh = false)
        val city = if (snap.hasData) snap.cityName else units.cityName
        applyHeaderStyle(rv, R.id.ua_title, "Air quality · $city", palette)

        val aqiVal = snap.usAqi
        val (aqiLabel, aqiColor) = when {
            !snap.hasData || aqiVal == null -> "Unavailable" to palette.secondaryText
            aqiVal <= 50 -> "Good" to Color.parseColor("#6EE4B1")
            aqiVal <= 100 -> "Moderate" to Color.parseColor("#FFD371")
            aqiVal <= 150 -> "Sensitive" to Color.parseColor("#F4AC72")
            else -> "Poor" to Color.parseColor("#EF8A9E")
        }
        rv.setTextViewText(R.id.ua_level, aqiLabel)
        rv.setTextColor(R.id.ua_level, aqiColor)

        val uvFrac = if (snap.hasData) (snap.uvIndex / 11.0).toFloat() else 0f
        val aqiFrac = if (aqiVal != null) (aqiVal / 200.0).toFloat() else 0f

        rv.setImageViewBitmap(
            R.id.ua_ring_uv,
            CanvasGaugeRenderer.renderRing(
                156, uvFrac, if (snap.hasData) String.format(java.util.Locale.US, "%.0f", snap.uvIndex) else "—", "UV",
                Color.parseColor("#FFD371"), Color.parseColor("#FF9F0A"), palette, filledCore = true
            )
        )
        rv.setImageViewBitmap(
            R.id.ua_ring_aqi,
            CanvasGaugeRenderer.renderRing(
                156, aqiFrac, aqiVal?.toString() ?: "—", "AQI",
                aqiColor, palette.accentColor, palette, filledCore = true
            )
        )
        rv.setImageViewBitmap(
            R.id.ua_aqi_scale,
            CanvasGaugeRenderer.renderAqiScaleBar(320, 24, aqiVal ?: 0, palette)
        )
        rv.setTextViewText(
            R.id.ua_footer,
            if (snap.hasData) {
                "Humidity ${snap.humidityPct}%  ·  Wind ${UnitConverter.formatWind(snap.windKmh, units.useMph)}"
            } else {
                "Tap to load live UV & air quality"
            }
        )
        rv.setTextColor(R.id.ua_footer, palette.tertiaryText)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId)
        )
        return rv
    }
}
