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

class AnalogClockWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_analog_clock)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        ClockFaces.analog(rv, R.id.analog_clock, palette, 320)
        rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), appWidgetId))
        return rv
    }
}
