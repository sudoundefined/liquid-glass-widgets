package com.liquidglass.widgets.core.data

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Non-exported callback receiver invoked by Android launchers when the user
 * confirms pinning a widget via AppWidgetManager.requestPinAppWidget().
 */
class WidgetPinReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_WIDGET_PINNED = "com.liquidglass.widgets.ACTION_WIDGET_PINNED"
        const val EXTRA_WIDGET_CATALOG_ID = "extra_widget_catalog_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_PINNED) return
        val pending = goAsync()
        val catalogId = intent.getStringExtra(EXTRA_WIDGET_CATALOG_ID)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val actualIds = WidgetRegistry.catalog
                    .filter { mgr.getAppWidgetIds(ComponentName(context, it.providerClass)).isNotEmpty() }
                    .map { it.id }
                    .toMutableSet()
                if (!catalogId.isNullOrBlank()) {
                    val entry = WidgetRegistry.resolveByIdOrAlias(catalogId)
                    if (entry != null && mgr.getAppWidgetIds(ComponentName(context, entry.providerClass)).isNotEmpty()) {
                        actualIds.add(entry.id)
                    }
                }
                val prefs = GlassPreferencesRepository(context.applicationContext)
                val current = prefs.getUiPrefs()
                if (actualIds != current.addedWidgetIds) {
                    prefs.saveUiPrefs(current.copy(addedWidgetIds = actualIds))
                }
            } finally {
                pending.finish()
            }
        }
    }
}
