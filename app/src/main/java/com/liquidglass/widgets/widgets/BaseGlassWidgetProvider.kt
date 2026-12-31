package com.liquidglass.widgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GalleryGlass
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPalette
import com.liquidglass.widgets.core.glass.GlassPaletteResolver
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.LiquidGlassRenderer
import com.liquidglass.widgets.studio.WidgetConfigActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shared responsive size classes from the Liquid Glass Widget Design System.
 */
enum class WidgetSizeClass {
    COMPACT_SQUARE, // 2×2
    COMPACT_STRIP,  // 4×1
    EXPANDED_WIDE   // 4×2 / 4×4
}

/**
 * Shared base class for all Liquid Glass home-screen widgets.
 * Provides:
 * - Responsive SizeF RemoteViews mapping (2×2 square, 4×1 strip, 4×2 expanded)
 * - Wallpaper-adaptive & material-aware palette tokens
 * - Graceful XML drawable fallbacks when bitmap rendering is skipped (battery saver / OOM)
 * - IPC-safe click PendingIntents routed to WidgetActionReceiver or WidgetConfigActivity
 */
abstract class BaseGlassWidgetProvider : AppWidgetProvider() {

    companion object {
        /**
         * Pure JVM helper for mapping launcher dp bounds to a shared size class.
         */
        fun classifySize(widthDp: Float, heightDp: Float): WidgetSizeClass = when {
            widthDp >= 220f && heightDp < 105f -> WidgetSizeClass.COMPACT_STRIP
            widthDp >= 220f -> WidgetSizeClass.EXPANDED_WIDE
            else -> WidgetSizeClass.COMPACT_SQUARE
        }

        fun fallbackDrawableFor(config: GlassStyleConfig, palette: GlassPalette): Int = when {
            config.glassMaterial == GlassMaterial.SMOKED ||
                config.glassMaterial == GlassMaterial.OBSIDIAN ||
                config.preset == GlassPreset.SMOKED_DARK -> R.drawable.bg_glass_smoked
            config.glassMaterial == GlassMaterial.CLEAR ||
                config.glassMaterial == GlassMaterial.PEARL ||
                config.preset == GlassPreset.LIQUID_CLEAR ||
                !palette.isDark -> R.drawable.bg_glass_clear
            config.glassMaterial == GlassMaterial.FROSTED -> R.drawable.bg_glass_frosted
            else -> R.drawable.bg_glass_fallback
        }

        fun scaledSp(baseSp: Float, textScalePct: Int): Float =
            baseSp * (textScalePct.coerceIn(85, 120) / 100f)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        com.liquidglass.widgets.core.data.SyncWorkers.scheduleAll(context)
        if (javaClass in com.liquidglass.widgets.core.data.SyncWorkers.weatherProviders)
            com.liquidglass.widgets.core.data.SyncWorkers.enqueueOneTimeWeatherSync(context)
        if (javaClass in com.liquidglass.widgets.core.data.SyncWorkers.currencyProviders)
            com.liquidglass.widgets.core.data.SyncWorkers.enqueueOneTimeCurrencySync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        com.liquidglass.widgets.core.data.SyncWorkers.scheduleAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_RESTORED) {
            val oldIds = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS)
            val newIds = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
            if (oldIds != null && newIds != null && oldIds.size == newIds.size &&
                newIds.all { com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isOwnedWidget(context, it, javaClass) }) {
                onRestored(context, oldIds, newIds)
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                GlassPreferencesRepository(context).remapWidgetIds(oldWidgetIds, newWidgetIds)
                com.liquidglass.widgets.core.data.SyncWorkers.scheduleAllAsync(context)
                newWidgetIds.forEach { id -> updateSingle(context, AppWidgetManager.getInstance(context), id) }
            } finally { pending.finish() }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { id -> updateSingle(context, appWidgetManager, id) }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateSingle(context, appWidgetManager, appWidgetId)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = GlassPreferencesRepository(context)
                appWidgetIds.forEach {
                    prefs.deleteWidgetOverride(it)
                    com.liquidglass.widgets.core.data.SyncWorkers.cancelPomodoroCompletion(context, it)
                }
                com.liquidglass.widgets.core.data.SyncWorkers.scheduleAllAsync(context)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun updateSingle(context: Context, mgr: AppWidgetManager, appWidgetId: Int) {
        if (!com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId, javaClass)) return
        val prefs = GlassPreferencesRepository(context)
        val typeId = widgetTypeId()
        val (config, activeMesh) = prefs.getRenderStyle(appWidgetId, typeId)
        val effectiveConfig = if (activeMesh != null) {
            config.copy(customMeshSignature = activeMesh.contentSignature())
        } else {
            config
        }
        val resolved = GlassPaletteResolver.resolve(context, effectiveConfig, meshSpec = activeMesh)
        val palette = if (GalleryGlass.matches(effectiveConfig)) GalleryGlass.palette(resolved) else resolved
        val options = mgr.getAppWidgetOptions(appWidgetId)

        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160).coerceAtLeast(110).toFloat()
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW.toInt()).coerceAtLeast(minW.toInt()).toFloat()
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110).coerceAtLeast(56).toFloat()
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH.toInt()).coerceAtLeast(minH.toInt()).toFloat()

        val primaryWide = minW >= 220f
        val primary = buildRemoteViews(context, appWidgetId, effectiveConfig, palette, prefs, minW, maxH, isWide = primaryWide)

        val rv = if (supportsWideVariant() || supportsStripVariant()) {
            val map = linkedMapOf<SizeF, RemoteViews>()
            map[SizeF(minW, maxH)] = primary

            if (supportsWideVariant() && maxW >= 220f && minW < 220f) {
                map[SizeF(maxW, maxOf(maxH, 120f))] = buildRemoteViews(
                    context, appWidgetId, effectiveConfig, palette, prefs, maxW, maxOf(maxH, 120f), isWide = true
                )
            }
            if (supportsStripVariant() && maxW >= 220f && minH < 105f) {
                map[SizeF(maxW, minH)] = buildRemoteViews(
                    context, appWidgetId, effectiveConfig, palette, prefs, maxW, minH, isWide = true
                )
            }
            if (map.size > 1) RemoteViews(map) else primary
        } else {
            primary
        }
        mgr.updateAppWidget(appWidgetId, rv)
        if (com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isValidId(appWidgetId)) {
            prefs.recordRenderSuccess(appWidgetId, System.currentTimeMillis())
        }
    }

    open fun widgetTypeId(): String? =
        com.liquidglass.widgets.core.data.WidgetRegistry.catalog.firstOrNull { it.providerClass == javaClass }?.id

    open fun supportsWideVariant(): Boolean = false
    open fun supportsStripVariant(): Boolean = false

    abstract suspend fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: GlassStyleConfig,
        palette: GlassPalette,
        prefs: GlassPreferencesRepository,
        widthDp: Float,
        heightDp: Float,
        isWide: Boolean
    ): RemoteViews

    protected fun sizeClassOf(widthDp: Float, heightDp: Float): WidgetSizeClass =
        classifySize(widthDp, heightDp)

    /**
     * Renders the optical Liquid Glass surface bitmap, gracefully falling back to
     * crisp XML optical border drawables if bitmap allocation fails (low memory / unsupported launcher effect).
     */
    protected suspend fun applyGlassBackground(
        context: Context,
        rv: RemoteViews,
        widthDp: Float,
        heightDp: Float,
        config: GlassStyleConfig,
        viewId: Int = R.id.glass_bg,
        splitCrease: Boolean = false,
        cornerOverrideDp: Float? = null,
        resolvedPalette: GlassPalette? = null,
        meshSpec: com.liquidglass.widgets.core.glass.MeshWallpaperSpec? = null
    ) {
        val activeMesh = meshSpec ?: if (!config.customMeshSpecId.isNullOrBlank()) {
            GlassPreferencesRepository(context).getMeshSpecById(config.customMeshSpecId)
        } else null
        val resolved = resolvedPalette ?: GlassPaletteResolver.resolve(context, config, meshSpec = activeMesh)
        val palette = if (resolvedPalette == null && GalleryGlass.matches(config)) GalleryGlass.palette(resolved) else resolved
        val bmp = LiquidGlassRenderer.renderCardOrNull(
            context = context,
            widthDp = widthDp,
            heightDp = heightDp,
            config = config,
            splitCrease = splitCrease,
            cornerRadiusOverrideDp = cornerOverrideDp,
            meshSpec = activeMesh,
            resolvedPalette = palette
        )
        if (bmp != null) {
            rv.setImageViewBitmap(viewId, bmp)
        } else {
            rv.setImageViewResource(viewId, fallbackDrawableFor(config, palette))
        }
    }

    protected fun applyHeaderStyle(rv: RemoteViews, labelId: Int, label: String, palette: GlassPalette) {
        rv.setTextViewText(labelId, label.uppercase())
        rv.setTextColor(labelId, palette.accentColor)
    }

    protected fun actionPendingIntent(
        context: Context,
        action: String,
        appWidgetId: Int,
        extraKey: String? = null,
        extraValue: String? = null,
        requestCodeOffset: Int = 0
    ): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            this.action = action
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            if (extraKey != null && extraValue != null) putExtra(extraKey, extraValue)
        }
        val extraHash = extraValue?.hashCode()?.and(0x3F) ?: 0
        val reqCode = appWidgetId * 4096 + (requestCodeOffset and 0x0F) * 256 + ((action.hashCode().and(0x3F)) xor (extraHash shl 1))
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    protected fun configPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 99,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    protected fun launchIntentPending(context: Context, intent: Intent, requestCode: Int): PendingIntent {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
