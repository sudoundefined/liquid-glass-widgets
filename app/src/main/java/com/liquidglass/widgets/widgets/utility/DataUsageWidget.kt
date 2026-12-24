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
import com.liquidglass.widgets.widgets.WidgetSizeClass

class DataUsageWidget : BaseGlassWidgetProvider() {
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
        val sizeClass = sizeClassOf(widthDp, heightDp)
        val isStrip = sizeClass == WidgetSizeClass.COMPACT_STRIP
        val rv = RemoteViews(
            context.packageName,
            if (isStrip) R.layout.widget_data_usage_strip else R.layout.widget_data_usage
        )
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        val summary = SystemStatsProvider(context, prefs).getDataUsageSummary()
        applyHeaderStyle(rv, R.id.du_title, "Data usage", palette)
        rv.setTextViewText(R.id.du_badge, "Today")
        rv.setTextColor(R.id.du_badge, palette.accentColor)

        if (!summary.hasPermission) {
            rv.setTextViewText(R.id.du_total, "—")
            rv.setTextColor(R.id.du_total, palette.primaryText)
            rv.setTextViewText(R.id.du_wifi, "Grant Usage Access")
            rv.setTextColor(R.id.du_wifi, palette.accentColor)
            rv.setTextViewText(R.id.du_mobile, "Tap to open Settings")
            rv.setTextColor(R.id.du_mobile, palette.tertiaryText)
            if (!isStrip) {
                rv.setViewVisibility(R.id.du_spark, View.GONE)
                rv.setImageViewBitmap(
                    R.id.du_bar_wifi,
                    CanvasGaugeRenderer.renderHorizontalBar(240, 12, 0.08f, palette.accentColor, palette.accentSecondary, palette)
                )
                rv.setImageViewBitmap(
                    R.id.du_bar_mobile,
                    CanvasGaugeRenderer.renderHorizontalBar(240, 12, 0.08f, Color.parseColor("#FF9F0A"), Color.parseColor("#FF453A"), palette)
                )
            }
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                launchIntentPending(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), appWidgetId)
            )
            return rv
        }

        val todayTotal = summary.wifiTodayBytes + summary.mobileTodayBytes
        val totalMonth = (summary.wifiMonthBytes + summary.mobileMonthBytes).coerceAtLeast(1L)

        rv.setTextViewText(R.id.du_total, UnitConverter.formatCompactBytes(todayTotal))
        rv.setTextColor(R.id.du_total, palette.primaryText)

        rv.setTextViewText(
            R.id.du_wifi,
            "Wi-Fi · ${UnitConverter.formatCompactBytes(summary.wifiTodayBytes)} (${UnitConverter.formatCompactBytes(summary.wifiMonthBytes)} mo)"
        )
        rv.setTextColor(R.id.du_wifi, palette.secondaryText)

        rv.setTextViewText(
            R.id.du_mobile,
            "Mobile · ${UnitConverter.formatCompactBytes(summary.mobileTodayBytes)} (${UnitConverter.formatCompactBytes(summary.mobileMonthBytes)} mo)"
        )
        rv.setTextColor(R.id.du_mobile, palette.secondaryText)

        if (!isStrip) {
            // Hide historical sparkline until real multi-day traffic history is persisted (no fabricated values).
            rv.setViewVisibility(R.id.du_spark, View.GONE)
            rv.setImageViewBitmap(
                R.id.du_bar_wifi,
                CanvasGaugeRenderer.renderHorizontalBar(
                    240, 12, summary.wifiMonthBytes.toFloat() / totalMonth.toFloat(),
                    palette.accentColor, Color.parseColor("#5AC8FA"), palette
                )
            )
            rv.setImageViewBitmap(
                R.id.du_bar_mobile,
                CanvasGaugeRenderer.renderHorizontalBar(
                    240, 12, summary.mobileMonthBytes.toFloat() / totalMonth.toFloat(),
                    Color.parseColor("#FFD371"), Color.parseColor("#EF8A9E"), palette
                )
            )
        }

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            launchIntentPending(context, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY), appWidgetId)
        )
        return rv
    }
}
