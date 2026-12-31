package com.liquidglass.widgets.widgets.system

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.glass.CanvasGaugeRenderer
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class BatteryRingsWidget : BaseGlassWidgetProvider() {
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
        val rv = RemoteViews(context.packageName, R.layout.widget_battery_rings)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val devices = SystemStatsProvider(context, prefs).getAllBatteryAccessories()
        val status = context.getString(devices.first().power.label)
        val ringIds = listOf(R.id.bat_ring_1, R.id.bat_ring_2, R.id.bat_ring_3, R.id.bat_ring_4)
        val labelIds = listOf(R.id.bat_lbl_1, R.id.bat_lbl_2, R.id.bat_lbl_3, R.id.bat_lbl_4)
        val slotIds = listOf(R.id.bat_slot_1, R.id.bat_slot_2, R.id.bat_slot_3, R.id.bat_slot_4)

        val maxShown = if (isWide) 4 else 2
        for (i in 0 until 4) {
            val d = devices.getOrNull(i)
            if (d != null && i < maxShown) {
                rv.setViewVisibility(slotIds[i], View.VISIBLE)
                val pct = d.levelPct
                if (d.isAvailable && pct != null) {
                    val tint = when {
                        pct <= 20 && !d.isCharging -> Color.parseColor("#EF8A9E")
                        !GalleryGlass.matches(config) -> if (i == 0) palette.accentColor else palette.accentSecondary
                        i == 1 -> GalleryGlass.blue
                        i == 2 -> GalleryGlass.lilac
                        i == 3 -> GalleryGlass.gold
                        else -> GalleryGlass.mint
                    }
                    rv.setImageViewBitmap(
                        ringIds[i],
                        CanvasGaugeRenderer.renderRing(
                            148, pct / 100f, "$pct%", "",
                            tint, tint, palette
                        )
                    )
                    val description = when {
                        d.isCharging -> context.getString(R.string.widget_ui_battery_charging, d.name, pct)
                        d.isPhone -> context.getString(R.string.power_description, pct, status)
                        else -> context.getString(R.string.widget_ui_battery_percent, d.name, pct)
                    }
                    rv.setContentDescription(ringIds[i], description)
                    rv.setTextViewText(labelIds[i], d.name)
                } else {
                    rv.setImageViewBitmap(
                        ringIds[i],
                        CanvasGaugeRenderer.renderRing(
                            148, 0f, "—", "",
                            palette.trackColor, palette.trackColor, palette
                        )
                    )
                    rv.setContentDescription(ringIds[i], if (d.isPhone) context.getString(R.string.power_missing, status)
                        else context.getString(R.string.widget_ui_battery_unavailable, d.name))
                    rv.setTextViewText(labelIds[i], "${d.name} · —")
                }
                rv.setTextColor(labelIds[i], palette.secondaryText)
            } else {
                rv.setViewVisibility(slotIds[i], View.GONE)
            }
        }

        rv.setTextViewText(R.id.bat_header, status)
        rv.setTextColor(R.id.bat_header, palette.accentColor)
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_SYSTEM, appWidgetId)
        )
        return rv
    }
}
