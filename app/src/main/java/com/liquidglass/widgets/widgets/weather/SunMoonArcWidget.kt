package com.liquidglass.widgets.widgets.weather

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.SunMoonCalculator
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class SunMoonArcWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_sun_moon_arc)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val units = prefs.getUnitsConfig()
        val snap = WeatherRepository(context, prefs).getWeatherForWidget(appWidgetId, forceRefresh = false)
        val today = snap.daily.firstOrNull()
        val (progress, isDay) = SunMoonCalculator.solarProgress(today?.sunriseIso, today?.sunsetIso)
        val moon = SunMoonCalculator.moonPhase()

        rv.setTextViewText(R.id.sm_header, if (isDay) "Sun Path" else moon.name)
        rv.setTextColor(R.id.sm_header, if (GalleryGlass.matches(config)) GalleryGlass.gold else palette.secondaryText)
        rv.setImageViewBitmap(R.id.sm_moon_icon, CanvasGaugeRenderer.renderMoonPhase(64, moon.phaseFraction, palette))
        rv.setImageViewBitmap(R.id.sm_arc, CanvasGaugeRenderer.renderSunArc(380, 148, progress, isDay, palette))
        rv.setTextViewText(R.id.sm_sunrise, "↑ ${SunMoonCalculator.formatIsoClock(today?.sunriseIso, units.use24HourClock)}")
        rv.setTextColor(R.id.sm_sunrise, palette.primaryText)
        rv.setTextViewText(R.id.sm_sunset, "↓ ${SunMoonCalculator.formatIsoClock(today?.sunsetIso, units.use24HourClock)}")
        rv.setTextColor(R.id.sm_sunset, palette.primaryText)
        rv.setTextViewText(R.id.sm_moon_label, "${moon.illuminationPct}% lit")
        rv.setTextColor(R.id.sm_moon_label, palette.tertiaryText)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_WEATHER, appWidgetId)
        )
        return rv
    }
}
