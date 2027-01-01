package com.liquidglass.widgets.studio.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.BuildConfig
import com.liquidglass.widgets.core.data.AppAppearance
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.LocalStudioColors
import com.liquidglass.widgets.studio.PrismaticGlassTokens
import com.liquidglass.widgets.studio.PrismaticRadius
import com.liquidglass.widgets.studio.PrismaticSize
import com.liquidglass.widgets.studio.PrismaticSpace
import com.liquidglass.widgets.studio.StudioExtraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class MainNavDestination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    WIDGETS("Widgets", Icons.Rounded.GridView),
    STUDIO("Studio", Icons.Rounded.AutoAwesome),
    THEMES("Themes", Icons.Rounded.Palette),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

// Coalesce concurrent misses from tiles. Only the generator retains an LRU.
private val meshRenderLock = Mutex()

/**
 * Shared specular gradient brush for translucent glass cards & pills.
 */
fun glassFillBrush(c: StudioExtraColors, elevated: Boolean = false): Brush = Brush.linearGradient(
    colors = if (elevated) {
        listOf(c.glassFillElevated, c.glassFillTop)
    } else {
        listOf(c.glassFillTop, c.glassFillBottom)
    }
)

/**
 * Shared diagonal specular hairline rim matching Prismatic glass optics.
 */
fun glassRimBrush(c: StudioExtraColors): Brush = Brush.linearGradient(
    colors = listOf(c.glassRimTop, c.glassRimMid, c.glassRimBottom)
)

/**
 * Static, zero-allocation ambient aurora mesh backdrop rendered once behind the entire
 * companion studio so translucent glass cards show calm depth without hurting scroll fps.
 */
@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalStudioColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.ambientBase)
            .drawWithCache {
                val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                val glowA = Brush.radialGradient(
                    colors = listOf(c.ambientGlowA.copy(alpha = if (c.isDark) 0.58f else 0.72f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.08f),
                    radius = maxDim * 0.62f
                )
                val glowB = Brush.radialGradient(
                    colors = listOf(c.ambientGlowB.copy(alpha = if (c.isDark) 0.44f else 0.56f), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.42f),
                    radius = maxDim * 0.55f
                )
                val glowC = Brush.radialGradient(
                    colors = listOf(c.ambientGlowC.copy(alpha = if (c.isDark) 0.48f else 0.58f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.86f),
                    radius = maxDim * 0.58f
                )
                onDrawBehind {
                    drawRect(brush = glowA)
                    drawRect(brush = glowB)
                    drawRect(brush = glowC)
                }
            },
        content = content
    )
}

/**
 * Cached procedural mesh wallpaper surface with the subtle diagonal specular arc
 * inspired by the Liquid Glass design reference. Zero continuous animation loops.
 */
