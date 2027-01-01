package com.liquidglass.widgets.studio

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.SurfaceFinish

/**
 * Canonical Kotlin design tokens generated from
 * `design-reference/prismatic-ui-kit/liquid-glass-tokens.json` (schema v1.0.0).
 *
 * Direction: Prismatic — matte companion surfaces, expressive glass widgets.
 */
@OptIn(ExperimentalTextApi::class)
object PrismaticFonts {
    /**
     * Expressive heading typeface: Manrope variable font (SIL OFL 1.1).
     * Bundled at `res/font/manrope_variable.ttf` (license in `assets/licenses/MANROPE_OFL.txt`).
     */
    val Display: FontFamily = FontFamily(
        Font(
            resId = R.font.manrope_variable,
            weight = FontWeight(650),
            variationSettings = FontVariation.Settings(FontVariation.weight(650))
        ),
        Font(
            resId = R.font.manrope_variable,
            weight = FontWeight(700),
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )

    /**
     * Body, controls, and tabular numerical typeface: Roboto Flex variable font (SIL OFL 1.1).
     * Bundled at `res/font/roboto_flex_variable.ttf` (license in `assets/licenses/ROBOTOFLEX_OFL.txt`).
     */
    val Body: FontFamily = FontFamily(
        Font(
            resId = R.font.roboto_flex_variable,
            weight = FontWeight(400),
            variationSettings = FontVariation.Settings(FontVariation.weight(400))
        ),
        Font(
            resId = R.font.roboto_flex_variable,
            weight = FontWeight(500),
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.roboto_flex_variable,
            weight = FontWeight(550),
            variationSettings = FontVariation.Settings(FontVariation.weight(550))
        ),
        Font(
            resId = R.font.roboto_flex_variable,
            weight = FontWeight(600),
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.roboto_flex_variable,
            weight = FontWeight(700),
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )
}

object PrismaticSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val section = 32.dp
    val hero = 40.dp
}

object PrismaticRadius {
    val small = 8.dp
    val chip = 12.dp
    val control = 16.dp
    val card = 20.dp
    val hero = 28.dp
    val pill = 999.dp
    val widgetPreview = 24.dp
}

object PrismaticSize {
    val touchMinimum = 48.dp
    val buttonHeight = 52.dp
    val controlHeight = 52.dp
    val navigationHeight = 80.dp
    val navPillHeight = 64.dp
    val navBottomMargin = 12.dp
    val navHorizontalMargin = 16.dp
    val icon = 24.dp
    val screenPadding = 20.dp
    val widgetPaddingCompact = 12.dp
    val widgetPaddingExpanded = 16.dp
    val widgetGap = 8.dp
}

object PrismaticMotion {
    const val pressMs = 100
    const val shortMs = 180
    const val mediumMs = 260
    const val longMs = 360
    const val reducedMotionMs = 0
}

@Immutable
data class PrismaticColorPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val outline: Color,
    val outlineStrong: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
    val widgetText: Color,
    val widgetSecondary: Color,
    val widgetAccent: Color,
    val favoritePink: Color,
    val bannerStart: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassFillElevated: Color,
    val glassRimTop: Color,
    val glassRimMid: Color,
    val glassRimBottom: Color,
    val ambientBase: Color,
    val ambientGlowA: Color,
    val ambientGlowB: Color,
    val ambientGlowC: Color,
    val glassDivider: Color
)

object PrismaticColors {
    val Dark = PrismaticColorPalette(
        isDark = true,
        background = Color(0xFF0E1320),
        surface = Color(0xFF171E2E),
        surfaceRaised = Color(0xFF222B40),
        outline = Color(0xFF33405A),
        outlineStrong = Color(0xFF7B8AA6),
        primary = Color(0xFFB8F3DF),
        onPrimary = Color(0xFF0C2A2E),
        primaryContainer = Color(0xFF1F4B47),
        onPrimaryContainer = Color(0xFFCFFAEA),
        onBackground = Color(0xFFF5F7FC),
        onSurface = Color(0xFFF5F7FC),
        onSurfaceVariant = Color(0xFFB3BDD3),
        success = Color(0xFF9BE8C3),
        warning = Color(0xFFFFD37D),
        error = Color(0xFFFFB4AB),
        info = Color(0xFFA6CDFF),
        widgetText = Color(0xFFF7FAFF),
        widgetSecondary = Color(0xFFD7E5F4),
        widgetAccent = Color(0xFFB8F3DF),
        favoritePink = Color(0xFFFFC6DF),
        bannerStart = Color(0xFF243B5C),
        glassFillTop = Color(0xCC1E283D),
        glassFillBottom = Color(0xA6141B2B),
        glassFillElevated = Color(0xD9253149),
        glassRimTop = Color(0x52FFFFFF),
        glassRimMid = Color(0x18FFFFFF),
        glassRimBottom = Color(0x36A8C8FF),
        ambientBase = Color(0xFF0C101B),
        ambientGlowA = Color(0xFF1A3762),
        ambientGlowB = Color(0xFF144242),
        ambientGlowC = Color(0xFF2B234A),
        glassDivider = Color(0x22FFFFFF)
    )

