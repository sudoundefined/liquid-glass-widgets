package com.liquidglass.widgets.widgets.time

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.provider.AlarmClock
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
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

        val dialSize = 320
        val dial = CanvasGaugeRenderer.renderAnalogClockDial(dialSize, palette)
        val hour = CanvasGaugeRenderer.renderClockHand(dialSize, 0.23f, 0.032f, palette.primaryText)
        val minute = CanvasGaugeRenderer.renderClockHand(dialSize, 0.34f, 0.022f, palette.primaryText)
        val second = CanvasGaugeRenderer.renderClockHand(dialSize, 0.38f, 0.011f, palette.accentColor)

        rv.setIcon(R.id.analog_clock, "setDial", Icon.createWithBitmap(dial))
        rv.setIcon(R.id.analog_clock, "setHourHand", Icon.createWithBitmap(hour))
        rv.setIcon(R.id.analog_clock, "setMinuteHand", Icon.createWithBitmap(minute))
        rv.setIcon(R.id.analog_clock, "setSecondHand", Icon.createWithBitmap(second))
        rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), appWidgetId))
        return rv
    }
}
