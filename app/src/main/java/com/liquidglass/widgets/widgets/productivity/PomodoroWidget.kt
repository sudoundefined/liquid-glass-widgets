package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.graphics.Color
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.util.Locale

class PomodoroWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_pomodoro)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val state = prefs.getPomodoroState()
        val totalMs = if (state.isBreak) 5 * 60_000L else 25 * 60_000L
        val now = System.currentTimeMillis()
        val remMs = if (state.running && state.endEpochMs > now) {
            state.endEpochMs - now
        } else if (state.running) {
            0L
        } else {
            state.remainingMs.coerceIn(0L, totalMs)
        }
        val sec = (remMs / 1000L).toInt()
        val clock = String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
        val frac = (remMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

        rv.setImageViewBitmap(
            R.id.pomo_ring,
            CanvasGaugeRenderer.renderRing(
                160,
                frac,
                if (state.running && remMs > 0L) (if (state.isBreak) "BRK" else "LIVE") else clock,
                if (state.isBreak) "BREAK" else "FOCUS",
                if (state.isBreak) Color.parseColor("#30D158") else palette.accentColor,
                palette.accentSecondary,
                palette
            )
        )
        rv.setTextViewText(R.id.pomo_kicker, if (state.isBreak) "BREAK SESSION" else "POMODORO FOCUS")
        rv.setTextColor(R.id.pomo_kicker, palette.accentColor)

        if (state.running && remMs > 0L) {
            rv.setViewVisibility(R.id.pomo_chrono, View.VISIBLE)
            rv.setViewVisibility(R.id.pomo_status, View.GONE)
            rv.setChronometerCountDown(R.id.pomo_chrono, true)
            rv.setChronometer(R.id.pomo_chrono, SystemClock.elapsedRealtime() + remMs, null, true)
            rv.setTextColor(R.id.pomo_chrono, palette.primaryText)
        } else {
            rv.setChronometer(R.id.pomo_chrono, SystemClock.elapsedRealtime(), null, false)
            rv.setViewVisibility(R.id.pomo_chrono, View.GONE)
            rv.setViewVisibility(R.id.pomo_status, View.VISIBLE)
            rv.setTextViewText(R.id.pomo_status, if (remMs == 0L) "Done · Reset" else "$clock · Paused")
            rv.setTextColor(R.id.pomo_status, palette.secondaryText)
        }

        rv.setTextViewText(R.id.pomo_toggle, if (state.running && remMs > 0L) "Pause" else "Start")
        rv.setTextColor(R.id.pomo_toggle, palette.primaryText)
        rv.setTextColor(R.id.pomo_reset, palette.secondaryText)
        rv.setTextViewText(R.id.pomo_mode, if (state.isBreak) "Focus" else "Break")
        rv.setTextColor(R.id.pomo_mode, palette.accentColor)

        rv.setOnClickPendingIntent(R.id.pomo_toggle, actionPendingIntent(context, WidgetActionReceiver.ACTION_POMO_TOGGLE, appWidgetId, requestCodeOffset = 1))
        rv.setOnClickPendingIntent(R.id.pomo_reset, actionPendingIntent(context, WidgetActionReceiver.ACTION_POMO_RESET, appWidgetId, requestCodeOffset = 2))
        rv.setOnClickPendingIntent(R.id.pomo_mode, actionPendingIntent(context, WidgetActionReceiver.ACTION_POMO_MODE, appWidgetId, requestCodeOffset = 3))
        return rv
    }
}
