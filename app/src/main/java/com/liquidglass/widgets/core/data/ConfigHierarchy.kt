package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.SurfaceFinish

/**
 * Explicit 4-tier configuration inheritance model (Phase 2):
 * 1. Widget instance override
 * 2. Widget-type default
 * 3. Active global theme
 * 4. Application default
 */
enum class ConfigSourceTier(val label: String) {
    INSTANCE_OVERRIDE("Instance override"),
    WIDGET_TYPE_DEFAULT("Type default"),
    GLOBAL_THEME("Global theme"),
    APP_DEFAULT("App default")
}

data class ResolvedGlassStyle(
    val config: GlassStyleConfig,
    val sourceTier: ConfigSourceTier,
    val hasInstanceCustomization: Boolean
)

object ConfigHierarchyResolver {

    val APP_DEFAULT: GlassStyleConfig = GlassStyleConfig()

    fun resolve(
        instanceOverride: WidgetConfigOverride?,
        typeDefault: WidgetConfigOverride? = null,
        globalTheme: GlassStyleConfig?,
        appDefault: GlassStyleConfig = APP_DEFAULT
    ): ResolvedGlassStyle {
        val base = globalTheme ?: appDefault
        val tierAfterBase = if (globalTheme != null) ConfigSourceTier.GLOBAL_THEME else ConfigSourceTier.APP_DEFAULT

        val afterType = applyOverride(base, typeDefault)
        val tierAfterType = if (hasVisualOverride(typeDefault)) ConfigSourceTier.WIDGET_TYPE_DEFAULT else tierAfterBase

        val finalCfg = applyOverride(afterType, instanceOverride)
        val hasInstance = hasVisualOverride(instanceOverride)
        val finalTier = if (hasInstance) ConfigSourceTier.INSTANCE_OVERRIDE else tierAfterType

        return ResolvedGlassStyle(
            config = finalCfg,
            sourceTier = finalTier,
            hasInstanceCustomization = hasInstance || hasContentOverride(instanceOverride)
        )
    }

    fun hasVisualOverride(o: WidgetConfigOverride?): Boolean {
        if (o == null) return false
        return o.visualConfig != null || o.preset != null || o.finish != null || o.opacityPct != null ||
            o.blurDp != null || o.cornerRadiusDp != null ||
            o.smartContrastOverride != null || o.highContrastOverride != null
    }

    fun hasContentOverride(o: WidgetConfigOverride?): Boolean {
        if (o == null) return false
        return !o.customLabel.isNullOrBlank() ||
            !o.instanceCityName.isNullOrBlank() ||
            !o.customTemplateId.isNullOrBlank() ||
            o.countdownId != null ||
            o.photoUris.isNotEmpty() ||
            o.flipModeOverride != null ||
            o.textScalePct != 100
    }

    private fun applyOverride(base: GlassStyleConfig, override: WidgetConfigOverride?): GlassStyleConfig {
        if (override == null) return base
        val inherited = override.visualConfig ?: base
        val preset = override.preset ?: inherited.preset
        val material: GlassMaterial = override.preset?.toGlassMaterial() ?: inherited.glassMaterial
        val finish: SurfaceFinish = override.finish ?: inherited.finish
        return inherited.copy(
            preset = preset,
            glassMaterial = material,
            finish = finish,
            opacity = override.opacityPct?.let { (it / 100f).coerceIn(0.10f, 0.85f) } ?: inherited.opacity,
            blurRadiusPx = override.blurDp?.coerceIn(0, 40)?.toFloat() ?: inherited.blurRadiusPx,
            cornerRadiusDp = override.cornerRadiusDp?.coerceIn(12, 36)?.toFloat() ?: inherited.cornerRadiusDp,
            smartContrastEnabled = override.smartContrastOverride ?: inherited.smartContrastEnabled,
            highContrastGlass = override.highContrastOverride ?: inherited.highContrastGlass
        )
    }
}
