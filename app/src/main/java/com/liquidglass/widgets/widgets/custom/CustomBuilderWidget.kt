package com.liquidglass.widgets.widgets.custom

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.CustomWidgetMetric
import com.liquidglass.widgets.core.data.CustomWidgetTapAction
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.glass.AppleStyleIconSet
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.studio.MainActivity
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Native Custom Widget Builder card (LG-022): renders real device data or user text
 * using the persisted CustomWidgetTemplate and per-widget text scale override.
 */
class CustomBuilderWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_custom_builder)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val templateV2 = prefs.getCustomTemplateForWidget(appWidgetId)
        val template = templateV2.toLegacyV1()
        val ov = prefs.getWidgetOverride(appWidgetId)
        val units = prefs.getUnitsConfig()

        rv.setViewVisibility(R.id.cb_kicker, if (template.showKicker) View.VISIBLE else View.GONE)
        rv.setTextViewText(R.id.cb_kicker, template.title.ifBlank { "CUSTOM CARD" }.uppercase(Locale.US))
        rv.setTextColor(R.id.cb_kicker, palette.accentColor)
        rv.setTextViewTextSize(R.id.cb_kicker, TypedValue.COMPLEX_UNIT_SP, scaledSp(10f, ov.textScalePct))

        var computedSubtitle = template.subtitle
        if (template.metric == CustomWidgetMetric.CLOCK) {
            rv.setViewVisibility(R.id.cb_clock, View.VISIBLE)
            rv.setViewVisibility(R.id.cb_value, View.GONE)
            rv.setTextColor(R.id.cb_clock, palette.primaryText)
            rv.setTextViewTextSize(R.id.cb_clock, TypedValue.COMPLEX_UNIT_SP, scaledSp(32f, ov.textScalePct))
        } else {
            rv.setViewVisibility(R.id.cb_clock, View.GONE)
            rv.setViewVisibility(R.id.cb_value, View.VISIBLE)
            rv.setTextColor(R.id.cb_value, palette.primaryText)
            rv.setTextViewTextSize(R.id.cb_value, TypedValue.COMPLEX_UNIT_SP, scaledSp(24f, ov.textScalePct))
            val valueText = when (template.metric) {
                CustomWidgetMetric.CLOCK -> ""
                CustomWidgetMetric.DATE -> LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
                CustomWidgetMetric.BATTERY -> {
                    val b = SystemStatsProvider(context, prefs).getPhoneBattery()
                    val pct = b.levelPct
                    if (b.isAvailable && pct != null) {
                        if (computedSubtitle.isBlank()) computedSubtitle = if (b.isCharging) "Charging" else "Battery"
                        "$pct%"
                    } else {
                        if (computedSubtitle.isBlank()) computedSubtitle = "Battery unavailable"
                        "—"
                    }
                }
                CustomWidgetMetric.WEATHER -> {
                    val wx = prefs.getWeatherCache()
                    val st = wx.status()
                    when (st.state) {
                        com.liquidglass.widgets.core.data.DataState.FRESH,
                        com.liquidglass.widgets.core.data.DataState.STALE -> {
                            val suffix = if (st.state == com.liquidglass.widgets.core.data.DataState.STALE) " · Stale" else ""
                            if (computedSubtitle.isBlank()) {
                                computedSubtitle = "${wx.cityName} · ${AppleStyleIconSet.wmoCodeToLabel(wx.weatherCode)}$suffix"
                            }
                            UnitConverter.formatTemp(wx.currentTempC, units.useFahrenheit)
                        }
                        else -> {
                            computedSubtitle = st.message ?: st.shortBadge
                            "—"
                        }
                    }
                }
                CustomWidgetMetric.NOTE -> {
                    val notes = prefs.getNotesForWidget(appWidgetId)
                    val idx = Math.floorMod(prefs.getNoteIndex(appWidgetId), notes.size.coerceAtLeast(1))
                    notes.getOrNull(idx).orEmpty().ifBlank { "No saved note" }
                }
                CustomWidgetMetric.CUSTOM_TEXT -> template.customValue.ifBlank { "Glasora" }
            }
            rv.setTextViewText(R.id.cb_value, valueText)
        }

        rv.setTextViewText(R.id.cb_subtitle, computedSubtitle)
        rv.setTextColor(R.id.cb_subtitle, palette.secondaryText)
        rv.setTextViewTextSize(R.id.cb_subtitle, TypedValue.COMPLEX_UNIT_SP, scaledSp(12f, ov.textScalePct))

        val clickPi = when (template.tapAction) {
            CustomWidgetTapAction.REFRESH -> actionPendingIntent(
                context, WidgetActionReceiver.ACTION_REFRESH_CUSTOM_BUILDER, appWidgetId, requestCodeOffset = 1
            )
            CustomWidgetTapAction.OPEN_CALENDAR -> PendingIntent.getActivity(
                context, appWidgetId * 100 + 2,
                Intent(Intent.ACTION_VIEW).setData(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            CustomWidgetTapAction.OPEN_CLOCK -> PendingIntent.getActivity(
                context, appWidgetId * 100 + 3,
                Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            CustomWidgetTapAction.OPEN_APP -> PendingIntent.getActivity(
                context, appWidgetId * 100 + 4,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        rv.setOnClickPendingIntent(R.id.widget_root, clickPi)
        return rv
    }
}
