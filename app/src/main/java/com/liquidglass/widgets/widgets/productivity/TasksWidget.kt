package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class TasksWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_tasks)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val ov = prefs.getWidgetOverride(appWidgetId)
        val tasks = prefs.getTasksForWidget(appWidgetId)
        val rowIds = listOf(R.id.tsk_1, R.id.tsk_2, R.id.tsk_3)
        var doneCount = 0
        if (tasks.isEmpty()) {
            rowIds.forEach { rv.setContentDescription(it, "") }
            rv.setTextViewText(R.id.tsk_1, context.getString(R.string.widget_ui_tasks_empty))
            rv.setTextColor(R.id.tsk_1, palette.tertiaryText)
            rv.setTextViewTextSize(R.id.tsk_1, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(11f, ov.textScalePct))
            rv.setOnClickPendingIntent(R.id.tsk_1, configPendingIntent(context, appWidgetId))
            rv.setTextViewText(R.id.tsk_2, "")
            rv.setTextViewText(R.id.tsk_3, "")
            rv.setTextViewText(R.id.tsk_header, context.getString(R.string.widget_ui_tasks_empty_header))
        } else {
            rowIds.forEachIndexed { idx, viewId ->
                val item = tasks.getOrNull(idx)
                if (item != null) {
                    if (item.done) doneCount++
                    rv.setTextViewText(viewId, "${if (item.done) "✓" else "○"}  ${item.title}")
                    rv.setContentDescription(viewId, context.getString(
                        if (item.done) R.string.widget_ui_task_done else R.string.widget_ui_task_pending, item.title))
                    rv.setTextColor(viewId, if (item.done) palette.accentColor else palette.primaryText)
                    rv.setTextViewTextSize(viewId, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(12f, ov.textScalePct))
                    rv.setOnClickPendingIntent(
                        viewId,
                        actionPendingIntent(
                            context,
                            WidgetActionReceiver.ACTION_TASK_TOGGLE,
                            appWidgetId,
                            extraKey = WidgetActionReceiver.EXTRA_ITEM_INDEX,
                            extraValue = idx.toString(),
                            requestCodeOffset = idx + 1
                        )
                    )
                } else {
                    rv.setTextViewText(viewId, "")
                    rv.setContentDescription(viewId, "")
                }
            }
            rv.setTextViewText(R.id.tsk_header, context.getString(R.string.widget_ui_tasks_progress, doneCount, tasks.take(3).size))
        }
        rv.setTextColor(R.id.tsk_header, palette.accentColor)
        rv.setTextViewTextSize(R.id.tsk_header, android.util.TypedValue.COMPLEX_UNIT_SP, scaledSp(11f, ov.textScalePct))
        rv.setOnClickPendingIntent(R.id.tsk_header, configPendingIntent(context, appWidgetId))
        return rv
    }
}
