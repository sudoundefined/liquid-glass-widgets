package com.liquidglass.widgets.core.glass

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import kotlinx.serialization.Serializable

/**
 * Legacy preset enum preserved for full backward compatibility with all
 * 22 widget providers, WidgetConfigOverride, and existing unit tests.
 */
@Serializable
enum class GlassPreset(val label: String, val subtitle: String) {
    ADAPTIVE_AUTO("Adaptive Auto", "Follows system light & dark theme"),
    LIQUID_CLEAR("Liquid Clear", "Airy translucent clear glass"),
    SMOKED_DARK("Smoked Dark", "Deep obsidian translucent glass"),
    MATERIAL_YOU_TINTED("Material You", "Tinted with your wallpaper accent");

    fun toGlassMaterial(): GlassMaterial = when (this) {
        ADAPTIVE_AUTO -> GlassMaterial.ADAPTIVE
        LIQUID_CLEAR -> GlassMaterial.CLEAR
        SMOKED_DARK -> GlassMaterial.SMOKED
        MATERIAL_YOU_TINTED -> GlassMaterial.FROSTED
    }
}

/**
 * Expanded 8-material system from the Material 3 Expressive Liquid Glass redesign.
 */
@Serializable
enum class GlassMaterial(val label: String, val subtitle: String) {
    ADAPTIVE("Adaptive", "Follows system light & dark appearance"),
    CLEAR("Clear", "Airy high-clarity translucent glass"),
    FROSTED("Frosted", "Balanced diffused frost surface"),
    SMOKED("Smoked", "Deep low-glare smoked glass"),
    CRYSTAL("Crystal", "Crisp edge-lit crystalline finish"),
    SATIN("Satin", "Soft matte specular diffusion"),
    OBSIDIAN("Obsidian", "Rich dark mineral glass surface"),
    PEARL("Pearl", "Luminous pearlescent light glass");

    fun toLegacyPreset(): GlassPreset = when (this) {
        ADAPTIVE -> GlassPreset.ADAPTIVE_AUTO
        CLEAR, PEARL, CRYSTAL -> GlassPreset.LIQUID_CLEAR
        SMOKED, OBSIDIAN -> GlassPreset.SMOKED_DARK
        FROSTED, SATIN -> GlassPreset.MATERIAL_YOU_TINTED
    }

    fun defaultOpacity(): Float = when (this) {
        ADAPTIVE -> 0.28f
        CLEAR -> 0.15f
        FROSTED -> 0.44f
        SMOKED -> 0.72f
        CRYSTAL -> 0.20f
        SATIN -> 0.38f
        OBSIDIAN -> 0.86f
        PEARL -> 0.55f
    }

    fun defaultBlurDp(): Int = when (this) {
        ADAPTIVE -> 24
        CLEAR -> 8
        FROSTED -> 28
        SMOKED -> 20
        CRYSTAL -> 12
        SATIN -> 16
        OBSIDIAN -> 12
        PEARL -> 26
    }

    fun defaultRimAlpha(): Float = when (this) {
        ADAPTIVE -> 0.44f
        CLEAR -> 0.58f
        FROSTED -> 0.46f
        SMOKED -> 0.25f
        CRYSTAL -> 0.76f
        SATIN -> 0.20f
        OBSIDIAN -> 0.29f
        PEARL -> 0.53f
    }

    companion object {
        fun fromLabel(label: String?): GlassMaterial =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true) }
                ?: ADAPTIVE
    }
}

@Serializable
enum class SurfaceFinish(val label: String) {
    CRYSTAL("Crystal"),
    FROSTED("Frosted"),
    SATIN("Satin"),
    OBSIDIAN("Obsidian");

    fun defaultSpecular(): Float = when (this) {
        CRYSTAL -> 0.75f
        FROSTED -> 0.35f
        SATIN -> 0.18f
        OBSIDIAN -> 0.25f
    }

    fun defaultGrain(): Float = when (this) {
        CRYSTAL -> 0.02f
        FROSTED -> 0.08f
        SATIN -> 0.04f
        OBSIDIAN -> 0.03f
    }

    companion object {
        fun fromLabel(label: String?): SurfaceFinish =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true) }
                ?: FROSTED
    }
}

enum class GlassAccent(val label: String, val hex: Long) {
    DYNAMIC("Dynamic", 0xFFB8F3DF),
    WALLPAPER_AUTO("Wallpaper auto", 0xFF72C8FF),
    MINT("Mint", 0xFFB8F3DF),
    BLUE("Blue", 0xFF0A84FF),
    CYAN("Cyan", 0xFF5AC8FA),
    INDIGO("Indigo", 0xFF7863E4);

    companion object {
        fun fromLabel(label: String?): GlassAccent =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: DYNAMIC
    }
}

