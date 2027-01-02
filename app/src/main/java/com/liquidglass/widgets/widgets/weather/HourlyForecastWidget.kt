package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.widgets.WidgetDensity
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class HourlyForecastWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_hourly_forecast)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val units = prefs.getUnitsConfig()
        val snap = WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId, forceRefresh = false)
        val city = snap.cityName.ifBlank { units.cityName }
        val scale = context.resources.configuration.fontScale
        val visible = WidgetDensity.hourly(rv, widthDp, scale)
        val span = context.resources.getQuantityString(R.plurals.widget_ui_hours, visible, visible)
        rv.setTextViewText(R.id.hr_header, if (snap.hasData) {
            context.getString(R.string.widget_ui_weather_span, city, snap.status().shortBadge, span)
        } else context.getString(R.string.widget_ui_sync_city, city))
        rv.setTextColor(R.id.hr_header, if (GalleryGlass.matches(config)) GalleryGlass.blue else palette.secondaryText)

        val timeIds = listOf(R.id.hr_t1, R.id.hr_t2, R.id.hr_t3, R.id.hr_t4, R.id.hr_t5, R.id.hr_t6)
        val iconIds = listOf(R.id.hr_i1, R.id.hr_i2, R.id.hr_i3, R.id.hr_i4, R.id.hr_i5, R.id.hr_i6)
        val tempIds = listOf(R.id.hr_v1, R.id.hr_v2, R.id.hr_v3, R.id.hr_v4, R.id.hr_v5, R.id.hr_v6)
        val popIds = listOf(R.id.hr_p1, R.id.hr_p2, R.id.hr_p3, R.id.hr_p4, R.id.hr_p5, R.id.hr_p6)
        val fmt = DateTimeFormatter.ofPattern(if (units.use24HourClock) "HH" else "ha")

        for (i in 0 until visible) {
            val pt = snap.hourly.getOrNull(i)
            val label = if (i == 0 && pt != null) context.getString(R.string.widget_ui_now) else pt?.timeIso?.let {
                runCatching { LocalDateTime.parse(it).format(fmt).lowercase() }.getOrDefault("+${i}h")
            } ?: "+${i}h"
            val wmo = pt?.weatherCode
            val isDay = pt?.isDay
            val pop = pt?.precipPct

            rv.setTextViewText(timeIds[i], label)
            rv.setTextColor(timeIds[i], palette.tertiaryText)
            rv.setViewVisibility(iconIds[i], if (wmo == null) android.view.View.INVISIBLE else android.view.View.VISIBLE)
            if (wmo != null) rv.setImageViewBitmap(iconIds[i], AppleStyleIconSet.renderWeatherGlyph(AppleStyleIconSet.wmoCodeToGlyph(wmo, isDay), 64))
            rv.setTextViewText(tempIds[i], if (pt != null) UnitConverter.formatTemp(pt.tempC, units.useFahrenheit) else context.getString(R.string.widget_ui_unavailable_mark))
            rv.setTextColor(tempIds[i], palette.primaryText)
            rv.setViewVisibility(popIds[i], if (WidgetDensity.showRain(heightDp, scale) && pop != null) android.view.View.VISIBLE else android.view.View.GONE)
            rv.setTextViewText(popIds[i], if (pop != null) "$pop%" else context.getString(R.string.widget_ui_unavailable_mark))
            rv.setTextColor(popIds[i], palette.accentColor)
        }

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId)
        )
        return rv
    }
}
