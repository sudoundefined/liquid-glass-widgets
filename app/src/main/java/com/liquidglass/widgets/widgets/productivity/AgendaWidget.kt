package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider

class AgendaWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_agenda)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val tint = if (GalleryGlass.matches(config)) GalleryGlass.lilac else palette.accentColor
        rv.setTextColor(R.id.ag_header, tint)
        rv.setTextColor(R.id.ag_day, palette.primaryText)
        rv.setTextColor(R.id.ag_weekday, palette.primaryText)
        rv.setTextColor(R.id.ag_month, palette.secondaryText)
        rv.setTextColor(R.id.ag_link, tint)

        val cal = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).takeIf {
            it.resolveActivity(context.packageManager) != null
        } ?: Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI)
        rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, cal, appWidgetId * 10 + 1))
        return rv
    }
}
