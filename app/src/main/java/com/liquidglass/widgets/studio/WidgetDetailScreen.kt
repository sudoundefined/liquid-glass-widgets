package com.liquidglass.widgets.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.core.data.WidgetCatalogEntry
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSegmentedControl
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview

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

    var selectedSize by remember(entry.id) { mutableStateOf(entry.supportedSizes.firstOrNull() ?: "2×2") }
    var selectedMaterial by remember(entry.id, glassConfig.glassMaterial) { mutableStateOf(glassConfig.glassMaterial) }
    var selectedWallKey by remember(entry.id, glassConfig.proceduralWallpaperId) {
        mutableStateOf(ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId).collectionKey)
    }

    val activeWall = remember(selectedWallKey) { ProceduralWallpaperGenerator.findByKey(selectedWallKey) }
    val installedIds = remember(entry.providerClass) {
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

    val previewHeight = when (selectedSize) {
        "4×1" -> 112.dp
        "4×2" -> 168.dp
        "4×4" -> 236.dp
        else -> 184.dp
    }
    val previewMaxWidth = when (selectedSize) {
        "2×2" -> 210.dp
        else -> 420.dp
    }
    val opacityPct = (selectedMaterial.defaultOpacity() * 100f).toInt().coerceIn(10, 85)
    val blurDp = selectedMaterial.defaultBlurDp().coerceIn(0, 40)

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = entry.title,
            subtitle = "${entry.category.label} · ${entry.sizeLabel}",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = PrismaticSize.screenPadding, end = PrismaticSize.screenPadding, bottom = PrismaticSpace.xxl),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            // Live interactive preview over selected mesh wallpaper
            item {
                StudioCard {
                    MeshWallpaperSurface(
                        wallpaperKey = activeWall.collectionKey,
                        cornerRadius = PrismaticRadius.widgetPreview,
                        contentPadding = PaddingValues(PrismaticSpace.lg),
                        previewWidth = 520,
                        previewHeight = 280,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassSurface(
                                cornerRadius = glassConfig.cornerRadiusDp.dp,
                                opacityPercent = opacityPct,
                                blurDp = blurDp,
                                material = selectedMaterial,
                                lightBackdrop = activeWall.isLight,
                                contentPadding = PaddingValues(PrismaticSpace.sm),
                                modifier = Modifier
                                    .widthIn(max = previewMaxWidth)
                                    .fillMaxWidth()
                                    .height(previewHeight)
                            ) { _, _ ->
                                WidgetLibraryMiniPreview(
                                    widgetId = entry.id,
                                    lightBackdrop = activeWall.isLight || selectedMaterial == GlassMaterial.CLEAR || selectedMaterial == GlassMaterial.PEARL,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (installedIds.isEmpty()) "Preview · Not yet placed" else "${installedIds.size} placed on home screen",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.sub
                        )
                        StudioChip(
                            label = if (isFavorite) "♥ Saved" else "♡ Save",
                            selected = isFavorite,
                            onClick = onToggleFavorite
                        )
                    }
                }
            }

            // Description, data source & permission transparency
            item {
                StudioCard {
                    Text(entry.title, style = MaterialTheme.typography.headlineSmall, color = c.ink)
                    Text(entry.subtitle, style = MaterialTheme.typography.bodyMedium, color = c.sub)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                        item { StudioChip(label = entry.category.label, selected = true, onClick = {}) }
                        item { StudioChip(label = entry.permissionNote, selected = false, onClick = {}) }
                        item { StudioChip(label = entry.dataSourceNote, selected = false, onClick = {}) }
                    }
                }
            }

            // Size selector
            if (entry.supportedSizes.size > 1) {
                item {
                    StudioCard {
                        Text("Preview size", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        StudioSegmentedControl(
                            options = entry.supportedSizes,
                            selected = selectedSize,
                            onSelect = { selectedSize = it }
                        )
                    }
                }
            }

            // Preview material & backdrop tester
            item {
                StudioCard {
                    Text("Test glass material & backdrop", style = MaterialTheme.typography.titleSmall, color = c.ink)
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
                Surface(
                    shape = RoundedCornerShape(PrismaticRadius.card),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.edge),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(PrismaticSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)
                    ) {
                        Text("Placement & interactions", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text(
                            text = "• Tap Add to home screen to open your launcher's pin prompt.\n" +
                                "• If your launcher cancels or does not support pinning, long-press your home screen → Widgets → Glasora.\n" +
                                "• Resize between ${entry.sizeLabel} directly on the launcher.\n" +
                                "• Customise glass material per instance once placed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.sub
                        )
                    }
                }
            }

            // Primary actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                if (installedIds.size > 1) {
                    Spacer(Modifier.height(PrismaticSpace.sm))
                    StudioGhostButton(
                        text = "Manage all ${installedIds.size} instances",
                        onClick = onOpenInstalled,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