@Composable
fun MeshWallpaperSurface(
    wallpaperKey: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = PrismaticRadius.widgetPreview,
    contentPadding: PaddingValues = PaddingValues(PrismaticSpace.lg),
    previewWidth: Int = 320,
    previewHeight: Int = 192,
    content: @Composable BoxScope.() -> Unit
) {
    val preset = remember(wallpaperKey) { ProceduralWallpaperGenerator.findByKey(wallpaperKey) }
    val wide = previewWidth >= 420 || previewHeight >= 320
    val width = if (wide) 512 else 320
    val height = if (wide) 256 else 192
    var bmp by remember(preset.id, wide) {
        mutableStateOf(ProceduralWallpaperGenerator.cachedPreset(preset.id, width, height)?.asImageBitmap())
    }
    LaunchedEffect(preset.id, wide) {
        if (bmp == null) {
            bmp = withContext(Dispatchers.Default) {
                meshRenderLock.withLock {
                    ProceduralWallpaperGenerator.generate(preset.id, width, height).asImageBitmap()
                }
            }
        }
    }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val arcColor = remember(preset.isLight) {
        Color(0xFFC5E4FF).copy(alpha = if (preset.isLight) 0.28f else 0.16f)
    }

    Box(modifier = modifier.clip(shape)) {
        val image = bmp
        if (image == null) {
            Box(Modifier.matchParentSize().background(Color(preset.baseStart)))
        } else {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val pivot = Offset(size.width * 0.45f, size.height * 0.45f)
                    val arcW = size.width * 1.38f
                    val arcH = size.height * 0.66f
                    val topLeft = Offset((size.width - arcW) / 2f, (size.height - arcH) / 2f)
                    val arcSize = Size(arcW, arcH)
                    val stroke = Stroke(width = 24.dp.toPx())
                    onDrawBehind {
                        rotate(degrees = -32f, pivot = pivot) {
                            drawOval(
                                color = arcColor,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke
                            )
                        }
                    }
                }
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Adaptive Liquid Glass widget surface driven by `PrismaticGlassTokens`.
 * Switches to high-contrast dark ink (#102D46) on light/Arctic/Pearl glass and
 * preserves crisp light ink (#F7FAFF) on Smoked/Obsidian glass.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = PrismaticRadius.widgetPreview,
    opacityPercent: Int = 28,
    blurDp: Int = 24,
    material: GlassMaterial = GlassMaterial.ADAPTIVE,
    lightBackdrop: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(PrismaticSize.widgetPaddingExpanded),
    content: @Composable BoxScope.(primaryInk: Color, secondaryInk: Color) -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val token = remember(material) { PrismaticGlassTokens.material(material) }
    val a = (opacityPercent.coerceIn(10, 88) / 100f)
    val isDarkMaterial = token.contrastMode == "dark"
    val isLightGlass = (token.contrastMode == "light") || (lightBackdrop && !isDarkMaterial) || material == GlassMaterial.CLEAR
    val blurBoost = (blurDp.coerceIn(0, 40) / 40f) * 0.14f

    val topAlpha = if (isDarkMaterial) {
        (a + 0.24f).coerceIn(0.42f, 0.90f)
    } else {
        (a + 0.14f + blurBoost).coerceIn(0.16f, 0.88f)
    }
    val midAlpha = (a * 0.62f + blurBoost * 0.5f).coerceIn(0.08f, 0.72f)
    val botAlpha = (a + 0.08f).coerceIn(0.12f, 0.84f)

    val fillBrush = remember(topAlpha, midAlpha, botAlpha, token, isLightGlass, isDarkMaterial) {
        val base = Color(token.tintHex)
        val tintBottom = if (isDarkMaterial) {
            Color(0xFF0D121D)
        } else if (isLightGlass) {
            Color(0xFFDCEBFF)
        } else {
            Color(0xFFCADBFF)
        }
        Brush.linearGradient(
            colors = listOf(
                base.copy(alpha = topAlpha),
                base.copy(alpha = midAlpha),
                tintBottom.copy(alpha = botAlpha)
            )
        )
    }

    val rimBrush = remember(token, isLightGlass) {
        val edgeAlpha = token.rimAlpha.coerceIn(0.18f, 0.82f)
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = edgeAlpha),
                Color.White.copy(alpha = if (isLightGlass) 0.30f else 0.16f),
                Color(0xFFB4CCFA).copy(alpha = (edgeAlpha * 0.68f).coerceIn(0.18f, 0.52f))
            )
        )
    }

    val primaryInk = if (isLightGlass && !isDarkMaterial && lightBackdrop) {
        Color(0xFF102D46)
    } else if (material == GlassMaterial.PEARL) {
        Color(0xFF102D46)
    } else {
        Color(0xFFF7FAFF)
    }
    val secondaryInk = if (primaryInk == Color(0xFF102D46)) {
        Color(0xFF2D4D68)
    } else {
        Color(0xFFD7E5F4)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(1.dp, rimBrush, shape)
            .padding(contentPadding)
    ) {
        content(primaryInk, secondaryInk)
    }
}

@Composable
fun StudioHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    showBack: Boolean = false,
    onBack: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val c = LocalStudioColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PrismaticSize.screenPadding, vertical = PrismaticSpace.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack && onBack != null) {
            StudioIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                modifier = Modifier.padding(end = PrismaticSpace.md)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = c.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() }
                )
                if (!showBack && BuildConfig.APPLICATION_ID.endsWith(".nightly")) {
                    Surface(
                        shape = CircleShape,
                        color = c.primaryContainer,
                        border = BorderStroke(1.dp, c.mint)
                    ) {
                        Text(
                            text = "NIGHTLY",
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = c.onPrimaryContainer,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.sub,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!showBack && onOpenSettings != null) {
            StudioIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Settings",
                onClick = onOpenSettings
            )
        }
    }
}

