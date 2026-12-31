package com.liquidglass.widgets.widgets.time

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetSizeClass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DigitalPillClockWidget : BaseGlassWidgetProvider() {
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
        val isStrip = sizeClassOf(widthDp, heightDp) == WidgetSizeClass.COMPACT_STRIP
        val layoutRes = if (isStrip) R.layout.widget_digital_pill_clock_strip else R.layout.widget_digital_pill_clock
        val rv = RemoteViews(context.packageName, layoutRes)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = if (isStrip) heightDp * 0.45f else config.cornerRadiusDp)

        val units = prefs.getUnitsConfig()
        val timePattern = if (units.use24HourClock) "HH:mm" else "h:mm"
        rv.setTextColor(R.id.clock_weekday, palette.accentColor)
        rv.setCharSequence(R.id.clock_time, "setFormat12Hour", timePattern)
        rv.setCharSequence(R.id.clock_time, "setFormat24Hour", timePattern)
        rv.setTextColor(R.id.clock_time, palette.primaryText)
        rv.setTextColor(R.id.clock_date, palette.secondaryText)

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextAlarm = am.nextAlarmClock
        val compact = heightDp < 82f && nextAlarm != null
        rv.setViewVisibility(R.id.clock_weekday, if (compact) View.GONE else View.VISIBLE)
        val datePattern = if (compact) "EEE, MMM d" else "MMM d"
        rv.setCharSequence(R.id.clock_date, "setFormat12Hour", datePattern)
        rv.setCharSequence(R.id.clock_date, "setFormat24Hour", datePattern)
        if (nextAlarm != null) {
            val fmt = SimpleDateFormat(if (units.use24HourClock) "EEE HH:mm" else "EEE h:mm a", Locale.getDefault())
            rv.setViewVisibility(R.id.clock_alarm, View.VISIBLE)
            rv.setTextViewText(R.id.clock_alarm, "⏰ ${fmt.format(Date(nextAlarm.triggerTime))}")
            rv.setTextColor(R.id.clock_alarm, palette.accentColor)
        } else {
            rv.setViewVisibility(R.id.clock_alarm, View.GONE)
        }

        rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), appWidgetId))
        return rv
    }
}
