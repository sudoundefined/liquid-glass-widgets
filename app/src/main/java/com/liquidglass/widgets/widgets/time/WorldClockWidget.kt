package com.liquidglass.widgets.widgets.time

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class WorldClockWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_world_clock)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        val units = prefs.getUnitsConfig()
        val ov = prefs.getWidgetOverride(appWidgetId)
        val zones = ov.worldZones.take(4)
        val fmt = DateTimeFormatter.ofPattern(if (units.use24HourClock) "HH:mm" else "h:mm")

        applyHeaderStyle(rv, R.id.wc_header, "World clock", palette)
        rv.setTextViewText(R.id.wc_badge, "${zones.size} cities")
        rv.setTextColor(R.id.wc_badge, palette.accentColor)

        val cityIds = listOf(R.id.wc_city_1, R.id.wc_city_2, R.id.wc_city_3, R.id.wc_city_4)
        val timeIds = listOf(R.id.wc_time_1, R.id.wc_time_2, R.id.wc_time_3, R.id.wc_time_4)
        val metaIds = listOf(R.id.wc_meta_1, R.id.wc_meta_2, R.id.wc_meta_3, R.id.wc_meta_4)

        zones.forEachIndexed { idx, zoneStr ->
            val zone = runCatching { ZoneId.of(zoneStr) }.getOrDefault(ZoneId.systemDefault())
            val zdt = ZonedDateTime.now(zone)
            val isDay = zdt.hour in 6..18
            val cityLabel = zone.id.substringAfterLast('/').replace('_', ' ').take(9)
            val offsetStr = zdt.offset.id.let { if (it == "Z") "UTC" else "UTC${it.take(3)}" }

            rv.setTextViewText(cityIds[idx], "${if (isDay) "☼" else "☾"} $cityLabel")
            rv.setTextColor(cityIds[idx], palette.secondaryText)
            rv.setTextViewText(timeIds[idx], zdt.format(fmt))
            rv.setTextColor(timeIds[idx], palette.primaryText)
            rv.setTextViewText(metaIds[idx], offsetStr)
            rv.setTextColor(metaIds[idx], palette.tertiaryText)
        }
        rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
        return rv
    }
}
