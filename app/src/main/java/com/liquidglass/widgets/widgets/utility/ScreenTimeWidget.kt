package com.liquidglass.widgets.widgets.utility

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider

class ScreenTimeWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_screen_time)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val summary = SystemStatsProvider(context, prefs).getScreenTimeToday()
        applyHeaderStyle(rv, R.id.scr_title, "Screen time", palette)

        if (!summary.hasPermission) {
            rv.setImageViewBitmap(
                R.id.scr_ring,
                CanvasGaugeRenderer.renderRing(148, 0.0f, "!", "AUTH", palette.accentColor, palette.accentSecondary, palette, filledCore = true)
            )
            rv.setTextViewText(R.id.scr_total, "Tap to Allow")
            rv.setTextColor(R.id.scr_total, palette.accentColor)
            rv.setTextViewText(R.id.scr_app_1, "Grant Usage Access")
            rv.setTextColor(R.id.scr_app_1, palette.secondaryText)
            rv.setViewVisibility(R.id.scr_app_2, View.GONE)
            rv.setViewVisibility(R.id.scr_app_3, View.GONE)
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                launchIntentPending(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), appWidgetId)
            )
            return rv
        }

        val frac = (summary.totalMinutes.toFloat() / 360f).coerceIn(0f, 1f) // 6h goal ring
        rv.setImageViewBitmap(
            R.id.scr_ring,
            CanvasGaugeRenderer.renderRing(
                148, frac, "${summary.totalMinutes / 60}h", "${summary.totalMinutes % 60}m",
                Color.parseColor("#7863E4"), Color.parseColor("#EF8A9E"), palette, filledCore = true
            )
        )
        rv.setTextViewText(R.id.scr_total, UnitConverter.formatDurationMinutes(summary.totalMinutes))
        rv.setTextColor(R.id.scr_total, palette.primaryText)

        val appIds = listOf(R.id.scr_app_1, R.id.scr_app_2, R.id.scr_app_3)
        for (i in 0 until 3) {
            val app = summary.topApps.getOrNull(i)
            if (app != null) {
                rv.setViewVisibility(appIds[i], View.VISIBLE)
                rv.setTextViewText(appIds[i], "${app.appName} · ${UnitConverter.formatDurationMinutes(app.minutes)}")
                rv.setTextColor(appIds[i], palette.secondaryText)
            } else {
                rv.setViewVisibility(appIds[i], View.GONE)
            }
        }
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            launchIntentPending(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), appWidgetId)
        )
        return rv
    }
}
