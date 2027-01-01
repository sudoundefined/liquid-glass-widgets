package com.liquidglass.widgets.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.liquidglass.widgets.core.data.SavedGlassPreset
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioEmptyState
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader

@Composable
fun ThemeManagerScreen(
    uiPrefs: StudioUiPrefs,
    savedPresets: List<SavedGlassPreset>,
    onBack: () -> Unit,
    onApplyTheme: (String) -> Unit,
    onToggleFavoriteWallpaper: (String) -> Unit,
    onOpenSaveModal: () -> Unit,
    onApplyPreset: (SavedGlassPreset) -> Unit,
    onRenamePreset: (SavedGlassPreset) -> Unit,
    onDuplicatePreset: (SavedGlassPreset) -> Unit,
    onSharePreset: (SavedGlassPreset) -> Unit,
    onDeletePreset: (SavedGlassPreset) -> Unit,
    onOpenWallpapers: () -> Unit = onBack
) {
    val c = LocalStudioColors.current
    val pairedThemes = remember { ProceduralWallpaperGenerator.presets.chunked(2) }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Themes",
            subtitle = "Coordinated materials & wallpapers.",
            showBack = false,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PrismaticSize.screenPadding,
                end = PrismaticSize.screenPadding,
                bottom = PrismaticSpace.md
            ),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            item {
                SectionHeaderRow(
                    title = "Built-in themes",
                    trailing = "${ProceduralWallpaperGenerator.presets.size}"
                )
            }

            items(pairedThemes) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                ) {
                    pair.forEach { preset ->
                        WallpaperCollectionCard(
                            preset = preset,
                            isSelected = uiPrefs.appliedThemeKey == preset.collectionKey,
                            badgeLabel = "Applied",
                            actionLabel = "Apply",
                            isFavorite = preset.collectionKey in uiPrefs.favoriteWallpaperKeys,
                            onSelect = { onApplyTheme(preset.collectionKey) },
                            onToggleFav = { onToggleFavoriteWallpaper(preset.collectionKey) },
                            onApply = { onApplyTheme(preset.collectionKey) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            item {
                StudioGhostButton(
                    text = "Open wallpaper editor",
                    onClick = onOpenWallpapers,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("My presets", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    StudioChip(label = "Save", selected = false, onClick = onOpenSaveModal)
                }
            }

            if (savedPresets.isEmpty()) {
                item {
                    StudioEmptyState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "No saved presets yet",
                        subtitle = "Save the current glass settings to revisit your favorite look in one tap.",
                        buttonLabel = "Save current",
                        onButtonClick = onOpenSaveModal
                    )
                }
            } else {
                items(savedPresets, key = { it.id }) { preset ->
                    PresetCard(
                        preset = preset,
                        onApply = { onApplyPreset(preset) },
                        onRename = { onRenamePreset(preset) },
                        onDuplicate = { onDuplicatePreset(preset) },
                        onShare = { onSharePreset(preset) },
                        onDelete = { onDeletePreset(preset) }
                    )
                }
            }
        }
    }
}
