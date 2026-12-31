package com.liquidglass.widgets.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liquidglass.widgets.core.data.BuiltInCollections
import com.liquidglass.widgets.core.data.CollectionValidator
import com.liquidglass.widgets.core.data.GlasoraCollection
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.WidgetCatalogEntry
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.StudioBannerCard
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import kotlinx.coroutines.launch

/**
 * Glasora Collections (Phase 4): 6 original curated setups + custom save/duplicate/rename
 * + versioned JSON import/export. Clearly states launcher owns final widget placement.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectionsScreen(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onApplyCollectionAppearance: (GlasoraCollection) -> Unit,
    onPinWidget: (WidgetCatalogEntry) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val c = LocalStudioColors.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val customCollections by prefs.customCollectionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val allCollections = remember(customCollections) { BuiltInCollections.all + customCollections }

    var selected by remember { mutableStateOf(BuiltInCollections.all.first()) }
    var renameTarget by remember { mutableStateOf<GlasoraCollection?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Collections",
            subtitle = "Coordinated home-screen looks.",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Full-screen style preview for selected collection
            item {
                MeshWallpaperSurface(
                    wallpaperKey = selected.wallpaperKey,
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(16.dp),
                    previewWidth = 600,
                    previewHeight = 320
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassSurface(
                            cornerRadius = selected.cornerRadiusDp.dp,
                            opacityPercent = selected.opacityPct,
                            blurDp = selected.blurDp,
                            material = selected.material,
                            lightBackdrop = selected.wallpaperKey == "arctic",
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { ink, sub ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(selected.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ink)
                                Text(selected.subtitle, style = MaterialTheme.typography.bodySmall, color = sub)
                                Text(
                                    "${selected.material.label} · ${selected.finish.label} · ${selected.opacityPct}% opacity · ${selected.blurDp}dp blur",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sub
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selected.widgets.forEach { slot ->
                                val entry = WidgetRegistry.resolveByIdOrAlias(slot.widgetId)
                                if (entry != null) {
                                    StudioChip(
                                        label = "${entry.title} ${slot.sizeLabel} · Pin",
                                        selected = false,
                                        onClick = { onPinWidget(entry) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioPrimaryButton(
                            text = "Apply glass theme",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                onApplyCollectionAppearance(selected)
                                onToast("Applied ${selected.name} glass theme & in-app backdrop")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Duplicate",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                scope.launch {
                                    val copy = selected.copy(
                                        id = "col_${System.currentTimeMillis()}",
                                        name = "${selected.name} Copy",
                                        isBuiltIn = false
                                    )
                                    prefs.saveCustomCollections(customCollections + copy)
                                    selected = copy
                                    onToast("Saved ${copy.name}")
                                }
                            }
                        )
                    }
                    val context = androidx.compose.ui.platform.LocalContext.current
                    StudioGhostButton(
                        text = "Set system wallpaper",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = {
                            scope.launch {
                                val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching {
                                        val bmp = com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator.generate(
                                            selected.wallpaperKey, 1080, 2400
                                        )
                                        android.app.WallpaperManager.getInstance(context).setBitmap(bmp)
                                        bmp.recycle()
                                        true
                                    }.getOrDefault(false)
                                }
                                onToast(
                                    if (ok) "System wallpaper set to ${selected.name}"
                                    else "Could not set system wallpaper on this device"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioGhostButton(
                        text = "Save current setup",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = {
                            scope.launch {
                                val custom = GlasoraCollection(
                                    id = "col_${System.currentTimeMillis()}",
                                    name = "My Setup ${customCollections.size + 1}",
                                    subtitle = "Captured from active Studio settings",
                                    wallpaperKey = glassConfig.proceduralWallpaperId ?: "midnight",
                                    material = glassConfig.glassMaterial,
                                    finish = glassConfig.finish,
                                    opacityPct = (glassConfig.opacity * 100).toInt().coerceIn(10, 85),
                                    blurDp = glassConfig.blurRadiusPx.toInt().coerceIn(0, 40),
                                    cornerRadiusDp = glassConfig.cornerRadiusDp.toInt().coerceIn(12, 36),
                                    accentKey = glassConfig.accentKey,
                                    highContrastGlass = glassConfig.highContrastGlass,
                                    isBuiltIn = false,
                                    widgets = BuiltInCollections.all.first().widgets
                                )
                                prefs.saveCustomCollections(customCollections + custom)
                                selected = custom
                                onToast("Saved ${custom.name}")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioGhostButton(
                        text = "Export JSON",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = {
                            clipboard.setText(AnnotatedString(CollectionValidator.exportJson(selected)))
                            onToast("Copied ${selected.name} collection JSON")
                        }
                    )
                    StudioGhostButton(
                        text = "Import",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = { showImportDialog = true }
                    )
                }
            }

            items(allCollections, key = { it.id }) { col ->
                val isSel = col.id == selected.id
                Surface(
                    shape = RoundedCornerShape(PrismaticRadius.card),
                    color = c.glassFillTop,
                    border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) c.mint else c.glassRimTop.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selected = col }
                ) {
                    Row(
                        modifier = Modifier.padding(PrismaticSpace.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (col.isBuiltIn) col.name else "${col.name} · Custom",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                            Text(col.subtitle, style = MaterialTheme.typography.bodySmall, color = c.sub)
                        }
                        if (!col.isBuiltIn) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = {
                                    renameTarget = col
                                    renameText = col.name
                                }) { Text("Rename") }
                                TextButton(onClick = {
                                    scope.launch {
                                        prefs.saveCustomCollections(customCollections.filterNot { it.id == col.id })
                                        if (selected.id == col.id) selected = BuiltInCollections.all.first()
                                        onToast("Deleted ${col.name}")
                                    }
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }

            item {
                StudioBannerCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Launcher controls placement",
                    subtitle = "Applying a collection updates your glass theme & wallpaper. Tap each recommended widget chip above to pin it via your Android launcher.",
                    buttonLabel = "Back",
                    onButtonClick = onBack
                )
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Collection") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(32) },
                    singleLine = true,
                    label = { Text("Collection name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameText.trim()
                    if (clean.isNotEmpty()) {
                        scope.launch {
                            val updated = customCollections.map { if (it.id == target.id) it.copy(name = clean) else it }
                            prefs.saveCustomCollections(updated)
                            if (selected.id == target.id) selected = target.copy(name = clean)
                            renameTarget = null
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Collection JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste exported JSON") },
                    minLines = 4,
                    maxLines = 8
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val res = CollectionValidator.parseAndValidate(importText)
                    res.onSuccess { col ->
                        scope.launch {
                            val unique = col.copy(id = "col_${System.currentTimeMillis()}")
                            prefs.saveCustomCollections(customCollections + unique)
                            selected = unique
                            showImportDialog = false
                            importText = ""
                            onToast("Imported ${unique.name}")
                        }
                    }.onFailure { err ->
                        onToast("Invalid JSON: ${err.message}")
                    }
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } }
        )
    }
}
