package com.liquidglass.widgets.widgets.health

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class WaterHabitWidget : BaseGlassWidgetProvider() {
    override fun supportsWideVariant(): Boolean = true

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
        val rv = RemoteViews(context.packageName, R.layout.widget_water_habit)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val state = prefs.getHydrationState()
        val frac = (state.consumedMl.toFloat() / state.goalMl.coerceAtLeast(500).toFloat()).coerceIn(0f, 1f)
        val tint = if (GalleryGlass.matches(config)) GalleryGlass.blue else palette.accentColor
        rv.setImageViewBitmap(R.id.wh_progress, CanvasGaugeRenderer.renderHorizontalBar(300, 14, frac, tint, tint, palette))
        val format = java.text.NumberFormat.getIntegerInstance()
        val amount = format.format(state.consumedMl)
        val goal = format.format(state.goalMl)
        rv.setTextColor(R.id.wh_header, palette.accentColor)
        rv.setTextViewText(R.id.wh_amount, "$amount ml")
        rv.setContentDescription(R.id.wh_amount, context.getString(R.string.widget_ui_hydration_progress, amount, goal))
        rv.setTextColor(R.id.wh_amount, palette.primaryText)
        rv.setTextViewText(R.id.wh_habit, if (state.habitDoneToday) "✓ ${state.habitTitle}" else "○ ${state.habitTitle}")
        rv.setContentDescription(
            R.id.wh_habit,
            context.getString(if (state.habitDoneToday) R.string.widget_ui_water_habit_done else R.string.widget_ui_water_habit_pending, state.habitTitle)
        )
        rv.setTextColor(R.id.wh_habit, if (state.habitDoneToday) Color.parseColor("#30D158") else palette.secondaryText)
        rv.setTextColor(R.id.wh_minus, palette.primaryText)
        rv.setTextColor(R.id.wh_plus, GalleryGlass.ink)

        rv.setOnClickPendingIntent(R.id.wh_minus, actionPendingIntent(context, WidgetActionReceiver.ACTION_WATER_SUB, appWidgetId, requestCodeOffset = 1))
        rv.setOnClickPendingIntent(R.id.wh_plus, actionPendingIntent(context, WidgetActionReceiver.ACTION_WATER_ADD, appWidgetId, requestCodeOffset = 2))
        rv.setOnClickPendingIntent(R.id.wh_habit, actionPendingIntent(context, WidgetActionReceiver.ACTION_HABIT_TOGGLE, appWidgetId, requestCodeOffset = 3))
        return rv
    }
}
