package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

/**
 * Real dual-city weather comparison widget (primary city + user-configured 2nd city in Settings).
 * Zero hardcoded mock temperatures or fallback cities.
 */
class CityCompareWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_city_compare)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        rv.setTextColor(R.id.cc_heading, if (GalleryGlass.matches(config)) GalleryGlass.blue else palette.accentColor)
        val units = prefs.getUnitsConfig()
        val wxA = com.liquidglass.widgets.core.data.WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId)
        val cityA = wxA.cityName.ifBlank { units.cityName }
        rv.setTextViewText(R.id.cc_city_a, cityA)
        rv.setTextColor(R.id.cc_city_a, palette.secondaryText)
        if (wxA.hasData) {
            rv.setViewVisibility(R.id.cc_icon_a, android.view.View.VISIBLE)
            rv.setImageViewBitmap(R.id.cc_icon_a, AppleStyleIconSet.renderWeatherGlyph(
                AppleStyleIconSet.wmoCodeToGlyph(wxA.weatherCode, wxA.isDay), 92
            ))
        } else {
            rv.setViewVisibility(R.id.cc_icon_a, android.view.View.GONE)
        }
        rv.setTextViewText(
            R.id.cc_temp_a,
            if (wxA.hasData) UnitConverter.formatTemp(wxA.currentTempC, units.useFahrenheit) else "—"
        )
        rv.setTextColor(R.id.cc_temp_a, palette.primaryText)
        val aqiStr = if (wxA.hasData && wxA.usAqi != null) " · AQI ${wxA.usAqi}" else ""
        rv.setTextViewText(
            R.id.cc_cond_a,
            if (wxA.hasData) AppleStyleIconSet.wmoCodeToLabel(wxA.weatherCode) + aqiStr else "Tap to refresh"
        )
        rv.setTextColor(R.id.cc_cond_a, palette.accentColor)

        val secondName = units.secondaryCityName.trim()
        val wxB = if (secondName.isNotEmpty()) com.liquidglass.widgets.core.data.WeatherRepository(context, prefs).getSecondaryWeather() else null
        val matchesB = wxB != null && wxB.hasData && wxB.cityName.equals(secondName, ignoreCase = true)

        rv.setTextViewText(R.id.cc_city_b, secondName.ifEmpty { context.getString(R.string.widget_ui_second_city) })
        rv.setTextColor(R.id.cc_city_b, palette.secondaryText)
        if (matchesB && wxB != null) {
            rv.setViewVisibility(R.id.cc_icon_b, android.view.View.VISIBLE)
            rv.setImageViewBitmap(R.id.cc_icon_b, AppleStyleIconSet.renderWeatherGlyph(
                AppleStyleIconSet.wmoCodeToGlyph(wxB.weatherCode, wxB.isDay), 92
            ))
        } else {
            rv.setViewVisibility(R.id.cc_icon_b, android.view.View.GONE)
        }
        rv.setTextViewText(
            R.id.cc_temp_b,
            if (matchesB) UnitConverter.formatTemp(wxB!!.currentTempC, units.useFahrenheit) else "—"
        )
        rv.setTextColor(R.id.cc_temp_b, palette.primaryText)
        rv.setTextViewText(
            R.id.cc_cond_b,
            when {
                secondName.isEmpty() -> context.getString(R.string.widget_ui_set_in_settings)
                matchesB -> AppleStyleIconSet.wmoCodeToLabel(wxB!!.weatherCode)
                !wxB?.lastError.isNullOrBlank() -> "Offline · retry"
                else -> "Tap to sync"
            }
        )
        rv.setTextColor(R.id.cc_cond_b, if (matchesB) palette.accentColor else palette.tertiaryText)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId, requestCodeOffset = 1)
        )
        return rv
    }
}
