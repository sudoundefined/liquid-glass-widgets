package com.liquidglass.widgets.widgets.productivity

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.CurrencyFormatter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import kotlin.math.roundToInt

/**
 * Daily Expense Ring widget with parameterized currency symbol from UnitsConfig.baseCurrency.
 */
class ExpenseRingWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_expense_ring)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val units = prefs.getUnitsConfig()
        val code = units.baseCurrency
        val state = prefs.getExpenseState(code)
        val step = CurrencyFormatter.quickAddStep(code)
        val safeBudget = state.budget.coerceAtLeast(1)
        val frac = (state.spent.toFloat() / safeBudget.toFloat()).coerceIn(0f, 1f)
        val ringStart = if (frac >= 0.9f) Color.parseColor("#FF453A") else if (GalleryGlass.matches(config)) GalleryGlass.gold else palette.accentColor

        rv.setImageViewBitmap(
            R.id.exp_ring,
            CanvasGaugeRenderer.renderRing(
                sizePx = 180,
                progress = frac,
                centerLabel = "${(frac * 100f).roundToInt()}%",
                subLabel = "",
                accentStart = ringStart,
                accentEnd = ringStart,
                palette = palette
            )
        )
        rv.setTextViewText(R.id.exp_kicker, "DAILY EXPENSE · ${code.uppercase()}")
        rv.setTextColor(R.id.exp_kicker, ringStart)
        rv.setTextViewText(
            R.id.exp_amount,
            "${CurrencyFormatter.formatAmount(state.spent, code)} / ${CurrencyFormatter.formatAmount(safeBudget, code)}"
        )
        rv.setTextColor(R.id.exp_amount, palette.primaryText)
        rv.setTextViewText(R.id.exp_add, "+${CurrencyFormatter.formatAmount(step, code)}")
        rv.setTextColor(R.id.exp_add, palette.primaryText)
        rv.setTextColor(R.id.exp_reset, palette.secondaryText)

        rv.setOnClickPendingIntent(
            R.id.exp_add,
            actionPendingIntent(
                context,
                WidgetActionReceiver.ACTION_EXPENSE_ADD,
                appWidgetId,
                extraKey = WidgetActionReceiver.EXTRA_ITEM_INDEX,
                extraValue = step.toString(),
                requestCodeOffset = 1
            )
        )
        rv.setOnClickPendingIntent(
            R.id.exp_reset,
            actionPendingIntent(
                context,
                WidgetActionReceiver.ACTION_EXPENSE_RESET,
                appWidgetId,
                requestCodeOffset = 2
            )
        )
        return rv
    }
}