/**
 * Floating translucent glass pill navigation dock anchored above the system navigation inset.
 */
@Composable
fun StudioNavBar(
    active: MainNavDestination,
    onSelect: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val reducedMotion = rememberReducedMotion()
    val scale = LocalDensity.current.fontScale
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = PrismaticSize.navHorizontalMargin,
                vertical = PrismaticSize.navBottomMargin
            ),
        contentAlignment = Alignment.Center
    ) {
        // Keep four tabs on wide screens. Large text on phones needs two full-width rows.
        val paired = scale >= 1.3f && maxHeight >= 420.dp && maxWidth.value < 320f * scale
        val pillShape = RoundedCornerShape(if (paired) PrismaticRadius.control else PrismaticRadius.pill)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PrismaticSize.navPillHeight)
                .shadow(
                    elevation = if (c.isDark) 12.dp else 8.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.14f)
                )
                .clip(pillShape)
                .background(glassFillBrush(c, elevated = true))
                .border(1.dp, glassRimBrush(c), pillShape)
                .padding(horizontal = PrismaticSpace.sm, vertical = 6.dp)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.xs, Alignment.CenterVertically)
        ) {
            MainNavDestination.entries.chunked(if (paired) 3 else 5).forEach { destinations ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEach { dest ->
                        val selected = dest == active
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) c.primaryContainer else Color.Transparent,
                            animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
                            label = "navPillBg"
                        )
                        val pillBorder by animateColorAsState(
                            targetValue = if (selected) c.mint.copy(alpha = 0.40f) else Color.Transparent,
                            animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
                            label = "navPillBorder"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) c.onPrimaryContainer else c.sub,
                            animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
                            label = "navPillFg"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = PrismaticSize.touchMinimum)
                                .clip(pillShape)
                                .background(pillBg)
                                .border(1.dp, pillBorder, pillShape)
                                .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(dest) })
                                .padding(horizontal = 2.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                                textAlign = TextAlign.Center,
                                maxLines = if (scale >= 1.3f) 2 else 1,
                                softWrap = scale >= 1.3f,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = PrismaticRadius.card,
    contentPadding: PaddingValues = PaddingValues(PrismaticSpace.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(glassFillBrush(c))
        .border(1.dp, glassRimBrush(c), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    Column(
        modifier = baseModifier.padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md),
        content = content
    )
}

@Composable
fun StudioIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalStudioColors.current.ink,
    size: Dp = PrismaticSize.touchMinimum,
    cornerRadius: Dp = PrismaticRadius.control
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val alpha = if (enabled) 1f else 0.38f
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(glassFillBrush(c, elevated = true))
            .border(1.dp, glassRimBrush(c), shape)
            .then(
                if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = alpha),
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun StudioPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = PrismaticSize.buttonHeight,
    cornerRadius: Dp = PrismaticRadius.pill,
    contentPadding: PaddingValues = PaddingValues(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.md),
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val c = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(cornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.ctaBg,
            contentColor = c.ctaFg,
            disabledContainerColor = c.surfaceElevated.copy(alpha = 0.6f),
            disabledContentColor = c.sub.copy(alpha = 0.6f)
        ),
        contentPadding = contentPadding,
        modifier = modifier.defaultMinSize(minHeight = minHeight)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(PrismaticSpace.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f, fill = false),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(6.dp))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun StudioGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = PrismaticSize.touchMinimum,
    cornerRadius: Dp = PrismaticRadius.control,
    contentPadding: PaddingValues = PaddingValues(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.sm),
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val contentColor = if (enabled) c.ink else c.sub.copy(alpha = 0.45f)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .clip(shape)
            .background(glassFillBrush(c, elevated = false))
            .border(1.dp, glassRimBrush(c), shape)
            .then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudioToolTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalStudioColors.current.mint
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.card)
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 108.dp)
            .clip(shape)
            .background(glassFillBrush(c))
            .border(1.dp, glassRimBrush(c), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(PrismaticSpace.lg),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(PrismaticRadius.chip))
                .background(accent.copy(alpha = if (c.isDark) 0.16f else 0.14f))
                .border(1.dp, accent.copy(alpha = if (c.isDark) 0.34f else 0.28f), RoundedCornerShape(PrismaticRadius.chip)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(PrismaticSpace.md))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.sub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudioActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.pill)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = PrismaticSize.touchMinimum)
            .clip(shape)
            .background(glassFillBrush(c, elevated = true))
            .border(1.dp, glassRimBrush(c), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
    ) {
        Icon(icon, contentDescription = null, tint = c.mint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StudioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    radio: Boolean = false
) {
    val c = LocalStudioColors.current
    val reducedMotion = rememberReducedMotion()
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(PrismaticRadius.pill)
    val bg by animateColorAsState(
        targetValue = if (selected) c.mint else c.glassFillElevated.copy(alpha = if (c.isDark) 0.72f else 0.84f),
        animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
        label = "sChipBg"
    )
    val border by animateColorAsState(
        targetValue = if (isFocused && !selected) c.mint else if (selected) c.mint else c.glassRimTop,
        animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
        label = "sChipEdge"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.onMint else c.ink,
        animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
        label = "sChipFg"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = PrismaticSize.touchMinimum)
            .clip(shape)
            .background(bg)
            .border(if (isFocused) 2.dp else 1.dp, if (isFocused && selected) c.onMint.copy(alpha = 0.7f) else border, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .then(
                if (radio) Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)
                else Modifier.clickable(role = Role.Button, onClick = onClick)
            )
            .padding(horizontal = 14.dp, vertical = PrismaticSpace.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 13.sp,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StudioSegmentedControl(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val reducedMotion = rememberReducedMotion()
    val safeOptions = options.ifEmpty { return }
    val selectedIndex = safeOptions.indexOf(selected).coerceAtLeast(0)
    val requesters = remember(safeOptions.size) { List(safeOptions.size) { FocusRequester() } }
    val gapDp = PrismaticSpace.xs
    var focusedIndex by remember { androidx.compose.runtime.mutableIntStateOf(-1) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PrismaticRadius.control))
            .background(c.ambientBase.copy(alpha = if (c.isDark) 0.45f else 0.55f))
            .border(1.dp, glassRimBrush(c), RoundedCornerShape(PrismaticRadius.control))
            .padding(gapDp)
            .selectableGroup()
    ) {
        val innerWidthDp = maxWidth.value
        val itemWidth = MotionPolicy.segmentedItemWidthDp(safeOptions.size, innerWidthDp, gapDp.value).dp
        val targetOffset = MotionPolicy.segmentedIndicatorOffsetDp(
            index = selectedIndex,
            count = safeOptions.size,
            trackInnerWidthDp = innerWidthDp,
            gapDp = gapDp.value
        ).dp
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = MotionPolicy.dpSettleSpec(reducedMotion),
            label = "segPillOffset"
        )

        // Anchored sliding pill indicator (Cosmos 1463945321)
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(animatedOffset.roundToPx(), 0) }
                .width(itemWidth)
                .height(PrismaticSize.touchMinimum)
                .clip(RoundedCornerShape(PrismaticRadius.chip))
                .background(c.mint)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gapDp)
        ) {
            safeOptions.forEachIndexed { idx, option ->
                val isSel = idx == selectedIndex
                val isFocused = idx == focusedIndex
                val fg by animateColorAsState(
                    targetValue = if (isSel) c.onMint else c.sub,
                    animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
                    label = "segFg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(PrismaticSize.touchMinimum)
                        .clip(RoundedCornerShape(PrismaticRadius.chip))
                        .then(
                            if (isFocused) Modifier.border(
                                width = 2.dp,
                                color = if (isSel) c.onMint.copy(alpha = 0.7f) else c.mint,
                                shape = RoundedCornerShape(PrismaticRadius.chip)
                            ) else Modifier
                        )
                        .focusRequester(requesters[idx])
                        .androidxFocusRingTracker(
                            onFocusChange = { focused -> focusedIndex = if (focused) idx else if (focusedIndex == idx) -1 else focusedIndex },
                            onArrowLeft = {
                                val prev = MotionPolicy.prevCarouselIndex(idx, safeOptions.size)
                                if (prev != idx) {
                                    requesters[prev].requestFocus()
                                    onSelect(safeOptions[prev])
                                }
                            },
                            onArrowRight = {
                                val next = MotionPolicy.nextCarouselIndex(idx, safeOptions.size)
                                if (next != idx) {
                                    requesters[next].requestFocus()
                                    onSelect(safeOptions[next])
                                }
                            }
                        )
                        .selectable(isSel, role = Role.RadioButton) { onSelect(option) }
                        .padding(horizontal = PrismaticSpace.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun Modifier.androidxFocusRingTracker(
    onFocusChange: (Boolean) -> Unit,
    onArrowLeft: () -> Unit,
    onArrowRight: () -> Unit
): Modifier = this
    .onFocusChanged { onFocusChange(it.isFocused) }
    .onPreviewKeyEvent { ev ->
        if (ev.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) {
            when (ev.key) {
                androidx.compose.ui.input.key.Key.DirectionLeft -> {
                    onArrowLeft(); true
                }
                androidx.compose.ui.input.key.Key.DirectionRight -> {
                    onArrowRight(); true
                }
                else -> false
            }
        } else false
    }

@Composable
fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = PrismaticSize.touchMinimum)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = PrismaticSpace.md)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = c.ink)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(PrismaticSpace.xs / 2))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = c.sub)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onMint,
                checkedTrackColor = c.mint,
                uncheckedThumbColor = c.sub,
                uncheckedTrackColor = c.surfaceElevated,
                uncheckedBorderColor = c.outlineStrong
            )
        )
    }
}

