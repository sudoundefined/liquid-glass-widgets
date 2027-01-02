package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.widgets.WidgetDensity
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class FiveDayForecastWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_five_day_forecast)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val units = prefs.getUnitsConfig()
        val snap = WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId, forceRefresh = false)
        val city = snap.cityName.ifBlank { units.cityName }
        val scale = context.resources.configuration.fontScale
        val visible = WidgetDensity.daily(rv, heightDp, scale)
        val span = context.resources.getQuantityString(R.plurals.widget_ui_days, visible, visible)
        rv.setTextViewText(R.id.fd_header, if (snap.hasData) {
            context.getString(R.string.widget_ui_weather_span, city, snap.status().shortBadge, span)
        } else context.getString(R.string.widget_ui_sync_city, city))
        rv.setTextColor(R.id.fd_header, if (GalleryGlass.matches(config)) GalleryGlass.blue else palette.secondaryText)

        val days = snap.daily
        val gMin = days.minOfOrNull { it.minC }?.toFloat() ?: 0f
        val gMax = days.maxOfOrNull { it.maxC }?.toFloat() ?: 1f

        val dayIds = listOf(R.id.fd_d1, R.id.fd_d2, R.id.fd_d3, R.id.fd_d4, R.id.fd_d5)
        val iconIds = listOf(R.id.fd_i1, R.id.fd_i2, R.id.fd_i3, R.id.fd_i4, R.id.fd_i5)
        val minIds = listOf(R.id.fd_min1, R.id.fd_min2, R.id.fd_min3, R.id.fd_min4, R.id.fd_min5)
        val barIds = listOf(R.id.fd_bar1, R.id.fd_bar2, R.id.fd_bar3, R.id.fd_bar4, R.id.fd_bar5)
        val maxIds = listOf(R.id.fd_max1, R.id.fd_max2, R.id.fd_max3, R.id.fd_max4, R.id.fd_max5)

        for (i in 0 until visible) {
            val d = days.getOrNull(i)
            val label = if (i == 0) context.getString(R.string.widget_ui_today) else d?.dateIso?.let {
                runCatching { LocalDate.parse(it).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }.getOrDefault(context.getString(R.string.widget_ui_day_number, i + 1))
            } ?: LocalDate.now().plusDays(i.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())

            rv.setTextViewText(dayIds[i], label)
            rv.setTextColor(dayIds[i], palette.primaryText)
            rv.setViewVisibility(barIds[i], if (d != null) android.view.View.VISIBLE else android.view.View.INVISIBLE)
            rv.setViewVisibility(iconIds[i], if (d?.weatherCode != null) android.view.View.VISIBLE else android.view.View.INVISIBLE)
            if (d != null) {
                rv.setImageViewBitmap(iconIds[i], AppleStyleIconSet.renderWeatherGlyph(AppleStyleIconSet.wmoCodeToGlyph(d.weatherCode, true), 54))
                rv.setTextViewText(minIds[i], UnitConverter.formatTemp(d.minC, units.useFahrenheit))
                rv.setTextColor(minIds[i], palette.tertiaryText)
                rv.setImageViewBitmap(
                    barIds[i],
                    CanvasGaugeRenderer.renderTempRangeBar(
                        widthPx = 190, heightPx = 18,
                        globalMin = gMin, globalMax = gMax,
                        dayMin = d.minC.toFloat(), dayMax = d.maxC.toFloat(),
                        currentTemp = if (i == 0 && snap.hasData) snap.currentTempC.toFloat() else null,
                        palette = palette
                    )
                )
                rv.setTextViewText(maxIds[i], UnitConverter.formatTemp(d.maxC, units.useFahrenheit))
                rv.setTextColor(maxIds[i], palette.primaryText)
            } else {
                rv.setTextViewText(minIds[i], context.getString(R.string.widget_ui_unavailable_mark))
                rv.setTextColor(minIds[i], palette.tertiaryText)
                rv.setTextViewText(maxIds[i], context.getString(R.string.widget_ui_unavailable_mark))
                rv.setTextColor(maxIds[i], palette.primaryText)
            }
        }

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId)
        )
        return rv
    }
}
