package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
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
        val snap = WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId, forceRefresh = false)
        val city = snap.cityName.ifBlank { units.cityName }
        applyHeaderStyle(rv, R.id.ua_title, "Air quality · $city · ${snap.status().shortBadge}", palette)

        if (GalleryGlass.matches(config)) rv.setTextColor(R.id.ua_title, GalleryGlass.blue)
        val expanded = heightDp >= 156f && context.resources.configuration.fontScale < 1.3f
        val aqiVal = if (snap.hasData) snap.usAqi else null
        val uvVal = if (snap.hasData) snap.uvIndex else null
        val (aqiLabel, aqiColor) = when {
            !snap.hasData || aqiVal == null -> "Unavailable" to palette.secondaryText
            aqiVal <= 50 -> "Good" to Color.parseColor("#6EE4B1")
            aqiVal <= 100 -> "Moderate" to Color.parseColor("#FFD371")
            aqiVal <= 150 -> "Sensitive" to Color.parseColor("#F4AC72")
            else -> "Poor" to Color.parseColor("#EF8A9E")
        }
        rv.setViewVisibility(R.id.ua_level, if (expanded) android.view.View.VISIBLE else android.view.View.GONE)
        rv.setTextViewText(R.id.ua_level, aqiLabel)
        rv.setTextColor(R.id.ua_level, aqiColor)

        val gold = if (GalleryGlass.matches(config)) GalleryGlass.gold else palette.accentSecondary
        val uvFrac = uvVal?.let { (it / 11.0).toFloat() } ?: 0f
        val aqiFrac = if (aqiVal != null) (aqiVal / 200.0).toFloat() else 0f

        rv.setImageViewBitmap(
            R.id.ua_ring_uv,
            CanvasGaugeRenderer.renderRing(
                156, uvFrac, uvVal?.let { String.format(java.util.Locale.US, "%.0f", it) } ?: "—", "UV",
                gold, gold, palette
            )
        )
        rv.setImageViewBitmap(
            R.id.ua_ring_aqi,
            CanvasGaugeRenderer.renderRing(
                156, aqiFrac, aqiVal?.toString() ?: "—", "AQI",
                aqiColor, aqiColor, palette
            )
        )
        rv.setContentDescription(
            R.id.ua_ring_uv,
            uvVal?.let { context.getString(R.string.widget_ui_uv_value, String.format(java.util.Locale.getDefault(), "%.0f", it)) }
                ?: context.getString(R.string.widget_ui_uv_unavailable)
        )
        rv.setContentDescription(
            R.id.ua_ring_aqi,
            aqiVal?.let { context.getString(R.string.widget_ui_aqi_value, it) + ", " + aqiLabel }
                ?: context.getString(R.string.widget_ui_aqi_unavailable)
        )
        rv.setViewVisibility(R.id.ua_aqi_scale, if (!expanded || aqiVal == null) android.view.View.GONE else android.view.View.VISIBLE)
        if (expanded && aqiVal != null) rv.setImageViewBitmap(
            R.id.ua_aqi_scale,
            CanvasGaugeRenderer.renderAqiScaleBar(320, 24, aqiVal, palette)
        )
        rv.setTextViewText(
            R.id.ua_footer,
            if (snap.hasData) {
                "Humidity ${snap.humidityPct?.let { "$it%" } ?: "—"}  ·  Wind ${UnitConverter.formatWind(snap.windKmh, units.useMph)}"
            } else {
                "Tap to load live UV & air quality"
            }
        )
        rv.setViewVisibility(R.id.ua_footer, if (expanded || !snap.hasData) android.view.View.VISIBLE else android.view.View.GONE)
        rv.setTextColor(R.id.ua_footer, palette.tertiaryText)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId)
        )
        return rv
    }
}
