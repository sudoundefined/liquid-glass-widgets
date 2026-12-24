package com.liquidglass.widgets.widgets.health

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class DailyQuotesWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_daily_quotes)
        applyGlassBackground(context, rv, widthDp, heightDp, config, cornerOverrideDp = 25f)

        val quote = prefs.getCurrentQuote()
        applyHeaderStyle(rv, R.id.dq_header, "Daily quote", palette)
        rv.setTextViewText(R.id.dq_text, quote.text)
        rv.setTextColor(R.id.dq_text, palette.primaryText)
        rv.setTextViewText(R.id.dq_author, "— ${quote.author}")
        rv.setTextColor(R.id.dq_author, palette.secondaryText)
        rv.setTextColor(R.id.dq_shuffle, palette.accentColor)

        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_QUOTE_SHUFFLE, appWidgetId)
        )
        return rv
    }
}
