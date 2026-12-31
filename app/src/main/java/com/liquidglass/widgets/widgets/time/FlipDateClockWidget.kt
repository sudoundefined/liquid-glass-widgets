package com.liquidglass.widgets.widgets.time

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** Automatic uses the gallery clock. Explicit DATE keeps the minimal date layout. */
class FlipDateClockWidget : BaseGlassWidgetProvider() {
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
        val ov = prefs.getWidgetOverride(appWidgetId)
        return if (ov.flipModeOverride != "DATE") {
            val rv = RemoteViews(context.packageName, R.layout.widget_flip_clock)
            val units = prefs.getUnitsConfig()
            applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)
            rv.setTextColor(R.id.flip_day, palette.primaryText)
            val hrFmt = if (units.use24HourClock) "HH" else "hh"
            rv.setCharSequence(R.id.flip_hour, "setFormat12Hour", hrFmt)
            rv.setCharSequence(R.id.flip_hour, "setFormat24Hour", hrFmt)
            rv.setTextColor(R.id.flip_hour, palette.primaryText)
            rv.setTextColor(R.id.flip_minute, palette.primaryText)
            rv.setTextColor(R.id.flip_day_badge, palette.accentColor)
            rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), appWidgetId))
            rv
        } else {
            val rv = RemoteViews(context.packageName, R.layout.widget_minimal_date)
            applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)
            val today = LocalDate.now()
            val weekNum = today.get(WeekFields.of(Locale.getDefault()).weekOfYear())
            rv.setTextViewText(R.id.date_weekday, today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase(Locale.getDefault()))
            rv.setTextColor(R.id.date_weekday, palette.accentColor)
            rv.setTextViewText(R.id.date_day, today.dayOfMonth.toString())
            rv.setTextColor(R.id.date_day, palette.primaryText)
            rv.setTextViewText(R.id.date_month, "${today.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} · W$weekNum")
            rv.setTextColor(R.id.date_month, palette.secondaryText)
            rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
            rv
        }
    }
}
