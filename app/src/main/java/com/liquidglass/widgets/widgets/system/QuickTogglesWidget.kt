package com.liquidglass.widgets.widgets.system

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver

class QuickTogglesWidget : BaseGlassWidgetProvider() {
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
        val compact = widthDp < 308f || heightDp < 94f || context.resources.configuration.fontScale > 1.15f
        val layout = if (compact) R.layout.widget_quick_toggles_compact else R.layout.widget_quick_toggles
        val rv = RemoteViews(context.packageName, layout)
        applyGlassBackground(context, rv, widthDp, heightDp, config)

        val sys = SystemStatsProvider(context, prefs)
        val torchOn = prefs.isTorchOn()
        val dndOn = sys.isDndEnabled()
        val rotateOn = sys.isAutoRotateEnabled()
        val ringerLabel = when (sys.getRingerMode()) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Ring"
        }

        if (!compact) rv.setTextColor(R.id.qt_title, palette.accentColor)
        fun styleTile(id: Int, iconId: Int, labelId: Int, symbol: String, label: String, active: Boolean) {
            val spoken = if (active) context.getString(R.string.widget_ui_enabled_tile, label) else label
            rv.setContentDescription(id, spoken)
            if (compact) {
                rv.setTextViewText(id, if (heightDp < 88f || context.resources.configuration.fontScale > 1.3f) spoken else "$symbol\n$spoken")
                rv.setTextColor(id, if (active) palette.accentColor else palette.primaryText)
                return
            }
            val highlighted = active && GalleryGlass.matches(config)
            rv.setInt(iconId, "setBackgroundResource", if (highlighted) R.drawable.bg_gallery_action else R.drawable.bg_glass_pill)
            rv.setTextViewText(iconId, symbol)
            rv.setTextColor(iconId, when {
                highlighted -> GalleryGlass.ink
                active -> palette.accentColor
                else -> palette.primaryText
            })
            rv.setTextViewText(labelId, label)
            rv.setTextColor(labelId, palette.primaryText)
        }

        styleTile(R.id.qt_torch, R.id.qt_torch_icon, R.id.qt_torch_label, "✦", "Torch", torchOn)
        styleTile(R.id.qt_dnd, R.id.qt_dnd_icon, R.id.qt_dnd_label, "☾", "DND", dndOn)
        styleTile(R.id.qt_ringer, R.id.qt_ringer_icon, R.id.qt_ringer_label, "♪", ringerLabel, ringerLabel != "Ring")
        styleTile(R.id.qt_rotate, R.id.qt_rotate_icon, R.id.qt_rotate_label, "↻", if (rotateOn) "Rotate" else "Locked", rotateOn)
        styleTile(R.id.qt_internet, R.id.qt_internet_icon, R.id.qt_internet_label, "⇅", "Internet", false)
        styleTile(R.id.qt_bt, R.id.qt_bt_icon, R.id.qt_bt_label, "BT", "Bluetooth", false)

        rv.setOnClickPendingIntent(R.id.qt_torch, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_TORCH, appWidgetId, requestCodeOffset = 1))
        rv.setOnClickPendingIntent(R.id.qt_dnd, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_DND, appWidgetId, requestCodeOffset = 2))
        rv.setOnClickPendingIntent(R.id.qt_ringer, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_RINGER, appWidgetId, requestCodeOffset = 3))
        rv.setOnClickPendingIntent(R.id.qt_rotate, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_ROTATE, appWidgetId, requestCodeOffset = 4))
        rv.setOnClickPendingIntent(R.id.qt_internet, launchIntentPending(context, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY), appWidgetId * 100 + 5))
        rv.setOnClickPendingIntent(R.id.qt_bt, launchIntentPending(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), appWidgetId * 100 + 6))
        return rv
    }
}