@Serializable
data class NormalizedRect(
    val left: Float = 0.06f,
    val top: Float = 0.14f,
    val width: Float = 0.88f,
    val height: Float = 0.22f
) {
    fun clamped(): NormalizedRect {
        val w = width.coerceIn(0.05f, 1f)
        val h = height.coerceIn(0.05f, 1f)
        val l = left.coerceIn(0f, 1f - w)
        val t = top.coerceIn(0f, 1f - h)
        return NormalizedRect(l, t, w, h)
    }
}

@Serializable
data class GlassStyleConfig(
    val preset: GlassPreset = GlassPreset.ADAPTIVE_AUTO,
    val opacity: Float = 0.28f,
    val specularIntensity: Float = 0.85f,
    val cornerRadiusDp: Float = 24f,
    val blurRadiusPx: Float = 26f,
    val tintStrength: Float = 0.18f,
    val grainEnabled: Boolean = true,
    val wallpaperBlurEnabled: Boolean = false,
    val wallpaperUri: String? = null,
    val proceduralWallpaperId: String? = "midnight_glass",
    val cropRect: NormalizedRect = NormalizedRect(),
    // Extended redesign properties (defaults keep existing serialized prefs compatible)
    val glassMaterial: GlassMaterial = GlassMaterial.ADAPTIVE,
    val finish: SurfaceFinish = SurfaceFinish.FROSTED,
    val accentKey: String = "Dynamic",
    val autoDayNight: Boolean = false,
    // v1.3 Smart Contrast & custom mesh wallpaper support (backward-compatible defaults)
    val smartContrastEnabled: Boolean = true,
    val highContrastGlass: Boolean = false,
    val customMeshSpecId: String? = null,
    val customMeshSignature: String? = null
)

data class GlassPalette(
    val isDark: Boolean,
    val fillTop: Int,
    val fillMid: Int,
    val fillBottom: Int,
    val sheenColor: Int,
    val rimBright: Int,
    val rimSubtle: Int,
    val rimBottom: Int,
    val innerBevel: Int,
    val shadowColor: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val tertiaryText: Int,
    val accentColor: Int,
    val accentSecondary: Int,
    val trackColor: Int,
    val pillSurface: Int,
    val contrastScrimColor: Int = Color.TRANSPARENT,
    val contrastRatioPrimary: Double? = null,
    val contrastRatioSecondary: Double? = null,
    val contrastRatioAccent: Double? = null,
    val effectiveBgArgb: Int? = null
)

object GlassPaletteResolver {

    fun resolve(
        context: Context,
        config: GlassStyleConfig,
        meshSpec: MeshWallpaperSpec? = null
    ): GlassPalette {
        val systemDark = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val accent = resolveMaterialYouAccent(context, fallback = Color.parseColor("#B8F3DF"))
        val accentSecondary = resolveMaterialYouSecondary(context, fallback = Color.parseColor("#5AC8FA"))
        return resolveInternal(
            config = config,
            systemDark = systemDark,
            accent = accent,
            accentSecondary = accentSecondary,
            meshSpec = meshSpec
        )
    }

