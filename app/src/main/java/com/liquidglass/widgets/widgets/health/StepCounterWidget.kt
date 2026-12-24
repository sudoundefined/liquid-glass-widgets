package com.liquidglass.widgets.widgets.health

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.StepRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import com.liquidglass.widgets.widgets.WidgetSizeClass
import java.text.NumberFormat
import java.util.Locale

class StepCounterWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_step_counter)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        val summary = StepRepository(context, prefs).getTodaySteps()
        val nf = NumberFormat.getIntegerInstance(Locale.getDefault())
        val pct = (summary.progress * 100).toInt().coerceIn(0, 100)

        applyHeaderStyle(rv, R.id.step_header, "Steps today", palette)
        rv.setTextViewText(R.id.step_pct, "$pct%")
        rv.setTextColor(R.id.step_pct, palette.accentColor)

        rv.setImageViewBitmap(
            R.id.step_ring,
            CanvasGaugeRenderer.renderRing(
                168, summary.progress, "$pct%", "GOAL",
                palette.accentColor, Color.parseColor("#5AC8FA"), palette, filledCore = true
            )
        )
        rv.setTextViewText(R.id.step_count, nf.format(summary.steps))
        rv.setTextColor(R.id.step_count, palette.primaryText)
        rv.setTextViewText(
            R.id.step_meta,
            if (summary.hasPermission) "${String.format(Locale.US, "%.1f", summary.distanceKm)} km · ${summary.caloriesKcal} kcal"
            else "Grant Activity Access"
        )
        rv.setTextColor(R.id.step_meta, palette.secondaryText)
        rv.setTextViewText(R.id.step_source, summary.sourceLabel)
        rv.setTextColor(R.id.step_source, palette.tertiaryText)

        // Hide 7-day bar strip until real multi-day step history is persisted locally (no fabricated values).
        rv.setViewVisibility(R.id.step_bars, View.GONE)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            if (summary.hasPermission) actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_STEPS, appWidgetId)
            else configPendingIntent(context, appWidgetId)
        )
        return rv
    }
}
