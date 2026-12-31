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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liquidglass.widgets.core.data.ComposerSlot
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WidgetCatalogEntry
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import kotlinx.coroutines.launch

@Composable
fun ComposerScreen(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onBack: () -> Unit,
    onPinWidget: (WidgetCatalogEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val c = LocalStudioColors.current
    val savedSlots by prefs.composerSlotsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedWallKey by remember(glassConfig.proceduralWallpaperId) {
        mutableStateOf(ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId).collectionKey)
    }
    val activeWall = remember(selectedWallKey) { ProceduralWallpaperGenerator.findByKey(selectedWallKey) }
    val wallOptions = remember {
        listOf("midnight_glass", "dawn_aurora", "arctic_mist", "sunset_prism", "obsidian_wave")
    }
    val quickAddIds = remember {
        listOf("digital_pill", "current_weather", "battery_rings", "smart_stack", "tasks", "pomodoro", "notes", "shortcuts_dock")
    }

    fun saveSlots(next: List<ComposerSlot>) {
        scope.launch { prefs.saveComposerSlots(next) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = com.liquidglass.widgets.core.GlasoraBrand.COMPOSE_NAME,
            subtitle = "Plan your layout before pinning.",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = PrismaticSize.screenPadding, end = PrismaticSize.screenPadding, bottom = PrismaticSpace.xxl),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            // Honest planning disclaimer
            item {
                Surface(
                    shape = RoundedCornerShape(PrismaticRadius.control),
                    color = c.glassFillTop,
                    border = BorderStroke(1.dp, c.glassRimTop.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Simulated planning layout only — Android launchers control actual home-screen placement. Arrange your plan below, then tap Pin on each card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub,
                        modifier = Modifier.padding(PrismaticSpace.md)
                    )
                }
            }

            // Backdrop picker
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
                    items(wallOptions) { wallId ->
                        val p = ProceduralWallpaperGenerator.findByKey(wallId)
                        StudioChip(
                            label = p.name,
                            selected = p.collectionKey == activeWall.collectionKey,
                            onClick = { selectedWallKey = p.collectionKey }
                        )
                    }
                }
            }

            // Simulated 4-col preview canvas
            item {
                MeshWallpaperSurface(
                    wallpaperKey = activeWall.collectionKey,
                    cornerRadius = PrismaticRadius.hero,
                    contentPadding = PaddingValues(PrismaticSpace.md),
                    previewWidth = 480,
                    previewHeight = 620,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                        if (savedSlots.isEmpty()) {
                            Text(
                                "Add widgets below to preview a planned layout.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (activeWall.isLight) androidx.compose.ui.graphics.Color(0xFF102D46) else androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(PrismaticSpace.lg)
                            )
                        } else {
                            // Pair consecutive 2-col slots side by side; render 4-col slots full width
                            var idx = 0
                            while (idx < savedSlots.size) {
                                val slot = savedSlots[idx]
                                val nextSlot = savedSlots.getOrNull(idx + 1)
                                if (slot.spanCols == 2 && nextSlot != null && nextSlot.spanCols == 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                                    ) {
                                        ComposerSlotPreview(slot, glassConfig, Modifier.weight(1f))
                                        ComposerSlotPreview(nextSlot, glassConfig, Modifier.weight(1f))
                                    }
                                    idx += 2
                                } else {
                                    ComposerSlotPreview(slot, glassConfig, Modifier.fillMaxWidth())
                                    idx += 1
                                }
                            }
                        }
                    }
                }
            }

            // Per-slot management
            item {
                Text("Planned widgets (${savedSlots.size})", style = MaterialTheme.typography.titleMedium, color = c.ink)
            }
            items(savedSlots, key = { it.id }) { slot ->
                val entry = WidgetRegistry.resolveByIdOrAlias(slot.widgetId)
                if (entry != null) {
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                Text("Planned size: ${slot.spanCols}×${slot.spanRows}", style = MaterialTheme.typography.bodySmall, color = c.sub)
                            }
                            StudioPrimaryButton(
                                text = "Pin",
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.chip,
                                contentPadding = PaddingValues(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.xs),
                                onClick = { onPinWidget(entry) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                            StudioGhostButton(
                                text = "Resize",
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.chip,
                                onClick = {
                                    val nextSize = when ("${slot.spanCols}x${slot.spanRows}") {
                                        "2x2" -> 4 to 1
                                        "4x1" -> 4 to 2
                                        else -> 2 to 2
                                    }
                                    saveSlots(savedSlots.map {
                                        if (it.id == slot.id) it.copy(spanCols = nextSize.first, spanRows = nextSize.second) else it
                                    })
                                },
                                modifier = Modifier.weight(1f)
                            )
                            StudioGhostButton(
                                text = "Remove",
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.chip,
                                onClick = { saveSlots(savedSlots.filterNot { it.id == slot.id }) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick add widget picker
            item {
                Spacer(Modifier.height(PrismaticSpace.xs))
                StudioCard {
                    Text("Add widget to plan", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
                        items(quickAddIds) { wid ->
                            val entry = WidgetRegistry.resolveByIdOrAlias(wid)
                            if (entry != null) {
                                StudioChip(
                                    label = "+ ${entry.title}",
                                    selected = false,
                                    onClick = {
                                        val isWide = entry.sizeLabel.startsWith("4")
                                        val newSlot = ComposerSlot(
                                            id = "slot_${System.currentTimeMillis()}_${(10..99).random()}",
                                            widgetId = entry.id,
                                            spanCols = if (isWide) 4 else 2,
                                            spanRows = if (entry.sizeLabel.contains("4×1") && !entry.sizeLabel.contains("4×2")) 1 else 2
                                        )
                                        saveSlots(savedSlots + newSlot)
                                        onToast("Added ${entry.title} to plan")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerSlotPreview(
    slot: ComposerSlot,
    glassConfig: GlassStyleConfig,
    modifier: Modifier = Modifier
) {
    val h = if (slot.spanRows == 1) 76.dp else 118.dp
    WidgetLibraryMiniPreview(
        widgetId = slot.widgetId,
        glassConfig = glassConfig,
        size = "${slot.spanCols}×${slot.spanRows}",
        modifier = modifier.height(h)
    )
}