@Composable
fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    onChangeStarted: (() -> Unit)? = null
) {
    val c = LocalStudioColors.current
    var editing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = c.sub)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = c.ink
            )
        }
        Slider(
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = valueText
            },
            value = value,
            onValueChange = {
                if (!editing) { editing = true; onChangeStarted?.invoke() }
                onValueChange(it)
            },
            valueRange = valueRange,
            onValueChangeFinished = { editing = false; onValueChangeFinished?.invoke() },
            colors = SliderDefaults.colors(
                thumbColor = c.mint,
                activeTrackColor = c.mint,
                inactiveTrackColor = c.edge
            )
        )
    }
}

@Composable
fun StudioBannerCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.card)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        c.bannerStart.copy(alpha = if (c.isDark) 0.80f else 0.90f),
                        c.glassFillBottom
                    )
                )
            )
            .border(1.dp, glassRimBrush(c), shape)
            .padding(PrismaticSpace.lg)
    ) {
        // Reserve room for the close action as well as the primary action.
        val stackVertically = maxWidth < (if (onDismiss != null) 440.dp else 360.dp) || fontScale >= 1.2f
        if (stackVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(PrismaticRadius.chip))
                            .background(c.iconBadgeBg)
                            .border(1.dp, c.mint.copy(alpha = 0.28f), RoundedCornerShape(PrismaticRadius.chip)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = c.mint, modifier = Modifier.size(21.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = c.sub)
                    }
                    if (onDismiss != null) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(PrismaticSize.touchMinimum)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = c.sub, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                StudioChip(label = buttonLabel, selected = false, onClick = onButtonClick, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(PrismaticRadius.chip))
                        .background(c.iconBadgeBg)
                        .border(1.dp, c.mint.copy(alpha = 0.28f), RoundedCornerShape(PrismaticRadius.chip)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = c.mint, modifier = Modifier.size(21.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Spacer(Modifier.height(2.dp))
                    Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = c.sub)
                }
                StudioChip(label = buttonLabel, selected = false, onClick = onButtonClick)
                if (onDismiss != null) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(PrismaticSize.touchMinimum)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = c.sub, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StudioEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.hero)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glassFillBrush(c))
            .border(1.dp, glassRimBrush(c), shape)
            .padding(horizontal = PrismaticSpace.xl, vertical = PrismaticSpace.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(PrismaticRadius.card))
                .background(c.iconBadgeBg)
                .border(1.dp, c.mint.copy(alpha = 0.28f), RoundedCornerShape(PrismaticRadius.card)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = c.mint, modifier = Modifier.size(PrismaticSize.icon + 2.dp))
        }
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = c.ink, textAlign = TextAlign.Center)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = c.sub, textAlign = TextAlign.Center)
        Spacer(Modifier.height(PrismaticSpace.xs))
        StudioPrimaryButton(text = buttonLabel, onClick = onButtonClick, minHeight = PrismaticSize.touchMinimum)
    }
}

