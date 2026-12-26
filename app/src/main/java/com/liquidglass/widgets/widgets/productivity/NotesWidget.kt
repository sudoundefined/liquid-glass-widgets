package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class NotesWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_notes)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val ov = prefs.getWidgetOverride(appWidgetId)
        val notes = prefs.getNotesForWidget(appWidgetId)
        if (notes.isEmpty()) {
            rv.setTextViewText(R.id.note_kicker, "GLASS NOTE · EMPTY")
            rv.setTextColor(R.id.note_kicker, palette.accentColor)
            rv.setTextViewText(R.id.note_body, "No notes — tap header to add")
            rv.setTextColor(R.id.note_body, palette.tertiaryText)
            rv.setTextViewTextSize(R.id.note_body, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(12f, ov.textScalePct))
            rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
        } else {
            val idx = Math.floorMod(prefs.getNoteIndex(appWidgetId), notes.size)
            rv.setTextViewText(R.id.note_kicker, "GLASS NOTE ${idx + 1}/${notes.size}")
            rv.setTextColor(R.id.note_kicker, palette.accentColor)
            rv.setTextViewText(R.id.note_body, notes[idx])
            rv.setTextColor(R.id.note_body, palette.primaryText)
            rv.setTextViewTextSize(R.id.note_body, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(13f, ov.textScalePct))
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                actionPendingIntent(context, WidgetActionReceiver.ACTION_NOTE_NEXT, appWidgetId, requestCodeOffset = 1)
            )
        }
        rv.setTextViewTextSize(R.id.note_kicker, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(10f, ov.textScalePct))
        rv.setTextColor(R.id.note_hint, palette.tertiaryText)
        rv.setOnClickPendingIntent(R.id.note_kicker, configPendingIntent(context, appWidgetId))
        return rv
    }
}
