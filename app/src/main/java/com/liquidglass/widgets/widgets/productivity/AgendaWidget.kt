package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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

        val day = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        rv.setTextViewText(R.id.ag_header, "AGENDA · ${day.uppercase(Locale.getDefault())}")
        rv.setTextColor(R.id.ag_header, palette.accentColor)
        rv.setTextViewText(R.id.ag_ev1, "Open Calendar for today's events")
        rv.setTextColor(R.id.ag_ev1, palette.primaryText)
        rv.setTextViewText(R.id.ag_ev2, "Zero-permission mode · no calendar read")
        rv.setTextColor(R.id.ag_ev2, palette.secondaryText)
        rv.setTextViewText(R.id.ag_ev3, "Tap card to launch Calendar app")
        rv.setTextColor(R.id.ag_ev3, palette.tertiaryText)

        val cal = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).takeIf {
            it.resolveActivity(context.packageManager) != null
        } ?: Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI)
        rv.setOnClickPendingIntent(R.id.widget_root, launchIntentPending(context, cal, appWidgetId * 10 + 1))
        return rv
    }
}
