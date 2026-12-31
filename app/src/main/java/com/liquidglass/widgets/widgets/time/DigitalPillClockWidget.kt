package com.liquidglass.widgets.widgets.time

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetSizeClass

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
        val alarm = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock
        ClockFaces.digital(context, rv, palette, widthDp, heightDp, units.use24HourClock, alarm?.triggerTime)

        rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), appWidgetId))
        return rv
    }
}