    val Light = PrismaticColorPalette(
        isDark = false,
        background = Color(0xFFEDF2F8),
        surface = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFFE3EAF3),
        outline = Color(0xFFC6D1E0),
        outlineStrong = Color(0xFF64748B),
        primary = Color(0xFF1D6656),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC6EBE0),
        onPrimaryContainer = Color(0xFF0F3930),
        onBackground = Color(0xFF142033),
        onSurface = Color(0xFF142033),
        onSurfaceVariant = Color(0xFF47556B),
        success = Color(0xFF1D6656),
        warning = Color(0xFF835600),
        error = Color(0xFFA52D27),
        info = Color(0xFF235B99),
        widgetText = Color(0xFF102D46),
        widgetSecondary = Color(0xFF2D4D68),
        widgetAccent = Color(0xFF156B5D),
        favoritePink = Color(0xFFD94A7B),
        bannerStart = Color(0xFFD3E4F3),
        glassFillTop = Color(0xDBFFFFFF),
        glassFillBottom = Color(0xB8F2F6FC),
        glassFillElevated = Color(0xEBFFFFFF),
        glassRimTop = Color(0xE6FFFFFF),
        glassRimMid = Color(0x66FFFFFF),
        glassRimBottom = Color(0x529AB4D6),
        ambientBase = Color(0xFFECF2F9),
        ambientGlowA = Color(0xFFD3E7FA),
        ambientGlowB = Color(0xFFD1F0E7),
        ambientGlowC = Color(0xFFE6DFF7),
        glassDivider = Color(0x1F142033)
    )

    val DarkColorScheme: ColorScheme = darkColorScheme(
        primary = Dark.primary,
        onPrimary = Dark.onPrimary,
        primaryContainer = Dark.primaryContainer,
        onPrimaryContainer = Dark.onPrimaryContainer,
        secondary = Color(0xFFB8C4DC),
        onSecondary = Color(0xFF14264A),
        tertiary = Color(0xFFD5B8F4),
        background = Dark.background,
        onBackground = Dark.onBackground,
        surface = Dark.surface,
        onSurface = Dark.onSurface,
        surfaceVariant = Dark.surfaceRaised,
        onSurfaceVariant = Dark.onSurfaceVariant,
        outline = Dark.outlineStrong,
        outlineVariant = Dark.outline,
        error = Dark.error
    )

    val LightColorScheme: ColorScheme = lightColorScheme(
        primary = Light.primary,
        onPrimary = Light.onPrimary,
        primaryContainer = Light.primaryContainer,
        onPrimaryContainer = Light.onPrimaryContainer,
        secondary = Light.onSurfaceVariant,
        onSecondary = Color.White,
        tertiary = Color(0xFF6B4FA0),
        background = Light.background,
        onBackground = Light.onBackground,
        surface = Light.surface,
        onSurface = Light.onSurface,
        surfaceVariant = Light.surfaceRaised,
        onSurfaceVariant = Light.onSurfaceVariant,
        outline = Light.outlineStrong,
        outlineVariant = Light.outline,
        error = Light.error
    )
}

/**
 * Switchable "Timtim" direction palette derived from Glascend_Clickable_Prototype-qowo1p.html.
 * Keeps Manrope + Roboto Flex typography; switches primary CTA to white/navy pill and blue theme accents.
 */
