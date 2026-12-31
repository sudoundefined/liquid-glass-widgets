package com.liquidglass.widgets.widgets.health

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import kotlin.math.max

class CountdownWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_countdown)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val events = prefs.getCountdowns()
        val ov = prefs.getWidgetOverride(appWidgetId)
        val ev = events.firstOrNull { it.id == ov.countdownId } ?: events.first()

        val now = System.currentTimeMillis()
        val remainMs = max(0L, ev.targetEpochMs - now)
        val days = remainMs / 86_400_000L
        val hours = (remainMs % 86_400_000L) / 3_600_000L
        val span = (ev.targetEpochMs - ev.startEpochMs).coerceAtLeast(1L)
        val progress = ((now - ev.startEpochMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)

        val tint = if (GalleryGlass.matches(config)) GalleryGlass.rose else palette.accentColor
        rv.setTextViewText(R.id.cd_title, ev.title)
        rv.setTextColor(R.id.cd_title, tint)
        rv.setTextViewText(R.id.cd_days, "$days")
        rv.setTextColor(R.id.cd_days, palette.primaryText)
        rv.setTextViewText(R.id.cd_sub, if (remainMs == 0L) "Today!" else "days · ${hours}h left")
        rv.setTextColor(R.id.cd_sub, palette.tertiaryText)
        rv.setImageViewBitmap(
            R.id.cd_bar,
            CanvasGaugeRenderer.renderHorizontalBar(240, 14, progress, tint, tint, palette)
        )
        rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
        return rv
    }
}
