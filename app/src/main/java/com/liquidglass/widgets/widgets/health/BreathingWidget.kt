package com.liquidglass.widgets.widgets.health

import android.content.Context
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

/**
 * Interactive 4-7-8 calm breathing cue widget (tap-driven, zero background animation battery cost).
 */
class BreathingWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_breathing)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val state = prefs.getBreathingState()
        val ph = Math.floorMod(state.phase, 3)
        val tint = if (GalleryGlass.matches(config)) GalleryGlass.mint else palette.accentColor
        val seconds = intArrayOf(4, 7, 8)[ph]
        val fracs = floatArrayOf(0.42f, 0.72f, 0.96f)

        rv.setImageViewBitmap(
            R.id.br_ring,
            CanvasGaugeRenderer.renderRing(
                sizePx = 160,
                progress = fracs[ph],
                centerLabel = "${seconds}s",
                subLabel = "",
                accentStart = tint,
                accentEnd = tint,
                palette = palette
            )
        )
        val accessiblePhase = listOf(
            R.string.widget_ui_breathing_inhale, R.string.widget_ui_breathing_hold, R.string.widget_ui_breathing_exhale
        )[ph]
        rv.setContentDescription(
            R.id.br_ring,
            context.resources.getQuantityString(
                R.plurals.widget_ui_breathing_phase, seconds, context.getString(accessiblePhase), seconds
            )
        )
        val cycleSuffix = if (state.completedCycles > 0) " · ${state.completedCycles} done" else " · Tap"
        rv.setTextViewText(R.id.br_title, context.getString(accessiblePhase) + cycleSuffix)
        applyHeaderStyle(rv, R.id.br_header, "Breathe", palette)
        rv.setTextColor(R.id.br_title, palette.secondaryText)
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_BREATH_NEXT, appWidgetId, requestCodeOffset = 1)
        )
        return rv
    }
}
