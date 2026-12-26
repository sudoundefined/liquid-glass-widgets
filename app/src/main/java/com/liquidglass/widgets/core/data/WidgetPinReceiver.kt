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
 *
 * For Duplicate & pin requests, source configuration is ONLY cloned after confirming
 * a unique newly installed widget ID owned by the same provider. If the user cancels
 * the pin dialog, no callback fires and zero configuration is copied.
 */
class WidgetPinReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_WIDGET_PINNED = "com.liquidglass.widgets.ACTION_WIDGET_PINNED"
        const val EXTRA_WIDGET_CATALOG_ID = "extra_widget_catalog_id"
        const val EXTRA_SOURCE_WIDGET_ID = "extra_source_widget_id"
        const val EXTRA_EXISTING_WIDGET_IDS = "extra_existing_widget_ids"

        /**
         * Pure JVM helper selecting the single confirmed newly pinned widget ID.
         * Returns null on canceled, ambiguous, or foreign/invalid IDs.
         */
        fun resolveConfirmedNewWidgetId(
            existingIds: IntArray?,
            currentIds: IntArray,
            explicitlyProvidedId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
            isOwned: (Int) -> Boolean
        ): Int? {
            if (WidgetOwnershipValidator.isValidId(explicitlyProvidedId) && isOwned(explicitlyProvidedId)) {
                return explicitlyProvidedId
            }
            val prior = existingIds?.toSet().orEmpty()
            val added = currentIds.filter { it !in prior && WidgetOwnershipValidator.isValidId(it) && isOwned(it) }
            return if (added.size == 1) added.first() else null
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_PINNED) return
        val pending = goAsync()
        val catalogId = intent.getStringExtra(EXTRA_WIDGET_CATALOG_ID)
        val sourceWidgetId = intent.getIntExtra(EXTRA_SOURCE_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val existingIds = intent.getIntArrayExtra(EXTRA_EXISTING_WIDGET_IDS)
        val explicitNewId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val prefs = GlassPreferencesRepository(context.applicationContext)

                val actualIds = WidgetRegistry.catalog
                    .filter { mgr.getAppWidgetIds(ComponentName(context, it.providerClass)).isNotEmpty() }
                    .map { it.id }
                    .toMutableSet()

                if (!catalogId.isNullOrBlank()) {
                    val entry = WidgetRegistry.resolveByIdOrAlias(catalogId)
                    if (entry != null) {
                        val currentIds = mgr.getAppWidgetIds(ComponentName(context, entry.providerClass))
                        if (currentIds.isNotEmpty()) {
                            actualIds.add(entry.id)
                        }
                        if (WidgetOwnershipValidator.isValidId(sourceWidgetId) &&
                            WidgetOwnershipValidator.isOwnedWidget(context, sourceWidgetId, entry.providerClass)
                        ) {
                            val newId = resolveConfirmedNewWidgetId(
                                existingIds = existingIds,
                                currentIds = currentIds,
                                explicitlyProvidedId = explicitNewId,
                                isOwned = { candidate ->
                                    candidate != sourceWidgetId &&
                                        WidgetOwnershipValidator.isOwnedWidget(context, candidate, entry.providerClass)
                                }
                            )
                            if (newId != null) {
                                prefs.duplicateWidgetConfig(sourceWidgetId, newId)
                                SyncWorkers.refreshSingleWidget(context, newId, entry.providerClass)
                            }
                        }
                    }
                }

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
