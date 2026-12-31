package com.liquidglass.widgets.widgets.system

import android.content.Context
import android.content.Intent
import android.provider.Settings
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

class StorageGaugeWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_storage_gauge)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val stats = SystemStatsProvider(context, prefs).getStorageStats()
        val tint = if (GalleryGlass.matches(config)) GalleryGlass.blue else palette.accentColor
        if (stats.isAvailable) {
            val pct = (stats.usedFraction * 100f).toInt()
            rv.setContentDescription(R.id.st_ring, context.getString(R.string.widget_ui_storage_percent, pct))
            rv.setImageViewBitmap(
                R.id.st_ring,
                CanvasGaugeRenderer.renderRing(
                    172, stats.usedFraction, "$pct%", "",
                    tint, tint, palette
                )
            )
            rv.setTextViewText(R.id.st_detail, "${UnitConverter.formatCompactBytes(stats.freeBytes)} free")
        } else {
            rv.setImageViewBitmap(
                R.id.st_ring,
                CanvasGaugeRenderer.renderRing(
                    172, 0f, "—", "",
                    palette.trackColor, palette.trackColor, palette
                )
            )
            rv.setContentDescription(R.id.st_ring, context.getString(R.string.widget_ui_storage_unavailable))
            rv.setTextViewText(R.id.st_detail, "Unavailable")
        }
        applyHeaderStyle(rv, R.id.st_title, "Storage", palette)
        rv.setTextColor(R.id.st_title, tint)
        rv.setTextColor(R.id.st_detail, palette.secondaryText)
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            launchIntentPending(context, Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), appWidgetId)
        )
        return rv
    }
}
