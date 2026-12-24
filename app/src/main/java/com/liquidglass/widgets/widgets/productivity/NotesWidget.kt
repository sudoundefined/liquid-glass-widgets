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

        val notes = prefs.getNotes().ifEmpty { listOf("Add a note in Studio") }
        val idx = Math.floorMod(prefs.getNoteIndex(), notes.size)
        rv.setTextViewText(R.id.note_kicker, "GLASS NOTE ${idx + 1}/${notes.size}")
        rv.setTextColor(R.id.note_kicker, palette.accentColor)
        rv.setTextViewText(R.id.note_body, notes[idx])
        rv.setTextColor(R.id.note_body, palette.primaryText)
        rv.setTextColor(R.id.note_hint, palette.tertiaryText)
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_NOTE_NEXT, appWidgetId, requestCodeOffset = 1)
        )
        return rv
    }
}
