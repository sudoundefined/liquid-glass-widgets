package com.liquidglass.widgets.widgets.time

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.LiquidGlassRenderer
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Dual-mode widget: renders Split Flip Glass Clock tiles at 4x2 (or FLIP override),
 * and editorial Minimal Date card at 2x2 (or DATE override).
 */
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
        val useFlip = when (ov.flipModeOverride) {
            "FLIP" -> true
            "DATE" -> false
            else -> isWide
        }

        return if (useFlip) {
            val rv = RemoteViews(context.packageName, R.layout.widget_flip_clock)
            val units = prefs.getUnitsConfig()
            val tileBmp = LiquidGlassRenderer.renderCardOrNull(
                context = context,
                widthDp = (widthDp / 2f).coerceAtLeast(110f),
                heightDp = heightDp,
                config = config,
                splitCrease = true,
                cornerRadiusOverrideDp = 22f,
                meshSpec = prefs.getMeshSpecById(config.customMeshSpecId),
                resolvedPalette = palette
            )
            if (tileBmp != null) {
                rv.setImageViewBitmap(R.id.flip_left_bg, tileBmp)
                rv.setImageViewBitmap(R.id.flip_right_bg, tileBmp)
            } else {
                val fallback = fallbackDrawableFor(config, palette)
                rv.setImageViewResource(R.id.flip_left_bg, fallback)
                rv.setImageViewResource(R.id.flip_right_bg, fallback)
            }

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
