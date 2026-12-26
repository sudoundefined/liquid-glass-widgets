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
        const val EXTRA_CREATED_ELAPSED = "extra_created_elapsed"
        const val EXTRA_CUSTOM_TEMPLATE_ID = "extra_custom_template_id"
        const val PIN_TTL_MS = 10 * 60_000L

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
            if (existingIds == null || !WidgetOwnershipValidator.isValidId(explicitlyProvidedId)) return null
            return explicitlyProvidedId.takeIf { it !in existingIds && it in currentIds && isOwned(it) }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_PINNED) return
        val created = intent.getLongExtra(EXTRA_CREATED_ELAPSED, -1L)
        if (created < 0 || android.os.SystemClock.elapsedRealtime() - created !in 0..PIN_TTL_MS) return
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
                        val templateId = intent.getStringExtra(EXTRA_CUSTOM_TEMPLATE_ID)
                        if (entry.providerClass == com.liquidglass.widgets.widgets.custom.CustomBuilderWidget::class.java &&
                            templateId != null && prefs.getCustomTemplatesV2().any { it.id == templateId }) {
                            val target = resolveConfirmedNewWidgetId(existingIds, currentIds, explicitNewId) {
                                WidgetOwnershipValidator.isOwnedWidget(context, it, entry.providerClass)
                            }
                            if (target != null) {
                                prefs.updateWidgetOverride(target) { it.copy(customTemplateId = templateId) }
                                SyncWorkers.refreshSingleWidget(context, target, entry.providerClass)
                                SyncWorkers.enqueueOneTimeWeatherSync(context)
                            }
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
