package com.liquidglass.widgets.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.AppAppearance
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.GlassBatteryRingPreview
import com.liquidglass.widgets.studio.components.GlassClockWidgetPreview
import com.liquidglass.widgets.studio.components.GlassWeatherWidgetPreview
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.MotionCarouselControls
import com.liquidglass.widgets.studio.components.MotionPolicy
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSegmentedControl
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import com.liquidglass.widgets.studio.components.rememberReducedMotion
import kotlinx.coroutines.launch

@Composable
fun HomePreviewScreen(
    glassConfig: GlassStyleConfig,
    uiPrefs: StudioUiPrefs = StudioUiPrefs(),
    onUpdateAppearance: (AppAppearance) -> Unit = {},
    onRefreshAll: () -> Unit,
    onPinWidget: (Class<*>) -> Unit,
    onOpenDetail: (com.liquidglass.widgets.core.data.WidgetCatalogEntry) -> Unit = { onPinWidget(it.providerClass) },
    onOpenInstalled: () -> Unit = {},
    onOpenSmartStack: () -> Unit = {},
    onOpenComposer: () -> Unit = {},
    onOpenCustomBuilder: () -> Unit = {},
    onOpenPro: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onOpenWallpaperStudio: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
    onOpenStudio: () -> Unit = {},
    onOpenWallpapers: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val c = LocalStudioColors.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion() || uiPrefs.batterySaver
    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }
    val opacityPct = (glassConfig.opacity * 100f).toInt().coerceIn(10, 85)
    val blurDp = glassConfig.blurRadiusPx.toInt().coerceIn(0, 40)

    val recommendedDigital = remember { WidgetRegistry.catalog.firstOrNull { it.id == "digital_pill" } ?: WidgetRegistry.catalog.first() }
    val recommendedWeather = remember { WidgetRegistry.catalog.firstOrNull { it.id == "current_weather" } ?: WidgetRegistry.catalog[1] }
    val recommendedBattery = remember { WidgetRegistry.catalog.firstOrNull { it.id == "battery_rings" } ?: WidgetRegistry.catalog.first() }
    val recommendedStack = remember { WidgetRegistry.catalog.firstOrNull { it.id == "smart_stack" } ?: WidgetRegistry.catalog.first() }
    val featuredEntries = remember {
        listOf(recommendedWeather, recommendedDigital, recommendedBattery, recommendedStack)
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { featuredEntries.size })
    val activeFeatured = featuredEntries.getOrElse(pagerState.currentPage) { recommendedWeather }

    fun goToFeatured(index: Int) {
        val safe = index.coerceIn(0, featuredEntries.lastIndex)
        scope.launch {
            if (reducedMotion) pagerState.scrollToPage(safe)
            else pagerState.animateScrollToPage(safe)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = com.liquidglass.widgets.core.GlasoraBrand.APP_NAME,
            subtitle = com.liquidglass.widgets.core.GlasoraBrand.TAGLINE,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Featured Swipeable Carousel (Pool 1649654424)
            item {
                StudioCard(
                    modifier = Modifier.onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown) {
                            when (ev.key) {
                                Key.DirectionLeft -> {
                                    goToFeatured(MotionPolicy.prevCarouselIndex(pagerState.currentPage, featuredEntries.size))
                                    true
                                }
                                Key.DirectionRight -> {
                                    goToFeatured(MotionPolicy.nextCarouselIndex(pagerState.currentPage, featuredEntries.size))
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                ) {
                    MeshWallpaperSurface(
                        wallpaperKey = activeWall.collectionKey,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                        previewWidth = 480,
                        previewHeight = 220,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                when (page) {
                                    0 -> GlassWeatherWidgetPreview(
                                        opacityPercent = opacityPct,
                                        blurDp = blurDp,
                                        cornerRadius = glassConfig.cornerRadiusDp.dp,
                                        material = glassConfig.glassMaterial,
                                        lightBackdrop = activeWall.isLight,
                                        modifier = Modifier.widthIn(max = 320.dp)
                                    )
                                    1 -> GlassClockWidgetPreview(
                                        opacityPercent = opacityPct,
                                        blurDp = blurDp,
                                        cornerRadius = glassConfig.cornerRadiusDp.dp,
                                        material = glassConfig.glassMaterial,
                                        lightBackdrop = activeWall.isLight,
                                        modifier = Modifier.widthIn(max = 260.dp)
                                    )
                                    2 -> GlassBatteryRingPreview(
                                        opacityPercent = opacityPct,
                                        blurDp = blurDp,
                                        cornerRadius = glassConfig.cornerRadiusDp.dp,
                                        material = glassConfig.glassMaterial,
                                        lightBackdrop = activeWall.isLight,
                                        modifier = Modifier.widthIn(max = 180.dp)
                                    )
                                    else -> LiquidGlassSurface(
                                        cornerRadius = glassConfig.cornerRadiusDp.dp,
                                        opacityPercent = opacityPct,
                                        blurDp = blurDp,
                                        material = glassConfig.glassMaterial,
                                        lightBackdrop = activeWall.isLight,
                                        contentPadding = PaddingValues(10.dp),
                                        modifier = Modifier
                                            .widthIn(max = 260.dp)
                                            .fillMaxWidth()
                                            .height(132.dp)
                                    ) { _, _ ->
                                        WidgetLibraryMiniPreview(
                                            widgetId = "smart_stack",
                                            lightBackdrop = activeWall.isLight,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    MotionCarouselControls(
                        currentIndex = pagerState.currentPage,
                        count = featuredEntries.size,
                        labels = featuredEntries.map { it.title },
                        onSelect = ::goToFeatured,
                        prevContentDescription = "Previous featured widget",
                        nextContentDescription = "Next featured widget"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(
                            targetState = activeFeatured,
                            transitionSpec = {
                                if (reducedMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                                else fadeIn(tween(MotionPolicy.STANDARD_CROSSFADE_MS)) togetherWith fadeOut(tween(140))
                            },
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            label = "featuredMeta"
                        ) { item ->
                            Column {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = c.ink)
                                Text("Swipe to browse · ${item.sizeLabel}", style = MaterialTheme.typography.bodySmall, color = c.sub)
                            }
                        }
                        StudioPrimaryButton(
                            text = "Explore →",
                            minHeight = PrismaticSize.touchMinimum,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            onClick = { onOpenDetail(activeFeatured) }
                        )
                    }
                }
            }

            // Active theme card + Cosmos 1463945321 sliding-pill Appearance switcher
            item {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Active theme", style = MaterialTheme.typography.bodySmall, color = c.sub)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${glassConfig.glassMaterial.label} · ${glassConfig.finish.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                            Text(
                                "$opacityPct% opacity · ${blurDp}dp blur",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.sub
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
                            StudioChip(label = "Installed", selected = false, onClick = onOpenInstalled)
                            StudioChip(label = "Edit", selected = false, onClick = onOpenStudio)
                        }
                    }
                    StudioSegmentedControl(
                        options = AppAppearance.entries.map { it.label },
                        selected = uiPrefs.appearance.label,
                        onSelect = { label ->
                            val picked = AppAppearance.entries.firstOrNull { it.label == label } ?: AppAppearance.SYSTEM
                            onUpdateAppearance(picked)
                        }
                    )
                }
            }

            // Quick tools 2x2 grid
            item {
                val widgetCount = WidgetRegistry.count
                Text("Quick tools", style = MaterialTheme.typography.titleMedium, color = c.ink, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickToolTile(
                            title = com.liquidglass.widgets.core.GlasoraBrand.STUDIO_NAME,
                            subtitle = "Tune your glass",
                            onClick = onOpenStudio,
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolTile(
                            title = "Widget Library",
                            subtitle = "Browse $widgetCount widgets",
                            onClick = onOpenWidgets,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickToolTile(
                            title = "Wallpapers",
                            subtitle = "Explore palettes",
                            onClick = onOpenWallpapers,
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolTile(
                            title = "Refresh widgets",
                            subtitle = "Sync all $widgetCount widgets",
                            onClick = onRefreshAll,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickToolTile(
                            title = com.liquidglass.widgets.core.GlasoraBrand.STACK_NAME,
                            subtitle = "Order rotating slides",
                            onClick = onOpenSmartStack,
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolTile(
                            title = com.liquidglass.widgets.core.GlasoraBrand.COMPOSE_NAME,
                            subtitle = "Plan & pin layout",
                            onClick = onOpenComposer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickToolTile(
                            title = "Custom Builder",
                            subtitle = "Design your own card",
                            onClick = onOpenCustomBuilder,
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolTile(
                            title = com.liquidglass.widgets.core.GlasoraBrand.PRO_NAME,
                            subtitle = "Free tier & roadmap",
                            onClick = onOpenPro,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickToolTile(
                            title = "Collections",
                            subtitle = "6 curated setups",
                            onClick = onOpenCollections,
                            modifier = Modifier.weight(1f)
                        )
                        QuickToolTile(
                            title = "Mesh Studio",
                            subtitle = "Craft custom gradients",
                            onClick = onOpenWallpaperStudio,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Recommended section
            item {
                SectionHeaderRow(
                    title = "Recommended",
                    trailingActionLabel = "See all →",
                    onTrailingClick = onOpenWidgets
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RecommendedWidgetTile(
                        title = recommendedDigital.title,
                        meta = "${recommendedDigital.category.label} · ${recommendedDigital.sizeLabel}",
                        widgetId = recommendedDigital.id,
                        wallKey = activeWall.collectionKey,
                        lightBackdrop = activeWall.isLight,
                        onClick = { onOpenDetail(recommendedDigital) },
                        modifier = Modifier.weight(1f)
                    )
                    RecommendedWidgetTile(
                        title = recommendedWeather.title,
                        meta = "${recommendedWeather.category.label} · ${recommendedWeather.sizeLabel}",
                        widgetId = recommendedWeather.id,
                        wallKey = activeWall.collectionKey,
                        lightBackdrop = activeWall.isLight,
                        onClick = { onOpenDetail(recommendedWeather) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickToolTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(PrismaticRadius.control),
        color = c.surface,
        border = BorderStroke(1.dp, c.edge),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(PrismaticSpace.lg)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1)
            Spacer(Modifier.height(PrismaticSpace.xs))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.sub, maxLines = 1)
        }
    }
}

@Composable
private fun RecommendedWidgetTile(
    title: String,
    meta: String,
    widgetId: String,
    wallKey: String,
    lightBackdrop: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(PrismaticRadius.card),
        color = c.surface,
        border = BorderStroke(1.dp, c.edge),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(PrismaticSpace.sm)) {
            MeshWallpaperSurface(
                wallpaperKey = wallKey,
                cornerRadius = PrismaticRadius.control,
                contentPadding = PaddingValues(PrismaticSpace.sm),
                previewWidth = 260,
                previewHeight = 200,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                WidgetLibraryMiniPreview(widgetId = widgetId, lightBackdrop = lightBackdrop)
            }
            Spacer(Modifier.height(PrismaticSpace.sm))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = c.ink,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = PrismaticSpace.xs)
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = c.sub,
                maxLines = 1,
                modifier = Modifier.padding(start = PrismaticSpace.xs, end = PrismaticSpace.xs, bottom = PrismaticSpace.xs, top = PrismaticSpace.xs / 2)
            )
        }
    }
}
