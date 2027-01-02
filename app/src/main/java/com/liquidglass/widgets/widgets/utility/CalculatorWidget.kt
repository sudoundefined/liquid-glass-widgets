package com.liquidglass.widgets.widgets.utility

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.widgets.WidgetDensity
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class CalculatorWidget : BaseGlassWidgetProvider() {
    companion object {
        internal val keys = listOf(
            R.id.k_ac to "AC", R.id.k_sign to "±", R.id.k_pct to "%", R.id.k_div to "÷",
            R.id.k_7 to "7", R.id.k_8 to "8", R.id.k_9 to "9", R.id.k_mul to "×",
            R.id.k_4 to "4", R.id.k_5 to "5", R.id.k_6 to "6", R.id.k_sub to "−",
            R.id.k_1 to "1", R.id.k_2 to "2", R.id.k_3 to "3", R.id.k_add to "+",
            R.id.k_0 to "0", R.id.k_dot to ".", R.id.k_del to "⌫", R.id.k_eq to "="
        )
    }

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
        val rv = RemoteViews(context.packageName, R.layout.widget_calculator)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        WidgetDensity.calculator(rv, heightDp, context.resources.configuration.fontScale)
        val state = prefs.getCalculatorState()
        applyHeaderStyle(rv, R.id.calc_header, context.getString(R.string.widget_ui_calculator), palette)
        rv.setTextViewText(R.id.calc_expr, state.expression)
        rv.setTextColor(R.id.calc_expr, palette.tertiaryText)
        rv.setTextViewText(R.id.calc_display, state.display)
        rv.setTextColor(R.id.calc_display, palette.primaryText)

        val ops = setOf("AC", "±", "%", "÷", "×", "−", "+", "=")

        keys.forEachIndexed { idx, (viewId, symbol) ->
            rv.setTextViewText(viewId, symbol)
            rv.setTextColor(viewId, when {
                symbol == "=" -> GalleryGlass.ink
                symbol in ops -> palette.accentColor
                else -> palette.primaryText
            })
            rv.setOnClickPendingIntent(
                viewId,
                actionPendingIntent(
                    context = context,
                    action = WidgetActionReceiver.ACTION_CALC_KEY,
                    appWidgetId = appWidgetId,
                    extraKey = WidgetActionReceiver.EXTRA_CALC_KEY,
                    extraValue = symbol,
                    requestCodeOffset = idx + 1
                )
            )
        }
        return rv
    }
}