object TimtimColors {
    val Dark = PrismaticColorPalette(
        isDark = true,
        background = Color(0xFF0B1220),
        surface = Color(0xFF14223A),
        surfaceRaised = Color(0xFF1A2C4C),
        outline = Color(0xFF263B63),
        outlineStrong = Color(0xFF5D76A3),
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF0B1220),
        primaryContainer = Color(0x3338BDF8),
        onPrimaryContainer = Color(0xFF7DD3FC),
        onBackground = Color(0xFFF4F7FB),
        onSurface = Color(0xFFF4F7FB),
        onSurfaceVariant = Color(0xFFA9BDD6),
        success = Color(0xFF34D399),
        warning = Color(0xFFFCD34D),
        error = Color(0xFFFCA5A5),
        info = Color(0xFF7DD3FC),
        widgetText = Color(0xFFF4F7FB),
        widgetSecondary = Color(0xFFDCE8F7),
        widgetAccent = Color(0xFF7DD3FC),
        favoritePink = Color(0xFFFB7185),
        bannerStart = Color(0xFF1D4ED8),
        glassFillTop = Color(0xEB172744),
        glassFillBottom = Color(0xCC101C33),
        glassFillElevated = Color(0xF21A2C4C),
        glassRimTop = Color(0x47FFFFFF),
        glassRimMid = Color(0x18FFFFFF),
        glassRimBottom = Color(0x4038BDF8),
        ambientBase = Color(0xFF070D18),
        ambientGlowA = Color(0xFF16305E),
        ambientGlowB = Color(0xFF0E3A5E),
        ambientGlowC = Color(0xFF2A2350),
        glassDivider = Color(0x2833497A)
    )

    val Light = PrismaticColorPalette(
        isDark = false,
        background = Color(0xFFEEF3FA),
        surface = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFFE2ECF9),
        outline = Color(0xFFC4D6EE),
        outlineStrong = Color(0xFF6B85A6),
        primary = Color(0xFF0369A1),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD8EBFB),
        onPrimaryContainer = Color(0xFF075985),
        onBackground = Color(0xFF12233F),
        onSurface = Color(0xFF12233F),
        onSurfaceVariant = Color(0xFF47617F),
        success = Color(0xFF047857),
        warning = Color(0xFF92400E),
        error = Color(0xFFB91C1C),
        info = Color(0xFF0369A1),
        widgetText = Color(0xFF12233F),
        widgetSecondary = Color(0xFF334E70),
        widgetAccent = Color(0xFF0369A1),
        favoritePink = Color(0xFFE11D48),
        bannerStart = Color(0xFFD8EBFB),
        glassFillTop = Color(0xF2FFFFFF),
        glassFillBottom = Color(0xDCF4F8FD),
        glassFillElevated = Color(0xFAFFFFFF),
        glassRimTop = Color(0xF0FFFFFF),
        glassRimMid = Color(0x88FFFFFF),
        glassRimBottom = Color(0x709BC0E8),
        ambientBase = Color(0xFFEEF3FA),
        ambientGlowA = Color(0xFFD2E5FB),
        ambientGlowB = Color(0xFFD8EBFB),
        ambientGlowC = Color(0xFFE4E0F8),
        glassDivider = Color(0x2212233F)
    )

    val DarkCtaBg: Color = Color(0xFFFFFFFF)
    val DarkCtaFg: Color = Color(0xFF0B1220)
    val LightCtaBg: Color = Color(0xFF0B2A4A)
    val LightCtaFg: Color = Color(0xFFFFFFFF)
    val ProGradientStart: Color = Color(0xFF1D4ED8)
    val ProGradientMid: Color = Color(0xFF7C3AED)
    val ProGradientEnd: Color = Color(0xFFDB2777)

    /** (darkAccent, lightAccent) per theme key (supports both prototype and existing keys). */
    val themeAccents: Map<String, Pair<Color, Color>> = mapOf(
        "midnight" to (Color(0xFF38BDF8) to Color(0xFF0369A1)),
        "arctic" to (Color(0xFF7DD3FC) to Color(0xFF0284C7)),
        "aurora" to (Color(0xFFA78BFA) to Color(0xFF6D28D9)),
        "emerald" to (Color(0xFF34D399) to Color(0xFF047857)),
        "forest" to (Color(0xFF34D399) to Color(0xFF047857)),
        "sunset" to (Color(0xFFFB923C) to Color(0xFFC2410C)),
        "sakura" to (Color(0xFFF9A8D4) to Color(0xFFBE185D)),
        "obsidian" to (Color(0xFF94A3B8) to Color(0xFF334155))
    )

    fun accentForTheme(themeKey: String, dark: Boolean): Color {
        val pair = themeAccents[themeKey.lowercase()] ?: themeAccents.getValue("midnight")
        return if (dark) pair.first else pair.second
    }

    val DarkColorScheme: ColorScheme = darkColorScheme(
        primary = Dark.primary,
        onPrimary = Dark.onPrimary,
        primaryContainer = Color(0xFF163352),
        onPrimaryContainer = Dark.onPrimaryContainer,
        secondary = Color(0xFFA9BDD6),
        onSecondary = Color(0xFF0B1220),
        tertiary = Color(0xFFA78BFA),
        background = Dark.background,
        onBackground = Dark.onBackground,
        surface = Dark.surface,
        onSurface = Dark.onSurface,
        surfaceVariant = Dark.surfaceRaised,
        onSurfaceVariant = Dark.onSurfaceVariant,
        outline = Dark.outlineStrong,
        outlineVariant = Dark.outline,
        error = Dark.error
    )

    val LightColorScheme: ColorScheme = lightColorScheme(
        primary = Light.primary,
        onPrimary = Light.onPrimary,
        primaryContainer = Light.primaryContainer,
        onPrimaryContainer = Light.onPrimaryContainer,
        secondary = Light.onSurfaceVariant,
        onSecondary = Color.White,
        tertiary = Color(0xFF6D28D9),
        background = Light.background,
        onBackground = Light.onBackground,
        surface = Light.surface,
        onSurface = Light.onSurface,
        surfaceVariant = Light.surfaceRaised,
        onSurfaceVariant = Light.onSurfaceVariant,
        outline = Light.outlineStrong,
        outlineVariant = Light.outline,
        error = Light.error
    )
}

