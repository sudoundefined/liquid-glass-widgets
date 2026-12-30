package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import java.io.Serializable

/** Only fields edited by setup. Keep IDs, favourites and unrelated preferences from the latest read. */
data class OnboardingChoices(
    val material: GlassMaterial? = null,
    val opacity: Float? = null,
    val theme: String? = null,
    val appearance: AppAppearance? = null,
    val dynamicColor: Boolean? = null
) : Serializable {
    fun glass(base: GlassStyleConfig): GlassStyleConfig {
        var result = base
        material?.let { result = result.copy(glassMaterial = it, preset = it.toLegacyPreset()) }
        opacity?.let { result = result.copy(opacity = it.coerceIn(0.10f, 0.85f)) }
        theme?.let {
            result = result.copy(
                proceduralWallpaperId = ProceduralWallpaperGenerator.findByKey(it).id,
                wallpaperUri = null, customMeshSpecId = null
            )
        }
        return result
    }

    fun ui(base: StudioUiPrefs, finish: Boolean = false) = base.copy(
        appearance = appearance ?: base.appearance,
        dynamicColor = dynamicColor ?: base.dynamicColor,
        appliedThemeKey = theme ?: base.appliedThemeKey,
        onboardingDone = base.onboardingDone || finish
    )
}
