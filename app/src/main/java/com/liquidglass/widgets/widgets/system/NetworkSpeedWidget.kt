package com.liquidglass.widgets.widgets.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.NetworkBaseline
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.widgets.BaseGlassWidgetProvider
import com.liquidglass.widgets.widgets.WidgetActionReceiver
import java.util.Locale

/**
 * Active network transport & real TrafficStats session transfer delta (zero mock readings).
 */
class NetworkSpeedWidget : BaseGlassWidgetProvider() {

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
        val rv = RemoteViews(context.packageName, R.layout.widget_network_speed)
        applyGlassBackground(context, rv, widthDp, heightDp, config, resolvedPalette = palette)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val nc = cm?.getNetworkCapabilities(cm.activeNetwork)
        val netType = when {
            nc == null -> "Offline"
            nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Online"
        }

        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val labelText = if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) {
            "Transfer stats unavailable"
        } else {
            val base = prefs.getNetworkBaseline()
            if (base.rxBytes < 0L || base.txBytes < 0L || rx < base.rxBytes || tx < base.txBytes) {
                prefs.saveNetworkBaseline(NetworkBaseline(rx, tx, System.currentTimeMillis()))
                "Baseline set · Tap again"
            } else {
                val delta = (rx - base.rxBytes) + (tx - base.txBytes)
                "Since tap: ${formatBytes(delta)}"
            }
        }

        applyHeaderStyle(rv, R.id.net_header, context.getString(R.string.widget_ui_network), palette)
        rv.setTextViewText(R.id.net_transport, netType)
        rv.setTextColor(R.id.net_transport, palette.primaryText)
        val isWifi = netType == "Wi-Fi"
        rv.setImageViewResource(R.id.net_icon, when {
            isWifi -> R.drawable.ic_widget_wifi
            netType == "Offline" -> R.drawable.ic_widget_offline
            else -> R.drawable.ic_widget_network
        })
        rv.setInt(R.id.net_icon, "setColorFilter", if (netType == "Offline") palette.secondaryText else palette.accentColor)
        rv.setTextViewText(R.id.net_label, labelText)
        rv.setTextColor(R.id.net_label, palette.secondaryText)
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            actionPendingIntent(context, WidgetActionReceiver.ACTION_REFRESH_NETWORK, appWidgetId, requestCodeOffset = 1)
        )
        return rv
    }

    private fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", safe / (1024.0 * 1024.0 * 1024.0))
            safe >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }
}
