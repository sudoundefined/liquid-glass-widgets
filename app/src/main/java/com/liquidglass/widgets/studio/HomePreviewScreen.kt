package com.liquidglass.widgets.studio

import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.liquidglass.widgets.R
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.core.data.AppAppearance
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.MotionCarouselControls
import com.liquidglass.widgets.studio.components.MotionPolicy
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioActionPill
import com.liquidglass.widgets.studio.components.StudioBannerCard
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSegmentedControl
import com.liquidglass.widgets.studio.components.StudioToolTile
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import com.liquidglass.widgets.studio.components.glassFillBrush
import com.liquidglass.widgets.studio.components.glassRimBrush
import com.liquidglass.widgets.studio.components.rememberReducedMotion
import kotlinx.coroutines.launch

@Composable
fun HomePreviewScreen(
    glassConfig: GlassStyleConfig,
    uiPrefs: StudioUiPrefs = StudioUiPrefs(),
    prefs: GlassPreferencesRepository? = null,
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
    onOpenPermissions: () -> Unit = {},
    onDismissPermissionsBanner: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val c = LocalStudioColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion() || uiPrefs.batterySaver
    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }
    val opacityPct = (glassConfig.opacity * 100f).toInt().coerceIn(10, 85)
    val blurDp = glassConfig.blurRadiusPx.toInt().coerceIn(0, 40)

    val stepSensor = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER)
    }
    val sys = remember(context, prefs) { prefs?.let { SystemStatsProvider(context, it) } }
    var grantedAccess by remember(context, sys) {
        mutableStateOf(if (sys != null) readAccess(context, sys) else Access.entries.toSet())
    }
    RefreshOnResume {
        if (sys != null) grantedAccess = readAccess(context, sys)
    }
    val missingCore = remember(grantedAccess, stepSensor) {
        missingCoreRuntimeAccess(grantedAccess, stepSensor)
    }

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
            subtitle = stringResource(R.string.app_tagline),
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PrismaticSize.screenPadding,
                end = PrismaticSize.screenPadding,
                bottom = PrismaticSpace.md
            ),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.lg)
        ) {
            // Featured glass hero carousel (flush stage inside glass frame)
            item(key = "hero") {
                StudioCard(
                    contentPadding = PaddingValues(PrismaticSpace.md),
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
                        cornerRadius = PrismaticRadius.control,
                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                        previewWidth = 480,
                        previewHeight = 220,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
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
                                WidgetLibraryMiniPreview(
                                    widgetId = featuredEntries[page].id,
                                    glassConfig = glassConfig,
                                    size = if (featuredEntries[page].id == "battery_rings") "4×2" else null
                                )
                            }
                        }
                    }

                    MotionCarouselControls(
                        currentIndex = pagerState.currentPage,
                        count = featuredEntries.size,
                        labels = featuredEntries.map { it.title },
                        onSelect = ::goToFeatured,
                        prevContentDescription = stringResource(R.string.home_prev_widget),
                        nextContentDescription = stringResource(R.string.home_next_widget)
                    )

                    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = PrismaticSpace.xs)) {
                        val metadata: @Composable (Modifier) -> Unit = { layout ->
                            AnimatedContent(
                                targetState = activeFeatured,
                                transitionSpec = {
                                    if (reducedMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                                    else fadeIn(tween(MotionPolicy.STANDARD_CROSSFADE_MS)) togetherWith fadeOut(tween(140))
                                },
                                modifier = layout,
                                label = "featuredMeta"
                            ) { item ->
                                Column {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.ink
                                    )
                                    Text(
                                        "${item.category.label} · ${item.sizeLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.sub
                                    )
                                }
                            }
                        }
                        val explore: @Composable (Modifier) -> Unit = { layout ->
                            StudioPrimaryButton(
                                modifier = layout,
                                text = stringResource(R.string.home_explore),
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.pill,
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentPadding = PaddingValues(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.sm),
                                onClick = { onOpenDetail(activeFeatured) }
                            )
                        }
                        if (maxWidth < 316.dp || LocalDensity.current.fontScale >= 1.2f) {
                            Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                                metadata(Modifier.fillMaxWidth())
                                explore(Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                metadata(Modifier.weight(1f).padding(end = PrismaticSpace.md))
                                explore(Modifier)
                            }
                        }
                    }
                }
            }

            // Dismissible glass permissions banner for upgraders missing Location / Activity
            if (sys != null && missingCore.isNotEmpty() && !uiPrefs.permissionsBannerDismissed) {
                item(key = "permissionsBanner") {
                    StudioBannerCard(
                        icon = Icons.Rounded.Shield,
                        title = stringResource(R.string.home_widget_access),
                        subtitle = when {
                            missingCore.size > 1 -> "Use local weather and count steps with optional access."
                            Access.LOCATION in missingCore -> "Use your approximate location for weather."
                            else -> "Allow physical activity to count steps."
                        },
                        buttonLabel = "Review",
                        onButtonClick = onOpenPermissions,
                        onDismiss = onDismissPermissionsBanner
                    )
                }
            }

            // Active theme glass strip
            item(key = "activeTheme") {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(activeWall.baseStart))
                                .border(1.5.dp, c.glassRimTop, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Active theme", style = MaterialTheme.typography.labelMedium, color = c.sub)
                            Text(
                                "${glassConfig.glassMaterial.label} · ${glassConfig.finish.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = c.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$opacityPct% opacity · ${blurDp}dp blur",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.sub,
                                maxLines = 1
                            )
                        }
                        StudioChip(label = "Edit", selected = false, onClick = onOpenStudio)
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

            // Primary 2x2 equal-height glass icon grid
            item(key = "primaryTools") {
                val widgetCount = WidgetRegistry.count
                val lavender = if (c.isDark) Color(0xFFD0B8FF) else Color(0xFF6B4FA0)
                Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                    SectionHeaderRow(title = "Studio essentials")
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                    ) {
                        StudioToolTile(
                            icon = Icons.Rounded.AutoAwesome,
                            title = com.liquidglass.widgets.core.GlasoraBrand.STUDIO_NAME,
                            subtitle = "Tune glass optics",
                            accent = c.mint,
                            onClick = onOpenStudio,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        StudioToolTile(
                            icon = Icons.Rounded.GridView,
                            title = "Widget Library",
                            subtitle = "$widgetCount native widgets",
                            accent = c.info,
                            onClick = onOpenWidgets,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                    ) {
                        StudioToolTile(
                            icon = Icons.Rounded.Wallpaper,
                            title = "Wallpapers",
                            subtitle = "Mesh & palettes",
                            accent = lavender,
                            onClick = onOpenWallpapers,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        StudioToolTile(
                            icon = Icons.Rounded.Widgets,
                            title = "My Widgets",
                            subtitle = "Manage placed copies",
                            accent = c.success,
                            onClick = onOpenInstalled,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }

            // Secondary tools as sleek horizontal glass icon pills
            item(key = "moreTools") {
                Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                    SectionHeaderRow(title = "Create & organize")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item { StudioActionPill(Icons.Rounded.Layers, com.liquidglass.widgets.core.GlasoraBrand.STACK_NAME, onOpenSmartStack) }
                        item { StudioActionPill(Icons.Rounded.DashboardCustomize, com.liquidglass.widgets.core.GlasoraBrand.COMPOSE_NAME, onOpenComposer) }
                        item { StudioActionPill(Icons.Rounded.Build, "Custom Builder", onOpenCustomBuilder) }
                        item { StudioActionPill(Icons.Rounded.Style, "Collections", onOpenCollections) }
                        item { StudioActionPill(Icons.Rounded.Palette, "Mesh Studio", onOpenWallpaperStudio) }
                        item { StudioActionPill(Icons.Rounded.Refresh, "Refresh all", onRefreshAll) }
                        item { StudioActionPill(Icons.Rounded.WorkspacePremium, com.liquidglass.widgets.core.GlasoraBrand.PRO_NAME, onOpenPro) }
                    }
                }
            }

            // Recommended widgets
            item(key = "recommended") {
                Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                    SectionHeaderRow(
                        title = "Recommended",
                        trailingActionLabel = "See all",
                        onTrailingClick = onOpenWidgets
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                    ) {
                        RecommendedWidgetTile(
                            title = recommendedDigital.title,
                            meta = "${recommendedDigital.category.label} · ${recommendedDigital.sizeLabel}",
                            widgetId = recommendedDigital.id,
                            wallKey = activeWall.collectionKey,
                            glassConfig = glassConfig,
                            onClick = { onOpenDetail(recommendedDigital) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        RecommendedWidgetTile(
                            title = recommendedWeather.title,
                            meta = "${recommendedWeather.category.label} · ${recommendedWeather.sizeLabel}",
                            widgetId = recommendedWeather.id,
                            wallKey = activeWall.collectionKey,
                            glassConfig = glassConfig,
                            onClick = { onOpenDetail(recommendedWeather) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendedWidgetTile(
    title: String,
    meta: String,
    widgetId: String,
    wallKey: String,
    glassConfig: GlassStyleConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.card)
    Column(
        modifier = modifier
            .clip(shape)
            .background(glassFillBrush(c))
            .border(1.dp, glassRimBrush(c), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(PrismaticSpace.sm)
    ) {
        MeshWallpaperSurface(
            wallpaperKey = wallKey,
            cornerRadius = PrismaticRadius.control,
            contentPadding = PaddingValues(PrismaticSpace.sm),
            previewWidth = 260,
            previewHeight = 200,
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            WidgetLibraryMiniPreview(widgetId = widgetId, glassConfig = glassConfig)
        }
        Spacer(Modifier.height(PrismaticSpace.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = PrismaticSpace.xs)
        )
        Text(
            text = meta,
            style = MaterialTheme.typography.bodySmall,
            color = c.sub,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                start = PrismaticSpace.xs,
                end = PrismaticSpace.xs,
                bottom = PrismaticSpace.xs,
                top = 2.dp
            )
        )
    }
}