    /**
     * Pure JVM-safe palette builder for unit tests and preview rendering.
     */
    fun resolveInternal(
        config: GlassStyleConfig,
        systemDark: Boolean,
        accent: Int = Color.parseColor("#0A84FF"),
        accentSecondary: Int = Color.parseColor("#5AC8FA"),
        meshSpec: MeshWallpaperSpec? = null
    ): GlassPalette {
        val op = config.opacity.coerceIn(0.10f, 0.85f)
        val spec = config.specularIntensity.coerceIn(0f, 1f)
        val tint = config.tintStrength.coerceIn(0f, 0.6f)
        val safeMesh = meshSpec?.sanitized()

        val wallPreset = ProceduralWallpaperGenerator.findByKey(config.proceduralWallpaperId)
        val backdropIsLight = safeMesh?.isLight ?: wallPreset.isLight

        val effectiveDark = when {
            config.glassMaterial == GlassMaterial.SMOKED ||
                config.glassMaterial == GlassMaterial.OBSIDIAN -> true
            config.glassMaterial == GlassMaterial.CLEAR ||
                config.glassMaterial == GlassMaterial.PEARL -> false
            config.preset == GlassPreset.SMOKED_DARK -> true
            config.preset == GlassPreset.LIQUID_CLEAR -> false
            config.autoDayNight -> systemDark
            else -> {
                if (backdropIsLight && config.glassMaterial == GlassMaterial.ADAPTIVE) false else systemDark
            }
        }

        val resolvedAccent = when (config.accentKey) {
            "Mint" -> if (effectiveDark) Color.parseColor("#B8F3DF") else Color.parseColor("#156B5D")
            "Blue" -> Color.parseColor("#0A84FF")
            "Cyan" -> Color.parseColor("#5AC8FA")
            "Indigo" -> Color.parseColor("#7863E4")
            "Wallpaper auto" -> safeMesh?.nodes?.firstOrNull()?.colorArgb?.toInt() ?: wallPreset.orb1
            else -> accent
        }
        val resolvedSecondary = when (config.accentKey) {
            "Wallpaper auto" -> safeMesh?.nodes?.getOrNull(1)?.colorArgb?.toInt() ?: wallPreset.orb3
            else -> accentSecondary
        }

        val useTint = config.preset == GlassPreset.MATERIAL_YOU_TINTED ||
            config.glassMaterial == GlassMaterial.FROSTED ||
            config.glassMaterial == GlassMaterial.CRYSTAL ||
            config.glassMaterial == GlassMaterial.PEARL ||
            config.accentKey == "Wallpaper auto" ||
            config.accentKey != "Dynamic"

        val baseTop = when (config.glassMaterial) {
            GlassMaterial.OBSIDIAN, GlassMaterial.SMOKED -> Color.rgb(10, 21, 43)       // #0a152b
            GlassMaterial.PEARL -> Color.rgb(252, 250, 255)
            GlassMaterial.CLEAR -> Color.rgb(255, 255, 255)
            GlassMaterial.FROSTED -> if (effectiveDark) Color.rgb(232, 240, 255) else Color.rgb(255, 255, 255)
            GlassMaterial.SATIN -> if (effectiveDark) Color.rgb(200, 216, 240) else Color.rgb(242, 246, 252)
            GlassMaterial.CRYSTAL -> if (effectiveDark) Color.rgb(228, 239, 253) else Color.rgb(250, 253, 255)
            GlassMaterial.ADAPTIVE -> if (effectiveDark) Color.rgb(18, 32, 60) else Color.rgb(255, 255, 255)
        }
        val baseBottom = when (config.glassMaterial) {
            GlassMaterial.OBSIDIAN, GlassMaterial.SMOKED -> Color.rgb(27, 41, 78)       // #1b294e
            GlassMaterial.PEARL -> Color.rgb(232, 238, 250)
            GlassMaterial.CLEAR -> Color.rgb(219, 248, 242)                             // #dbf8f2
            GlassMaterial.FROSTED -> if (effectiveDark) Color.rgb(196, 216, 238) else Color.rgb(231, 248, 239)
            else -> if (effectiveDark) Color.rgb(24, 42, 74) else Color.rgb(219, 248, 242)
        }

        val tintedTop = if (useTint) blendArgb(baseTop, resolvedAccent, tint * 0.45f) else baseTop
        val tintedBottom = if (useTint) blendArgb(baseBottom, resolvedSecondary, tint * 0.40f) else baseBottom

        val finishBoost = when (config.finish) {
            SurfaceFinish.CRYSTAL -> 0.02f
            SurfaceFinish.FROSTED -> 0.08f
            SurfaceFinish.SATIN -> 0.11f
            SurfaceFinish.OBSIDIAN -> 0.16f
        }

        val isSmoked = config.glassMaterial == GlassMaterial.SMOKED ||
            config.glassMaterial == GlassMaterial.OBSIDIAN ||
            config.preset == GlassPreset.SMOKED_DARK

        val topAlpha = when {
            isSmoked -> (op * 0.65f + 0.56f + finishBoost * 0.4f).coerceIn(0.58f, 0.92f)
            config.glassMaterial == GlassMaterial.FROSTED -> (op * 0.60f + 0.24f + finishBoost).coerceIn(0.28f, 0.80f)
            effectiveDark -> (op * 0.55f + 0.16f + finishBoost).coerceIn(0.18f, 0.72f)
            else -> (op * 0.55f + 0.36f + finishBoost * 0.5f).coerceIn(0.36f, 0.86f)
        }
        val midAlpha = (topAlpha * if (isSmoked) 0.94f else 0.42f).coerceIn(0.08f, 0.88f)
        val botAlpha = (topAlpha * if (isSmoked) 1.05f else 0.72f).coerceIn(0.12f, 0.92f)

        val backdropSample = if (safeMesh != null) {
            SmartContrastEngine.meshAverageRgb(safeMesh)
        } else {
            SmartContrastEngine.averageRgb(
                listOf(wallPreset.baseStart, wallPreset.baseEnd, wallPreset.orb1, wallPreset.orb2)
            )
        }
        val rawFillTop = withAlpha(tintedTop, topAlpha)
        val rawFillBottom = withAlpha(tintedBottom, botAlpha)

        val preUseLightAccent = if (effectiveDark) resolvedAccent else if (config.accentKey == "Mint") Color.parseColor("#156B5D") else resolvedAccent
        val decision = if (config.smartContrastEnabled || config.highContrastGlass) {
            SmartContrastEngine.resolveDecision(
                backdropArgb = backdropSample,
                glassFillArgb = withAlpha(tintedTop, ((topAlpha + botAlpha) * 0.5f).coerceIn(0f, 1f)),
                readabilityProtection = config.smartContrastEnabled,
                highContrastGlass = config.highContrastGlass,
                accentArgb = preUseLightAccent
            )
        } else null

        val useDarkInkPalette = decision?.isLightBackdrop ?: !effectiveDark

        return if (!useDarkInkPalette) {
            GlassPalette(
                isDark = true,
                fillTop = rawFillTop,
                fillMid = withAlpha(tintedTop, midAlpha),
                fillBottom = rawFillBottom,
                sheenColor = withAlpha(Color.WHITE, (if (isSmoked) 0.14f else 0.22f) * spec),
                rimBright = withAlpha(if (isSmoked) Color.parseColor("#E5F7FF") else Color.WHITE, (if (isSmoked) 0.52f else 0.68f) * spec),
                rimSubtle = withAlpha(Color.WHITE, (if (isSmoked) 0.22f else 0.30f) * spec),
                rimBottom = withAlpha(Color.parseColor("#BAE2E0"), 0.34f * spec),
                innerBevel = withAlpha(Color.WHITE, (if (isSmoked) 0.34f else 0.52f) * spec),
                shadowColor = withAlpha(Color.parseColor("#071A37"), if (isSmoked) 0.44f else 0.28f),
                primaryText = decision?.primaryTextColor ?: Color.parseColor("#F7FAFF"),
                secondaryText = decision?.secondaryTextColor ?: Color.parseColor("#D7E5F4"),
                tertiaryText = decision?.tertiaryTextColor ?: Color.argb(182, 215, 229, 244),
                accentColor = resolvedAccent,
                accentSecondary = resolvedSecondary,
                trackColor = Color.argb(46, 255, 255, 255),
                pillSurface = Color.argb(30, 255, 255, 255),
                contrastScrimColor = decision?.scrimColor ?: Color.TRANSPARENT,
                contrastRatioPrimary = decision?.contrastRatioPrimary,
                contrastRatioSecondary = decision?.contrastRatioSecondary,
                contrastRatioAccent = decision?.let {
                    SmartContrastEngine.contrastRatio(resolvedAccent, it.effectiveBgArgb)
                },
                effectiveBgArgb = decision?.effectiveBgArgb
            )
        } else {
            val lightAccent = if (config.accentKey == "Mint") Color.parseColor("#156B5D") else resolvedAccent
            GlassPalette(
                isDark = false,
                fillTop = rawFillTop,
                fillMid = withAlpha(tintedTop, midAlpha),
                fillBottom = rawFillBottom,
                sheenColor = withAlpha(Color.WHITE, 0.48f * spec),
                rimBright = withAlpha(Color.WHITE, 0.90f * spec),
                rimSubtle = withAlpha(Color.WHITE, 0.56f * spec),
                rimBottom = withAlpha(Color.rgb(219, 248, 242), 0.62f * spec),
                innerBevel = withAlpha(Color.WHITE, 0.72f * spec),
                shadowColor = withAlpha(Color.parseColor("#0E4265"), 0.18f),
                primaryText = decision?.primaryTextColor ?: Color.parseColor("#102D46"),
                secondaryText = decision?.secondaryTextColor ?: Color.parseColor("#2D4D68"),
                tertiaryText = decision?.tertiaryTextColor ?: Color.argb(176, 45, 77, 104),
                accentColor = lightAccent,
                accentSecondary = resolvedSecondary,
                trackColor = Color.argb(38, 16, 45, 70),
                pillSurface = Color.argb(74, 255, 255, 255),
                contrastScrimColor = decision?.scrimColor ?: Color.TRANSPARENT,
                contrastRatioPrimary = decision?.contrastRatioPrimary,
                contrastRatioSecondary = decision?.contrastRatioSecondary,
                contrastRatioAccent = decision?.let {
                    SmartContrastEngine.contrastRatio(lightAccent, it.effectiveBgArgb)
                },
                effectiveBgArgb = decision?.effectiveBgArgb
            )
        }
    }

    private fun resolveMaterialYouAccent(context: Context, fallback: Int): Int = runCatching {
        context.getColor(android.R.color.system_accent1_400)
    }.getOrDefault(fallback)

    private fun resolveMaterialYouSecondary(context: Context, fallback: Int): Int = runCatching {
        context.getColor(android.R.color.system_accent2_300)
    }.getOrDefault(fallback)

    fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun blendArgb(base: Int, overlay: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (Color.red(base) * (1f - t) + Color.red(overlay) * t).toInt()
        val g = (Color.green(base) * (1f - t) + Color.green(overlay) * t).toInt()
        val b = (Color.blue(base) * (1f - t) + Color.blue(overlay) * t).toInt()
        return Color.rgb(r, g, b)
    }
}
