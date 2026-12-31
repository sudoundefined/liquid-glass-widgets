package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import com.liquidglass.widgets.widgets.WidgetSizeClass

class CurrentWeatherWidget : BaseGlassWidgetProvider() {
    override fun supportsWideVariant(): Boolean = true
    override fun supportsStripVariant(): Boolean = true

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
        val sizeClass = sizeClassOf(widthDp, heightDp)
        val isStrip = sizeClass == WidgetSizeClass.COMPACT_STRIP
        val layoutRes = if (isStrip) R.layout.widget_current_weather_strip else R.layout.widget_current_weather
        val rv = RemoteViews(context.packageName, layoutRes)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        val units = prefs.getUnitsConfig()
        val ov = prefs.getWidgetOverride(appWidgetId)
        val snap = WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId, forceRefresh = false)
        val st = snap.status()
        val glyph = AppleStyleIconSet.wmoCodeToGlyph(snap.weatherCode, snap.isDay)
        val cityLabel = when {
            !ov.instanceCityName.isNullOrBlank() -> ov.instanceCityName
            snap.hasData -> snap.cityName
            else -> snap.cityName.ifBlank { units.cityName }
        }

        rv.setViewVisibility(R.id.wx_icon, if (snap.hasData) View.VISIBLE else View.GONE)
        if (snap.hasData) rv.setImageViewBitmap(R.id.wx_icon, AppleStyleIconSet.renderWeatherGlyph(glyph, if (isStrip) 96 else 120))
        applyHeaderStyle(rv, R.id.wx_city, cityLabel, palette)
        if (!isStrip) {
            rv.setViewVisibility(R.id.wx_badge, if (sizeClass == WidgetSizeClass.COMPACT_SQUARE) View.GONE else View.VISIBLE)
            rv.setTextViewText(R.id.wx_badge, st.shortBadge)
            rv.setTextColor(R.id.wx_badge, palette.accentColor)
        }
        if (!snap.hasData) {
            rv.setTextViewText(R.id.wx_temp, "—")
            rv.setTextColor(R.id.wx_temp, palette.primaryText)
            rv.setTextViewText(R.id.wx_condition, st.shortBadge)
            rv.setTextColor(R.id.wx_condition, palette.primaryText)
            rv.setTextViewText(R.id.wx_meta, snap.lastError ?: st.message ?: "Tap to sync")
            rv.setTextColor(R.id.wx_meta, palette.tertiaryText)
        } else {
            rv.setTextViewText(R.id.wx_temp, UnitConverter.formatTemp(snap.currentTempC, units.useFahrenheit))
            rv.setTextColor(R.id.wx_temp, palette.primaryText)
            rv.setTextViewText(R.id.wx_condition, AppleStyleIconSet.wmoCodeToLabel(snap.weatherCode))
            rv.setTextColor(R.id.wx_condition, palette.primaryText)

            val today = snap.daily.firstOrNull()
            val hl = if (today != null) {
                val range = "H ${UnitConverter.formatTemp(today.maxC, units.useFahrenheit)}   L ${UnitConverter.formatTemp(today.minC, units.useFahrenheit)}"
                val feels = UnitConverter.formatTemp(snap.feelsLikeC, units.useFahrenheit)
                if (isWide) "$range · Feels $feels" else range
            } else {
                "Feels ${UnitConverter.formatTemp(snap.feelsLikeC, units.useFahrenheit)} · ${snap.humidityPct?.let { "$it%" } ?: "—"}"
            }
            val meta = if (st.state != com.liquidglass.widgets.core.data.DataState.FRESH) {
                "${st.shortBadge} · $hl"
            } else hl
            rv.setTextViewText(R.id.wx_meta, meta)
            rv.setTextColor(R.id.wx_meta, palette.tertiaryText)
        }

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId)
        )
        return rv
    }
}
