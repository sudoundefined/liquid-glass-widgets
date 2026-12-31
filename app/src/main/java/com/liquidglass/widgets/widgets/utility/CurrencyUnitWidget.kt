package com.liquidglass.widgets.widgets.utility

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.CurrencyRepository
import com.liquidglass.widgets.core.data.DataState
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.UnitConversionMode
import com.liquidglass.widgets.core.util.UnitConverter
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.util.Locale

class CurrencyUnitWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_currency_unit)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val ov = prefs.getWidgetOverride(appWidgetId)
        val units = prefs.getUnitsConfig()

        if (ov.converterMode == UnitConversionMode.CURRENCY) {
            val snap = CurrencyRepository(prefs).getRate(units.baseCurrency, units.targetCurrency, forceRefresh = false)
            val rate = snap.rate
            val st = snap.status()
            val badge = when (st.state) {
                DataState.FRESH -> snap.source.ifBlank { "Live" }
                DataState.STALE -> "${snap.source.ifBlank { "Cached" }} · Stale"
                else -> st.shortBadge
            }
            rv.setTextViewText(R.id.cu_mode, "Currency")
            rv.setTextViewText(R.id.cu_source, snap.base)
            rv.setTextViewText(R.id.cu_target, snap.target)
            rv.setTextViewText(R.id.cu_from, String.format(Locale.US, "%,.0f", snap.amount))
            if (snap.hasData && rate != null) {
                val converted = snap.amount * rate
                rv.setTextViewText(R.id.cu_to, String.format(Locale.US, "%,.2f", converted))
                rv.setTextViewText(R.id.cu_meta, String.format(Locale.US, "1 %s = %.4f %s · %s", snap.base, rate, snap.target, badge))
            } else {
                rv.setTextViewText(R.id.cu_to, "—")
                rv.setTextViewText(R.id.cu_meta, snap.lastError ?: "Rate unavailable · tap swap to retry")
            }
        } else {
            val sampleIn = when (ov.converterMode) {
                UnitConversionMode.TEMP -> 25.0
                UnitConversionMode.DISTANCE -> 10.0
                UnitConversionMode.WEIGHT -> 1.0
                UnitConversionMode.VOLUME -> 1.0
                UnitConversionMode.SPEED -> 100.0
                UnitConversionMode.CURRENCY -> 100.0
            }
            rv.setTextViewText(R.id.cu_source, ov.converterMode.fromUnit)
            rv.setTextViewText(R.id.cu_target, ov.converterMode.toUnit)
            val result = UnitConverter.convertValue(ov.converterMode, sampleIn)
            rv.setTextViewText(R.id.cu_mode, "${ov.converterMode.label} Converter")
            rv.setTextViewText(R.id.cu_from, String.format(Locale.US, "%.0f", sampleIn))
            rv.setTextViewText(R.id.cu_to, String.format(Locale.US, "%.2f", result))
            rv.setTextViewText(R.id.cu_meta, "Tap heading to cycle units")
        }

        rv.setTextColor(R.id.cu_mode, if (GalleryGlass.matches(config)) GalleryGlass.blue else palette.accentColor)
        rv.setTextColor(R.id.cu_source, palette.secondaryText)
        rv.setTextColor(R.id.cu_target, palette.secondaryText)
        rv.setTextColor(R.id.cu_from, palette.primaryText)
        rv.setTextColor(R.id.cu_to, palette.accentColor)
        rv.setTextColor(R.id.cu_meta, palette.tertiaryText)
        rv.setTextColor(R.id.cu_swap, palette.primaryText)

        rv.setOnClickPendingIntent(
            R.id.cu_mode,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_CONVERTER_MODE, appWidgetId, requestCodeOffset = 1)
        )
        rv.setOnClickPendingIntent(
            R.id.cu_swap,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_CURRENCY_SWAP, appWidgetId, requestCodeOffset = 2)
        )
        rv.setOnClickPendingIntent(R.id.widget_root, configPendingIntent(context, appWidgetId))
        return rv
    }
}