@Composable
fun PaletteDotRow(colors: List<Int>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        colors.forEach { argb ->
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            )
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    trailingActionLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    val c = LocalStudioColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = c.ink,
            modifier = Modifier.weight(1f, fill = false).semantics { heading() }
        )
        when {
            trailingActionLabel != null && onTrailingClick != null -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(PrismaticRadius.pill))
                        .clickable(role = Role.Button, onClick = onTrailingClick)
                        .defaultMinSize(minHeight = PrismaticSize.touchMinimum)
                        .padding(horizontal = PrismaticSpace.sm, vertical = PrismaticSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = trailingActionLabel.removeSuffix(" →").removeSuffix("→").trim(),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.mint,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = c.mint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            trailing != null -> {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.sub
                )
            }
        }
    }
}

@Composable
fun SpacerW(dp: Dp) {
    Spacer(Modifier.width(dp))
}

/**
 * Shared Pool 1649654424 carousel controls: accessible 48dp Prev/Next buttons +
 * anchored animated mint pill dots that snap immediately under reduced motion.
 */
@Composable
fun MotionCarouselControls(
    currentIndex: Int,
    count: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    prevContentDescription: String = "Previous item",
    nextContentDescription: String = "Next item"
) {
    if (count <= 1) return
    val c = LocalStudioColors.current
    val reducedMotion = rememberReducedMotion()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onSelect(MotionPolicy.prevCarouselIndex(currentIndex, count)) },
            enabled = currentIndex > 0,
            modifier = Modifier.defaultMinSize(
                minWidth = PrismaticSize.touchMinimum,
                minHeight = PrismaticSize.touchMinimum
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = prevContentDescription,
                tint = if (currentIndex > 0) c.ink else c.sub.copy(alpha = 0.4f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 0 until count) {
                val isCur = idx == currentIndex
                val dotW by animateDpAsState(
                    targetValue = if (isCur) 22.dp else 8.dp,
                    animationSpec = MotionPolicy.dpSettleSpec(reducedMotion),
                    label = "sharedDotW"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isCur) c.mint else c.edge,
                    animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
                    label = "sharedDotCol"
                )
                val itemLabel = labels.getOrElse(idx) { "Item ${idx + 1}" }
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(dotW)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clickable(role = Role.Button) { onSelect(idx) }
                        .semantics {
                            contentDescription = itemLabel
                            selected = isCur
                        }
                )
            }
        }

        IconButton(
            onClick = { onSelect(MotionPolicy.nextCarouselIndex(currentIndex, count)) },
            enabled = currentIndex < count - 1,
            modifier = Modifier.defaultMinSize(
                minWidth = PrismaticSize.touchMinimum,
                minHeight = PrismaticSize.touchMinimum
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = nextContentDescription,
                tint = if (currentIndex < count - 1) c.ink else c.sub.copy(alpha = 0.4f)
            )
        }
    }
}

