package com.liquidglass.widgets.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.core.data.WidgetCatalogEntry
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.MotionPolicy
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSegmentedControl
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import com.liquidglass.widgets.studio.components.rememberReducedMotion
import kotlinx.coroutines.launch

/**
 * Widget Detail screen refined using two 21ar/open-ui interaction references:
 * - Pool 1649654424 (Widget Size Swipe Carousel): anchored preview stage height,
 *   HorizontalPager swipe with crisp settle, Prev/Next keyboard/button controls,
 *   animated pagination pills, and pinned bottom primary CTA.
 * - Cosmos 1463945321 (Theme Switcher): anchored segmented control with sliding pill
 *   indicator and smooth surface/ink crossfade (snapping cleanly under reduced motion).
 */
@Composable
fun WidgetDetailScreen(
    entry: WidgetCatalogEntry,
    glassConfig: GlassStyleConfig,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPinWidget: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenInstalled: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val c = LocalStudioColors.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    val sizes = remember(entry.id) { entry.supportedSizes.ifEmpty { listOf("2×2") } }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { sizes.size })
    val selectedSize = sizes.getOrElse(pagerState.currentPage) { "2×2" }

    var selectedMaterial by remember(entry.id, glassConfig.glassMaterial) { mutableStateOf(glassConfig.glassMaterial) }
    var selectedWallKey by remember(entry.id, glassConfig.proceduralWallpaperId) {
        mutableStateOf(ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId).collectionKey)
    }

    val activeWall = remember(selectedWallKey) { ProceduralWallpaperGenerator.findByKey(selectedWallKey) }
    var refreshId by remember(entry.providerClass) { androidx.compose.runtime.mutableIntStateOf(0) }
    RefreshOnResume { refreshId++ }
    val installedIds = remember(entry.providerClass, refreshId) {
        runCatching {
            AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, entry.providerClass))
                .toList()
        }.getOrDefault(emptyList())
    }

    val quickMaterials = remember {
        listOf(
            GlassMaterial.ADAPTIVE,
            GlassMaterial.CLEAR,
            GlassMaterial.FROSTED,
            GlassMaterial.SMOKED,
            GlassMaterial.CRYSTAL
        )
    }
    val wallOptions = remember {
        listOf("midnight_glass", "dawn_aurora", "arctic_mist", "sunset_prism", "obsidian_wave")
    }

    val testing = selectedMaterial != glassConfig.glassMaterial ||
        selectedWallKey != ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId).collectionKey
    val previewStyle = if (!testing) glassConfig else glassConfig.copy(
        glassMaterial = selectedMaterial, preset = selectedMaterial.toLegacyPreset(),
        opacity = selectedMaterial.defaultOpacity(), blurRadiusPx = selectedMaterial.defaultBlurDp().toFloat(),
        proceduralWallpaperId = activeWall.id, wallpaperUri = null,
        customMeshSpecId = null, customMeshSignature = null
    )

    fun goToPage(target: Int) {
        val safe = target.coerceIn(0, sizes.lastIndex)
        scope.launch {
            if (reducedMotion) pagerState.scrollToPage(safe)
            else pagerState.animateScrollToPage(safe)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && sizes.size > 1) {
                    when (ev.key) {
                        Key.DirectionLeft -> {
                            goToPage(MotionPolicy.prevCarouselIndex(pagerState.currentPage, sizes.size))
                            true
                        }
                        Key.DirectionRight -> {
                            goToPage(MotionPolicy.nextCarouselIndex(pagerState.currentPage, sizes.size))
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        StudioHeader(
            title = entry.title,
            subtitle = "${entry.category.label} · ${entry.sizeLabel}",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = PrismaticSize.screenPadding,
                end = PrismaticSize.screenPadding,
                bottom = PrismaticSpace.lg
            ),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            // Anchored preview stage (Pool 1649654424): fixed outer height prevents vertical jumps
            item {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(
                            targetState = selectedSize,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(snap()) togetherWith fadeOut(snap())
                                } else {
                                    fadeIn(tween(MotionPolicy.STANDARD_CROSSFADE_MS)) togetherWith
                                        fadeOut(tween(140))
                                }
                            },
                            label = "sizeTitleCrossfade"
                        ) { sizeLabel ->
                            Column {
                                Text(
                                    text = "$sizeLabel layout",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.ink
                                )
                                Text(
                                    text = if (installedIds.isEmpty()) "Preview · Not yet placed" else "${installedIds.size} placed on home screen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.sub
                                )
                            }
                        }
                        com.liquidglass.widgets.studio.components.StudioIconButton(
                            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove ${entry.title} from favorites" else "Save ${entry.title} to favorites",
                            tint = if (isFavorite) c.favoritePink else c.ink,
                            onClick = onToggleFavorite
                        )
                    }

                    MeshWallpaperSurface(
                        wallpaperKey = activeWall.collectionKey,
                        cornerRadius = PrismaticRadius.widgetPreview,
                        contentPadding = PaddingValues(vertical = PrismaticSpace.md, horizontal = PrismaticSpace.sm),
                        previewWidth = 520,
                        previewHeight = 280,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(262.dp)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            userScrollEnabled = sizes.size > 1,
                            pageSpacing = PrismaticSpace.md
                        ) { page ->
                            val sizeForPage = sizes[page]
                            val pageHeight = when (sizeForPage) {
                                "4×1" -> 108.dp
                                "4×2" -> 166.dp
                                "4×4" -> 224.dp
                                else -> 178.dp
                            }
                            val pageMaxWidth = if (sizeForPage == "2×2") 204.dp else 400.dp

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .semantics {
                                        stateDescription = "Widget preview size $sizeForPage"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                WidgetLibraryMiniPreview(
                                    widgetId = entry.id,
                                    glassConfig = previewStyle,
                                    size = sizeForPage,
                                    instanceId = installedIds.singleOrNull(),
                                    testMaterial = testing,
                                    modifier = Modifier.widthIn(max = pageMaxWidth).fillMaxWidth().height(pageHeight)
                                )
                            }
                        }
                    }
                    Text(
                        androidx.compose.ui.res.stringResource(com.liquidglass.widgets.R.string.widget_preview_caption),
                        style = MaterialTheme.typography.bodySmall, color = c.sub
                    )

                    // Anchored pagination dots + accessible Prev/Next controls (touch + keyboard)
                    if (sizes.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    goToPage(MotionPolicy.prevCarouselIndex(pagerState.currentPage, sizes.size))
                                },
                                enabled = pagerState.currentPage > 0,
                                modifier = Modifier.defaultMinSize(
                                    minWidth = PrismaticSize.touchMinimum,
                                    minHeight = PrismaticSize.touchMinimum
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous widget size",
                                    tint = if (pagerState.currentPage > 0) c.ink else c.sub.copy(alpha = 0.4f)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                sizes.forEachIndexed { idx, sz ->
                                    val isCur = idx == pagerState.currentPage
                                    val dotW by animateDpAsState(
                                        targetValue = if (isCur) 22.dp else 8.dp,
                                        animationSpec = MotionPolicy.dpSettleSpec(reducedMotion),
                                        label = "pageDotW"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (isCur) c.mint else c.edge,
                                        animationSpec = MotionPolicy.colorCrossfadeSpec(reducedMotion),
                                        label = "pageDotCol"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(8.dp)
                                            .width(dotW)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .clickable(role = Role.Button) { goToPage(idx) }
                                            .semantics {
                                                contentDescription = "Size $sz"
                                                selected = isCur
                                            }
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    goToPage(MotionPolicy.nextCarouselIndex(pagerState.currentPage, sizes.size))
                                },
                                enabled = pagerState.currentPage < sizes.lastIndex,
                                modifier = Modifier.defaultMinSize(
                                    minWidth = PrismaticSize.touchMinimum,
                                    minHeight = PrismaticSize.touchMinimum
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next widget size",
                                    tint = if (pagerState.currentPage < sizes.lastIndex) c.ink else c.sub.copy(alpha = 0.4f)
                                )
                            }
                        }

                        // Synced Cosmos-style sliding segmented control
                        StudioSegmentedControl(
                            options = sizes,
                            selected = selectedSize,
                            onSelect = { chosen ->
                                val idx = sizes.indexOf(chosen)
                                if (idx >= 0) goToPage(idx)
                            }
                        )
                    }
                }
            }

            // Description, data source & permission transparency
            item {
                StudioCard {
                    Text(entry.title, style = MaterialTheme.typography.headlineSmall, color = c.ink)
                    Text(entry.subtitle, style = MaterialTheme.typography.bodyMedium, color = c.sub)
                    Text(
                        listOf(entry.category.label, entry.permissionNote, entry.dataSourceNote).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )

                }
            }

            // Preview material & backdrop tester (Cosmos crossfade)
            item {
                StudioCard {
                    Text("Try a material and backdrop", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Text("Preview only. Save changes in Studio or Configure.", style = MaterialTheme.typography.bodySmall, color = c.sub)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
                        items(quickMaterials) { mat ->
                            StudioChip(
                                label = mat.label,
                                selected = mat == selectedMaterial,
                                onClick = { selectedMaterial = mat }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
                        items(wallOptions) { wallId ->
                            val preset = ProceduralWallpaperGenerator.findByKey(wallId)
                            StudioChip(
                                label = preset.name,
                                selected = preset.collectionKey == activeWall.collectionKey,
                                onClick = { selectedWallKey = preset.collectionKey }
                            )
                        }
                    }
                }
            }

            // Launcher & interaction notes
            item {
                StudioCard {
                    Text("Placement & interactions", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Text(
                        text = "• Swipe the preview, use Prev/Next arrows, or press Left/Right keys to compare sizes.\n" +
                            "• Tap Add to home screen to open your launcher's pin prompt.\n" +
                            "• Resize between ${entry.sizeLabel} directly on your launcher.\n" +
                            "• Animations automatically snap when Android reduced motion is active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                }
            }

            if (installedIds.size > 1) {
                item {
                    StudioGhostButton(
                        text = "Manage all ${installedIds.size} instances",
                        onClick = onOpenInstalled,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Anchored translucent glass bottom CTA bar (Pool 1649654424): stays fixed regardless of scroll/size
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(com.liquidglass.widgets.studio.components.glassFillBrush(c, elevated = true))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(c.glassDivider)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PrismaticSize.screenPadding, vertical = PrismaticSpace.md),
                horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
            ) {
                if (installedIds.isNotEmpty()) {
                    StudioGhostButton(
                        text = "Configure",
                        onClick = {
                            val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, installedIds.first())
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    StudioGhostButton(
                        text = com.liquidglass.widgets.core.GlasoraBrand.STUDIO_NAME,
                        onClick = onOpenStudio,
                        modifier = Modifier.weight(1f)
                    )
                }
                StudioPrimaryButton(
                    text = "Add to home screen",
                    onClick = onPinWidget,
                    modifier = Modifier.weight(1.35f)
                )
            }
        }
    }
}
