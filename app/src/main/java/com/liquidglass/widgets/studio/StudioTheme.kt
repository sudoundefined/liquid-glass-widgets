package com.liquidglass.widgets.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.AppAppearance

/**
 * Legacy color constants kept for compatibility with WidgetConfigActivity.
 */
object GlassColors {
    val AccentCyan = Color(0xFF5AC8FA)
    val AccentBlue = Color(0xFF0A84FF)
    val AccentMint = Color(0xFFB8F3DF)
    val AccentAmber = Color(0xFFFFD60A)
    val AccentOrange = Color(0xFFFF9F0A)
    val AccentCoral = Color(0xFFFF453A)
    val AccentIndigo = Color(0xFF7863E4)
    val FavoritePink = Color(0xFFFFC6DF)
    val InkPrimary = Color(0xFFF4F5FA)
    val InkSecondary = Color(0xFFAFB7CB)
    val InkTertiary = Color(0xFF8C96AC)
}

@Immutable
data class StudioExtraColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val edge: Color,
    val outlineStrong: Color,
    val mint: Color,
    val onMint: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val ink: Color,
    val sub: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
    val widgetText: Color,
    val widgetSecondary: Color,
    val widgetAccent: Color,
    val favoritePink: Color,
    val errorSoft: Color,
    val bannerStart: Color,
    val iconBadgeBg: Color,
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
    val glassDivider: Color,
    val ctaBg: Color = mint,
    val ctaFg: Color = onMint,
    val isTimtim: Boolean = false,
    val proGradientStart: Color = TimtimColors.ProGradientStart,
    val proGradientMid: Color = TimtimColors.ProGradientMid,
    val proGradientEnd: Color = TimtimColors.ProGradientEnd
)

private fun PrismaticColorPalette.toExtraColors(timtim: Boolean = false): StudioExtraColors = StudioExtraColors(
    isDark = isDark,
    bg = background,
    surface = surface,
    surfaceElevated = surfaceRaised,
    edge = outline,
    outlineStrong = outlineStrong,
    mint = primary,
    onMint = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    ink = onSurface,
    sub = onSurfaceVariant,
    success = success,
    warning = warning,
    error = error,
    info = info,
    widgetText = widgetText,
    widgetSecondary = widgetSecondary,
    widgetAccent = widgetAccent,
    favoritePink = favoritePink,
    errorSoft = error,
    bannerStart = bannerStart,
    iconBadgeBg = primaryContainer.copy(alpha = if (isDark) 0.58f else 0.78f),
    glassFillTop = glassFillTop,
    glassFillBottom = glassFillBottom,
    glassFillElevated = glassFillElevated,
    glassRimTop = glassRimTop,
    glassRimMid = glassRimMid,
    glassRimBottom = glassRimBottom,
    ambientBase = ambientBase,
    ambientGlowA = ambientGlowA,
    ambientGlowB = ambientGlowB,
    ambientGlowC = ambientGlowC,
    glassDivider = glassDivider,
    ctaBg = when {
        timtim && isDark -> TimtimColors.DarkCtaBg
        timtim -> TimtimColors.LightCtaBg
        else -> primary
    },
    ctaFg = when {
        timtim && isDark -> TimtimColors.DarkCtaFg
        timtim -> TimtimColors.LightCtaFg
        else -> onPrimary
    },
    isTimtim = timtim
)

private val DarkExtraColors = PrismaticColors.Dark.toExtraColors()
private val LightExtraColors = PrismaticColors.Light.toExtraColors()
private val TimtimDarkExtraColors = TimtimColors.Dark.toExtraColors(timtim = true)
private val TimtimLightExtraColors = TimtimColors.Light.toExtraColors(timtim = true)

val LocalStudioColors = staticCompositionLocalOf { DarkExtraColors }

private val StudioTypography: Typography = PrismaticTypography.build()

