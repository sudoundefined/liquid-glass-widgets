package com.liquidglass.widgets.widgets.system

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider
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
        val rv = RemoteViews(context.packageName, R.layout.widget_quick_toggles)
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

        fun styleTile(id: Int, label: String, active: Boolean) {
            rv.setTextViewText(id, label)
            rv.setTextColor(id, if (active) palette.accentColor else palette.primaryText)
        }

        styleTile(R.id.qt_torch, if (torchOn) "✦\nTorch ON" else "✧\nTorch", torchOn)
        styleTile(R.id.qt_dnd, if (dndOn) "☾\nDND ON" else "☾\nDND", dndOn)
        styleTile(R.id.qt_ringer, "♪\n$ringerLabel", ringerLabel != "Ring")
        styleTile(R.id.qt_rotate, if (rotateOn) "↻\nRotate ON" else "↻\nLocked", rotateOn)
        styleTile(R.id.qt_internet, "⇅\nInternet", false)
        styleTile(R.id.qt_bt, "◈\nBluetooth", false)

        rv.setOnClickPendingIntent(R.id.qt_torch, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_TORCH, appWidgetId, requestCodeOffset = 1))
        rv.setOnClickPendingIntent(R.id.qt_dnd, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_DND, appWidgetId, requestCodeOffset = 2))
        rv.setOnClickPendingIntent(R.id.qt_ringer, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_RINGER, appWidgetId, requestCodeOffset = 3))
        rv.setOnClickPendingIntent(R.id.qt_rotate, actionPendingIntent(context, WidgetActionReceiver.ACTION_TOGGLE_ROTATE, appWidgetId, requestCodeOffset = 4))
        rv.setOnClickPendingIntent(R.id.qt_internet, launchIntentPending(context, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY), appWidgetId * 100 + 5))
        rv.setOnClickPendingIntent(R.id.qt_bt, launchIntentPending(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), appWidgetId * 100 + 6))
        return rv
    }
}