/**
 * Compact Dark | Light segmented quick toggle matching the Timtim prototype header.
 */
@Composable
fun StudioQuickModeToggle(
    appearance: AppAppearance,
    onSelect: (AppAppearance) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val selected = if (c.isDark) "Dark" else "Light"
    StudioSegmentedControl(
        options = listOf("Dark", "Light"),
        selected = selected,
        onSelect = { label -> onSelect(if (label == "Dark") AppAppearance.DARK else AppAppearance.LIGHT) },
        modifier = modifier
    )
}

/**
 * Gradient Glascend Pro banner matching the prototype. Strictly preview-only — zero fabricated pricing or billing flow.
 */
@Composable
fun StudioProBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.card)
    val gradient = Brush.linearGradient(
        colors = listOf(c.proGradientStart, c.proGradientMid, c.proGradientEnd)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(gradient)
            .border(1.dp, Color.White.copy(alpha = 0.32f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.md),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Glascend Pro",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = "Preview upcoming materials, themes and builder expansions — no charges.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}

/**
 * Size pill badge ("4×2", "4×1", "2×2") displayed beside widget titles in Library and My Widgets.
 */
@Composable
fun StudioSizeTag(
    sizeLabel: String,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.pill)
    Text(
        text = sizeLabel.replace('x', '×'),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = c.onPrimaryContainer,
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(c.primaryContainer)
            .border(1.dp, c.mint.copy(alpha = 0.55f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}