@Composable
fun LiquidGlassStudioTheme(
    appearance: AppAppearance = AppAppearance.DARK,
    dynamicColor: Boolean = false,
    uiStyle: String = com.liquidglass.widgets.core.data.StudioUiStyle.PRISMATIC.key,
    activeThemeKey: String = "midnight",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (appearance) {
        AppAppearance.SYSTEM -> systemDark
        AppAppearance.DARK -> true
        AppAppearance.LIGHT -> false
    }
    val timtim = com.liquidglass.widgets.core.data.StudioUiStyle.fromKey(uiStyle) ==
        com.liquidglass.widgets.core.data.StudioUiStyle.TIMTIM
    val context = LocalContext.current
    val baseScheme = when {
        timtim && useDark -> TimtimColors.DarkColorScheme
        timtim -> TimtimColors.LightColorScheme
        useDark -> PrismaticColors.DarkColorScheme
        else -> PrismaticColors.LightColorScheme
    }
    val colorScheme = if (dynamicColor) {
        val dyn = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseScheme.copy(
            primary = dyn.primary,
            onPrimary = dyn.onPrimary,
            primaryContainer = dyn.primaryContainer,
            onPrimaryContainer = dyn.onPrimaryContainer,
            secondary = dyn.secondary,
            tertiary = dyn.tertiary
        )
    } else if (timtim) {
        val acc = TimtimColors.accentForTheme(activeThemeKey, useDark)
        baseScheme.copy(
            primary = acc,
            onPrimary = if (useDark) Color(0xFF0B1220) else Color.White,
            primaryContainer = acc.copy(alpha = if (useDark) 0.22f else 0.16f),
            onPrimaryContainer = acc
        )
    } else {
        baseScheme
    }

    val baseExtra = when {
        timtim && useDark -> TimtimDarkExtraColors
        timtim -> TimtimLightExtraColors
        useDark -> DarkExtraColors
        else -> LightExtraColors
    }
    val extra = if (dynamicColor) {
        baseExtra.copy(
            mint = colorScheme.primary,
            onMint = colorScheme.onPrimary,
            primaryContainer = colorScheme.primaryContainer,
            onPrimaryContainer = colorScheme.onPrimaryContainer,
            iconBadgeBg = colorScheme.primaryContainer.copy(alpha = if (useDark) 0.58f else 0.78f),
            ambientGlowB = colorScheme.primaryContainer.copy(alpha = if (useDark) 0.50f else 0.45f),
            ctaBg = if (timtim) baseExtra.ctaBg else colorScheme.primary,
            ctaFg = if (timtim) baseExtra.ctaFg else colorScheme.onPrimary
        )
    } else if (timtim) {
        val acc = TimtimColors.accentForTheme(activeThemeKey, useDark)
        val selBg = if (useDark) acc.copy(alpha = 0.22f) else androidx.compose.ui.graphics.lerp(Color.White, acc, 0.16f)
        val selInk = if (useDark) androidx.compose.ui.graphics.lerp(acc, Color.White, 0.35f) else acc
        baseExtra.copy(
            mint = acc,
            onMint = if (useDark) Color(0xFF0B1220) else Color.White,
            primaryContainer = selBg,
            onPrimaryContainer = selInk,
            widgetAccent = selInk,
            info = selInk,
            iconBadgeBg = selBg,
            glassRimBottom = acc.copy(alpha = if (useDark) 0.34f else 0.38f),
            ambientGlowB = acc.copy(alpha = if (useDark) 0.28f else 0.22f)
        )
    } else {
        baseExtra
    }

    val reducedMotion = com.liquidglass.widgets.studio.components.rememberObservedReducedMotion()
    CompositionLocalProvider(
        LocalStudioColors provides extra,
        com.liquidglass.widgets.studio.components.LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudioTypography,
            shapes = PrismaticShapes,
            content = content
        )
    }
}

/**
 * Legacy LiquidGlassCard retained for WidgetConfigActivity.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    opacity: Float = 0.20f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassScale"
    )

    val fillBrush = remember(opacity) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (opacity * 1.15f).coerceIn(0.08f, 0.48f)),
                Color.White.copy(alpha = (opacity * 0.46f).coerceIn(0.04f, 0.24f)),
                Color(0xFFCDE0FF).copy(alpha = (opacity * 0.50f).coerceIn(0.04f, 0.26f))
            )
        )
    }
    val rimBrush = remember(pressed) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (pressed) 0.88f else 0.62f),
                Color.White.copy(alpha = 0.16f),
                Color(0xFFB4CCFA).copy(alpha = 0.36f)
            )
        )
    }

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else Modifier

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(fillBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = (opacity * 0.55f).coerceIn(0.0f, 0.22f)), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.10f),
                        radius = maxOf(size.width, size.height) * 0.68f
                    )
                )
            }
            .border(1.dp, rimBrush, shape)
            .then(clickableMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Legacy GlassPillChip retained for WidgetConfigActivity.
 */
@Composable
fun GlassPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.chip)
    val haptics = LocalHapticFeedback.current
    val bg by animateColorAsState(if (selected) c.mint else c.surface, label = "chipBg")
    val border by animateColorAsState(if (selected) c.mint else c.edge, label = "chipBorder")
    val fg by animateColorAsState(if (selected) c.onMint else c.ink, label = "chipFg")

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1
        )
    }
}