object PrismaticTypography {
    fun build(
        displayFont: FontFamily = PrismaticFonts.Display,
        bodyFont: FontFamily = PrismaticFonts.Body
    ): Typography {
        val displayLarge = TextStyle(
            fontFamily = displayFont, fontSize = 44.sp, lineHeight = 48.sp,
            fontWeight = FontWeight(700), letterSpacing = (-1.4).sp
        )
        val displaySmall = TextStyle(
            fontFamily = displayFont, fontSize = 34.sp, lineHeight = 39.sp,
            fontWeight = FontWeight(700), letterSpacing = (-1.0).sp
        )
        val headline = TextStyle(
            fontFamily = displayFont, fontSize = 28.sp, lineHeight = 34.sp,
            fontWeight = FontWeight(700), letterSpacing = (-0.6).sp
        )
        val title = TextStyle(
            fontFamily = displayFont, fontSize = 20.sp, lineHeight = 26.sp,
            fontWeight = FontWeight(650), letterSpacing = (-0.25).sp
        )
        val sectionTitle = TextStyle(
            fontFamily = displayFont, fontSize = 16.sp, lineHeight = 22.sp,
            fontWeight = FontWeight(650), letterSpacing = 0.sp
        )
        val bodyLarge = TextStyle(
            fontFamily = bodyFont, fontSize = 16.sp, lineHeight = 24.sp,
            fontWeight = FontWeight(400), letterSpacing = 0.sp
        )
        val body = TextStyle(
            fontFamily = bodyFont, fontSize = 14.sp, lineHeight = 20.sp,
            fontWeight = FontWeight(400), letterSpacing = 0.sp
        )
        val labelLarge = TextStyle(
            fontFamily = bodyFont, fontSize = 14.sp, lineHeight = 18.sp,
            fontWeight = FontWeight(600), letterSpacing = 0.1.sp
        )
        val label = TextStyle(
            fontFamily = bodyFont, fontSize = 12.sp, lineHeight = 16.sp,
            fontWeight = FontWeight(600), letterSpacing = 0.2.sp
        )
        val caption = TextStyle(
            fontFamily = bodyFont, fontSize = 11.sp, lineHeight = 15.sp,
            fontWeight = FontWeight(400), letterSpacing = 0.sp
        )
        return Typography(
            displayLarge = displayLarge,
            displayMedium = displaySmall,
            displaySmall = displaySmall,
            headlineLarge = headline,
            headlineMedium = headline,
            headlineSmall = title,
            titleLarge = title,
            titleMedium = sectionTitle,
            titleSmall = sectionTitle,
            bodyLarge = bodyLarge,
            bodyMedium = body,
            bodySmall = caption,
            labelLarge = labelLarge,
            labelMedium = label,
            labelSmall = caption
        )
    }

