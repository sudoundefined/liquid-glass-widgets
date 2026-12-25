package com.liquidglass.widgets.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.GlassWeatherWidgetPreview
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview

@Composable
fun HomePreviewScreen(
    glassConfig: GlassStyleConfig,
    onRefreshAll: () -> Unit,
    onPinWidget: (Class<*>) -> Unit,
    onOpenDetail: (com.liquidglass.widgets.core.data.WidgetCatalogEntry) -> Unit = { onPinWidget(it.providerClass) },
    onOpenInstalled: () -> Unit = {},
    onOpenSmartStack: () -> Unit = {},
    onOpenComposer: () -> Unit = {},
    onOpenCustomBuilder: () -> Unit = {},
    onOpenPro: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
    onOpenStudio: () -> Unit = {},
    onOpenWallpapers: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val c = LocalStudioColors.current
    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }
    val opacityPct = (glassConfig.opacity * 100f).toInt().coerceIn(10, 85)
    val blurDp = glassConfig.blurRadiusPx.toInt().coerceIn(0, 40)

    val recommendedDigital = remember { WidgetRegistry.catalog.firstOrNull { it.id == "digital_pill" } ?: WidgetRegistry.catalog.first() }
    val recommendedWeather = remember { WidgetRegistry.catalog.firstOrNull { it.id == "current_weather" } ?: WidgetRegistry.catalog[1] }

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
            // Featured Smart Stack Card
            item {
                StudioCard {
                    MeshWallpaperSurface(
                        wallpaperKey = activeWall.collectionKey,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(13.dp),
                        previewWidth = 480,
                        previewHeight = 220
                    ) {
                        GlassWeatherWidgetPreview(
                            opacityPercent = opacityPct,
                            blurDp = blurDp,
                            cornerRadius = glassConfig.cornerRadiusDp.dp,
                            material = glassConfig.glassMaterial,
                            lightBackdrop = activeWall.isLight
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("Featured preview", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            Text("Live weather optical glass card", style = MaterialTheme.typography.bodySmall, color = c.sub)
                        }
                        StudioPrimaryButton(
                            text = "Explore →",
                            minHeight = 40.dp,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            onClick = onOpenWidgets
                        )
                    }
                }
            }

            // Active theme card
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
