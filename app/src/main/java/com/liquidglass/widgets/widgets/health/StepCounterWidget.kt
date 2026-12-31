package com.liquidglass.widgets.widgets.health

import android.content.Context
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
        val steps = if (summary.hasPermission) nf.format(summary.steps) else "—"
        val goal = context.getString(R.string.widget_ui_goal, nf.format(summary.goal))
        val detail = if (summary.hasPermission) {
            "${String.format(Locale.getDefault(), "%.1f", summary.distanceKm)} km · ${summary.caloriesKcal} kcal"
        } else summary.sourceLabel
        rv.setImageViewBitmap(R.id.step_ring, CanvasGaugeRenderer.renderRing(
            192, summary.progress, steps, "", palette.accentColor, palette.accentColor, palette
        ))
        rv.setContentDescription(R.id.step_ring, if (summary.hasPermission) "$steps steps, $pct%, $detail" else detail)
        rv.setTextViewText(R.id.step_meta, if (summary.hasPermission) goal else "Grant activity access")
        rv.setTextColor(R.id.step_meta, palette.secondaryText)
        val showDetail = heightDp >= 156f && summary.hasPermission
        rv.setViewVisibility(R.id.step_source, if (showDetail) View.VISIBLE else View.GONE)
        rv.setTextViewText(R.id.step_source, detail)
        rv.setTextColor(R.id.step_source, palette.tertiaryText)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            if (summary.hasPermission) actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_STEPS, appWidgetId)
            else configPendingIntent(context, appWidgetId)
        )
        return rv
    }
}
