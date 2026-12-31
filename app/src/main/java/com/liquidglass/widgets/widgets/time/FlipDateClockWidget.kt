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
            val layout = if (widthDp < 220f) R.layout.widget_flip_clock_compact else R.layout.widget_flip_clock
            val rv = RemoteViews(context.packageName, layout)
            val units = prefs.getUnitsConfig()
            applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)
            ClockFaces.flip(rv, palette, units.use24HourClock)
            rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, Intent(AlarmClock.ACTION_SHOW_ALARMS), appWidgetId))
            rv
        } else {
            val rv = RemoteViews(context.packageName, R.layout.widget_minimal_date)
            applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)
            ClockFaces.date(context, rv, palette)
            rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
            rv
        }
    }
}
