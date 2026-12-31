package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import java.io.Serializable

/** Only fields edited by setup. Keep IDs, favourites and unrelated preferences from the latest read. */
data class OnboardingChoices(
    val material: GlassMaterial? = null,
    val opacity: Float? = null
) : Serializable {
    fun glass(base: GlassStyleConfig): GlassStyleConfig {
        if (material == null && opacity == null) return base
        return base.copy(
            glassMaterial = material ?: base.glassMaterial,
            preset = material?.toLegacyPreset() ?: base.preset,
            opacity = opacity?.coerceIn(0.10f, 0.85f) ?: base.opacity
        )
    }

    fun ui(base: StudioUiPrefs, finish: Boolean = false) =
        base.copy(onboardingDone = base.onboardingDone || finish)
}
