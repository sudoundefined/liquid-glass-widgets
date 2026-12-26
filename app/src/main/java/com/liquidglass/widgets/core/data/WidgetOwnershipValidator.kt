package com.liquidglass.widgets.core.data

import android.appwidget.AppWidgetManager
import android.content.Context

/**
 * Validates that an appWidgetId refers to an actual widget owned by Glasora
 * (and optionally a specific provider class) before reading, writing, or refreshing it.
 */
object WidgetOwnershipValidator {

    fun isValidId(appWidgetId: Int): Boolean = appWidgetId > AppWidgetManager.INVALID_APPWIDGET_ID

    fun isOwnedPackage(
        targetPackage: String?,
        ownerPackage: String
    ): Boolean = !targetPackage.isNullOrBlank() && targetPackage == ownerPackage

    fun isOwnedWidget(
        context: Context,
        appWidgetId: Int,
        expectedProviderClass: Class<*>? = null
    ): Boolean {
        if (!isValidId(appWidgetId)) return false
        val mgr = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return false
        val info = runCatching { mgr.getAppWidgetInfo(appWidgetId) }.getOrNull() ?: return false
        val provider = info.provider ?: return false
        if (!isOwnedPackage(provider.packageName, context.packageName)) return false
        if (expectedProviderClass != null && provider.className != expectedProviderClass.name) {
            return false
        }
        return true
    }

    fun ownedWidgetIds(context: Context): Set<Int> {
        val mgr = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return emptySet()
        return buildSet {
            WidgetRegistry.allProviderClasses.forEach { cls ->
                runCatching {
                    mgr.getAppWidgetIds(android.content.ComponentName(context, cls)).forEach { add(it) }
                }
            }
        }
    }
}