    val widgetValue = TextStyle(
        fontFamily = PrismaticFonts.Body,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        fontWeight = FontWeight(550),
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    )

    val widgetValueCompact = TextStyle(
        fontFamily = PrismaticFonts.Body,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight(550),
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    )
}

val PrismaticShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(PrismaticRadius.small),
    small = RoundedCornerShape(PrismaticRadius.chip),
    medium = RoundedCornerShape(PrismaticRadius.control),
    large = RoundedCornerShape(PrismaticRadius.card),
    extraLarge = RoundedCornerShape(PrismaticRadius.hero)
)

@Immutable
data class GlassMaterialToken(
    val opacity: Float,
    val blurDp: Int,
    val rimAlpha: Float,
    val tintHex: Long,
    val contrastMode: String
)

@Immutable
data class SurfaceFinishToken(
    val specular: Float,
    val grain: Float
)

@Immutable
data class WidgetSizeSpec(
    val primaryValueSp: Int,
    val secondarySp: Int,
    val paddingDp: Int
)

object PrismaticGlassTokens {
    val materials: Map<GlassMaterial, GlassMaterialToken> = mapOf(
        GlassMaterial.ADAPTIVE to GlassMaterialToken(0.28f, 24, 0.44f, 0xFFD8E8FA, "wallpaper-adaptive"),
        GlassMaterial.CLEAR to GlassMaterialToken(0.15f, 8, 0.58f, 0xFFDCEEFF, "wallpaper-adaptive"),
        GlassMaterial.FROSTED to GlassMaterialToken(0.44f, 28, 0.46f, 0xFFD8E5F4, "wallpaper-adaptive"),
        GlassMaterial.SMOKED to GlassMaterialToken(0.72f, 20, 0.25f, 0xFF142239, "dark"),
        GlassMaterial.CRYSTAL to GlassMaterialToken(0.20f, 12, 0.76f, 0xFFDFF5FF, "wallpaper-adaptive"),
        GlassMaterial.SATIN to GlassMaterialToken(0.38f, 16, 0.20f, 0xFFA7BBD1, "wallpaper-adaptive"),
        GlassMaterial.OBSIDIAN to GlassMaterialToken(0.86f, 12, 0.29f, 0xFF141B29, "dark"),
        GlassMaterial.PEARL to GlassMaterialToken(0.55f, 26, 0.53f, 0xFFDBEAF1, "light")
    )

    val finishes: Map<SurfaceFinish, SurfaceFinishToken> = mapOf(
        SurfaceFinish.CRYSTAL to SurfaceFinishToken(0.75f, 0.02f),
        SurfaceFinish.FROSTED to SurfaceFinishToken(0.35f, 0.08f),
        SurfaceFinish.SATIN to SurfaceFinishToken(0.18f, 0.04f),
        SurfaceFinish.OBSIDIAN to SurfaceFinishToken(0.25f, 0.03f)
    )

    val wallpapers: Map<String, List<Long>> = mapOf(
        "Midnight" to listOf(0xFF183C77, 0xFF614EBA, 0xFF1D8393),
        "Aurora" to listOf(0xFFBD706C, 0xFF843578, 0xFF397FA2),
        "Arctic" to listOf(0xFF95D7F7, 0xFFCABFF4, 0xFFA8EAD8),
        "Emerald" to listOf(0xFF328B71, 0xFF0F707E, 0xFF2D4D9B),
        "Sunset" to listOf(0xFFDA9553, 0xFFB54C73, 0xFF694394),
        "Obsidian" to listOf(0xFF47536B, 0xFF282C3E, 0xFF64778D)
    )

    val widgetSizes: Map<String, WidgetSizeSpec> = mapOf(
        "2x2" to WidgetSizeSpec(36, 12, 12),
        "4x1" to WidgetSizeSpec(32, 12, 12),
        "4x2" to WidgetSizeSpec(44, 14, 16),
        "4x4" to WidgetSizeSpec(48, 14, 16)
    )

    fun material(m: GlassMaterial): GlassMaterialToken =
        materials[m] ?: materials.getValue(GlassMaterial.ADAPTIVE)

    fun finish(f: SurfaceFinish): SurfaceFinishToken =
        finishes[f] ?: finishes.getValue(SurfaceFinish.FROSTED)
}
