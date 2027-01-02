package com.liquidglass.widgets.widgets.time

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.widgets.WidgetDensity
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import java.time.ZoneId
import java.time.ZonedDateTime

class WorldClockWidget : BaseGlassWidgetProvider() {

    companion object {
        internal fun bindCities(
            context: Context, rv: RemoteViews, palette: GlassPalette,
            zones: List<String>, use24: Boolean, widthDp: Float, heightDp: Float
        ) {
            WidgetDensity.worldClock(rv, heightDp, context.resources.configuration.fontScale)
            val fmtPattern = if (use24) "HH:mm" else "h:mm"

            rv.setTextViewText(R.id.wc_header, context.getString(R.string.widget_ui_world_clock))
            rv.setTextColor(R.id.wc_header, ClockFaces.accent(palette))
            rv.setTextViewText(R.id.wc_badge, context.resources.getQuantityString(R.plurals.widget_ui_city_count, zones.size, zones.size))
            rv.setTextColor(R.id.wc_badge, palette.secondaryText)

            val slotIds = listOf(R.id.wc_slot_1, R.id.wc_slot_2, R.id.wc_slot_3, R.id.wc_slot_4)
            val cityIds = listOf(R.id.wc_city_1, R.id.wc_city_2, R.id.wc_city_3, R.id.wc_city_4)
            val timeIds = listOf(R.id.wc_time_1, R.id.wc_time_2, R.id.wc_time_3, R.id.wc_time_4)
            val metaIds = listOf(R.id.wc_meta_1, R.id.wc_meta_2, R.id.wc_meta_3, R.id.wc_meta_4)

            val showOffset = widthDp >= 340f && context.resources.configuration.fontScale < 1.3f
            for (idx in 0 until 4) {
                val zoneStr = zones.getOrNull(idx)
                if (zoneStr.isNullOrBlank()) {
                    rv.setViewVisibility(slotIds[idx], View.INVISIBLE)
                    continue
                }
                rv.setViewVisibility(slotIds[idx], View.VISIBLE)
                val zone = runCatching { ZoneId.of(zoneStr) }.getOrDefault(ZoneId.systemDefault())
                val zdt = ZonedDateTime.now(zone)
                val cityLabel = zone.id.substringAfterLast('/').replace('_', ' ')
                val offsetStr = formatUtcOffset(zdt.offset.id)

                rv.setTextViewText(cityIds[idx], cityLabel)
                rv.setTextColor(cityIds[idx], palette.secondaryText)
                rv.setString(timeIds[idx], "setTimeZone", zone.id)
                ClockFaces.format(rv, timeIds[idx], fmtPattern)
                rv.setTextColor(timeIds[idx], palette.primaryText)
                rv.setViewVisibility(metaIds[idx], if (showOffset) View.VISIBLE else View.GONE)
                rv.setContentDescription(cityIds[idx], "$cityLabel, $offsetStr")
                rv.setTextViewText(metaIds[idx], offsetStr)
                rv.setTextColor(metaIds[idx], palette.tertiaryText)
            }
        }

        fun formatUtcOffset(offsetId: String): String = when {
            offsetId == "Z" || offsetId == "+00:00" || offsetId == "-00:00" || offsetId.isBlank() -> "UTC"
            offsetId.endsWith(":00") -> "UTC${offsetId.removeSuffix(":00")}"
            else -> "UTC$offsetId"
        }
    }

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
        bindCities(context, rv, palette, zones, units.use24HourClock, widthDp, heightDp)
        rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
        return rv
    }
}
