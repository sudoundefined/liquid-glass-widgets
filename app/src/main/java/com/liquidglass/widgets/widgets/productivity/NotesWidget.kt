package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GalleryGlass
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
        val tint = if (GalleryGlass.matches(config)) GalleryGlass.gold else palette.accentColor
        val rv = RemoteViews(context.packageName, R.layout.widget_notes)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val ov = prefs.getWidgetOverride(appWidgetId)
        val notes = prefs.getNotesForWidget(appWidgetId)
        applyHeaderStyle(rv, R.id.note_kicker, context.getString(R.string.widget_ui_notes), palette)
        rv.setTextColor(R.id.note_kicker, tint)
        rv.setViewVisibility(R.id.note_hint, if (notes.size > 1) android.view.View.VISIBLE else android.view.View.GONE)
        if (notes.isEmpty()) {
            rv.setTextViewText(R.id.note_body, context.getString(R.string.widget_ui_empty_notes))
            rv.setTextColor(R.id.note_body, palette.tertiaryText)
            rv.setTextViewTextSize(R.id.note_body, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(12f, ov.textScalePct))
            rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
        } else {
            val idx = Math.floorMod(prefs.getNoteIndex(appWidgetId), notes.size)
            rv.setTextViewText(R.id.note_body, notes[idx])
            rv.setTextViewText(R.id.note_hint, context.getString(R.string.widget_ui_note_position, idx + 1, notes.size))
            rv.setTextColor(R.id.note_body, palette.primaryText)
            rv.setTextViewTextSize(R.id.note_body, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(16f, ov.textScalePct))
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                actionPendingIntent(context, WidgetActionReceiver.ACTION_NOTE_NEXT, appWidgetId, requestCodeOffset = 1)
            )
        }
        rv.setTextViewTextSize(R.id.note_kicker, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(11f, ov.textScalePct))
        rv.setTextColor(R.id.note_hint, palette.tertiaryText)
        rv.setOnClickPendingIntent(R.id.note_kicker, configPendingIntent(context, appWidgetId))
        return rv
    }
}
