package com.liquidglass.widgets.widgets.system

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class RamMonitorWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_ram_monitor)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val stats = SystemStatsProvider(context, prefs).getRamStats()
        val tint = if (GalleryGlass.matches(config)) GalleryGlass.lilac else palette.accentColor
        if (stats.isAvailable) {
            val pct = (stats.usedFraction * 100f).toInt()
            rv.setContentDescription(R.id.ram_ring, context.getString(R.string.widget_ui_memory_percent, pct))
            val start = if (pct >= 80) Color.parseColor("#FF453A") else tint
            val end = if (pct >= 80) Color.parseColor("#FF9F0A") else tint
            rv.setImageViewBitmap(
                R.id.ram_ring,
                CanvasGaugeRenderer.renderRing(172, stats.usedFraction, "$pct%", "", start, end, palette)
            )
            rv.setTextViewText(R.id.ram_detail, "${UnitConverter.formatCompactBytes(stats.availableBytes)} avail")
        } else {
            rv.setImageViewBitmap(
                R.id.ram_ring,
                CanvasGaugeRenderer.renderRing(172, 0f, "—", "", palette.trackColor, palette.trackColor, palette)
            )
            rv.setContentDescription(R.id.ram_ring, context.getString(R.string.widget_ui_memory_unavailable))
            rv.setTextViewText(R.id.ram_detail, "Unavailable")
        }
        applyHeaderStyle(rv, R.id.ram_title, "Memory", palette)
        rv.setTextColor(R.id.ram_title, tint)
        rv.setTextColor(R.id.ram_detail, palette.secondaryText)
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_SYSTEM, appWidgetId)
        )
        return rv
    }
}
