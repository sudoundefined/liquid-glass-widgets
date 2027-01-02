package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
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

        val state = prefs.getPomodoroState(appWidgetId)
        val totalMs = if (state.isBreak) 5 * 60_000L else 25 * 60_000L
        val nowEpoch = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val remMs = state.computeRemainingMs(nowEpoch, nowElapsed, android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1))
        val sec = (remMs / 1000L).toInt()
        val clock = String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
        val frac = (remMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

        val tint = if (state.isBreak) palette.accentSecondary else palette.accentColor
        rv.setImageViewBitmap(R.id.pomo_progress,
            CanvasGaugeRenderer.renderHorizontalBar(400, 12, 1f - frac, tint, tint, palette))
        rv.setTextViewText(R.id.pomo_kicker, context.getString(
            if (state.isBreak) R.string.widget_ui_break else R.string.widget_ui_focus))
        rv.setTextColor(R.id.pomo_kicker, tint)

        if (state.running && remMs > 0L) {
            rv.setViewVisibility(R.id.pomo_chrono, View.VISIBLE)
            rv.setViewVisibility(R.id.pomo_status, View.GONE)
            rv.setChronometerCountDown(R.id.pomo_chrono, true)
            rv.setChronometer(R.id.pomo_chrono, nowElapsed + remMs, null, true)
            rv.setTextColor(R.id.pomo_chrono, palette.primaryText)
        } else {
            rv.setChronometer(R.id.pomo_chrono, nowElapsed, null, false)
            rv.setViewVisibility(R.id.pomo_chrono, View.GONE)
            rv.setViewVisibility(R.id.pomo_status, View.VISIBLE)
            rv.setTextViewText(R.id.pomo_status, if (remMs == 0L) context.getString(R.string.widget_ui_done) else clock)
            rv.setTextColor(R.id.pomo_status, palette.primaryText)
        }

        rv.setTextViewText(R.id.pomo_toggle, context.getString(if (state.running && remMs > 0L) R.string.widget_ui_pause else R.string.widget_ui_start))
        rv.setTextColor(R.id.pomo_toggle, GalleryGlass.ink)
        rv.setTextColor(R.id.pomo_reset, palette.secondaryText)
        rv.setTextViewText(R.id.pomo_mode, context.getString(if (state.isBreak) R.string.widget_ui_focus else R.string.widget_ui_break))
        rv.setTextColor(R.id.pomo_mode, palette.accentColor)

        rv.setOnClickPendingIntent(R.id.pomo_toggle, actionPendingIntent(context, WidgetActionReceiver.ACTION_POMO_TOGGLE, appWidgetId, requestCodeOffset = 1))
        rv.setOnClickPendingIntent(R.id.pomo_reset, actionPendingIntent(context, WidgetActionReceiver.ACTION_POMO_RESET, appWidgetId, requestCodeOffset = 2))
        rv.setOnClickPendingIntent(R.id.pomo_mode, actionPendingIntent(context, WidgetActionReceiver.ACTION_POMO_MODE, appWidgetId, requestCodeOffset = 3))
        return rv
    }
}
