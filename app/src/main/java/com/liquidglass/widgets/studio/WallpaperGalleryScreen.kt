package com.liquidglass.widgets.studio

import android.app.WallpaperManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.WallpaperPreset
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.PaletteDotRow
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioEmptyState
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioToolTile
import com.liquidglass.widgets.studio.components.glassFillBrush
import com.liquidglass.widgets.studio.components.glassRimBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WallpaperGalleryScreen(
    activeId: String,
    uiPrefs: StudioUiPrefs,
    onSelectForBlur: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenThemes: () -> Unit,
    onOpenWallpaperStudio: () -> Unit = {},
    onOpenSettings: () -> Unit
) {
    val c = LocalStudioColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialSelected = remember(activeId) { ProceduralWallpaperGenerator.findByKey(activeId).collectionKey }
    var selectedWallKey by remember(activeId) { mutableStateOf(initialSelected) }
    var filter by remember { mutableStateOf("All") }

    val filterOptions = remember {
        listOf("All", "Favorites") + ProceduralWallpaperGenerator.presets.map { it.name }
    }

    val filtered = remember(filter, uiPrefs.favoriteWallpaperKeys) {
        ProceduralWallpaperGenerator.presets.filter { preset ->
            when (filter) {
                "All" -> true
                "Favorites" -> preset.collectionKey in uiPrefs.favoriteWallpaperKeys
                else -> preset.name == filter
            }
        }
    }
    val paired = remember(filtered) { filtered.chunked(2) }
    val selectedPreset = remember(selectedWallKey) { ProceduralWallpaperGenerator.findByKey(selectedWallKey) }
    val lavender = if (c.isDark) Color(0xFFD0B8FF) else Color(0xFF6B4FA0)

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Wallpapers",
            subtitle = "Collections & extracted palettes.",
            onOpenSettings = onOpenSettings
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
            // Compact 2-column action tiles with distinct icons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                ) {
                    StudioToolTile(
                        icon = Icons.Rounded.Palette,
                        title = "Mesh Studio",
                        subtitle = "Craft custom gradients",
                        accent = c.mint,
                        onClick = onOpenWallpaperStudio,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    StudioToolTile(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Theme Presets",
                        subtitle = "Coordinated looks",
                        accent = lavender,
                        onClick = onOpenThemes,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                    items(filterOptions, key = { it }) { option ->
                        StudioChip(
                            label = option,
                            selected = filter == option,
                            onClick = { filter = option }
                        )
                    }
                }
            }

            item {
                SectionHeaderRow(
                    title = if (filter == "Favorites") "Favorites" else "Mesh collections",
                    trailing = "${filtered.size}"
                )
            }

            if (paired.isEmpty()) {
                item {
                    StudioEmptyState(
                        icon = Icons.Rounded.FavoriteBorder,
                        title = "No favorites yet",
                        subtitle = "Tap a heart on a wallpaper you love.",
                        buttonLabel = "Browse collections",
                        onButtonClick = { filter = "All" }
                    )
                }
            } else {
                items(paired, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                    ) {
                        pair.forEach { preset ->
                            WallpaperCollectionCard(
                                preset = preset,
                                isSelected = preset.collectionKey == selectedWallKey,
                                badgeLabel = "Selected",
                                actionLabel = "Apply",
                                isFavorite = preset.collectionKey in uiPrefs.favoriteWallpaperKeys,
                                onSelect = { selectedWallKey = preset.collectionKey },
                                onToggleFav = { onToggleFavorite(preset.collectionKey) },
                                onApply = {
                                    selectedWallKey = preset.collectionKey
                                    onSelectForBlur(preset.id)
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Selected wallpaper footer card
            item {
                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(selectedPreset.baseStart))
                                    .border(1.5.dp, c.glassRimTop, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Selected wallpaper", style = MaterialTheme.typography.labelMedium, color = c.sub)
                                Text(selectedPreset.name, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                        ) {
                            StudioGhostButton(
                                text = "Set home",
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.control,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val full = ProceduralWallpaperGenerator.generate(selectedPreset.id, 1080, 2400)
                                                WallpaperManager.getInstance(context).setBitmap(full)
                                                true
                                            }.getOrDefault(false)
                                        }
                                        Toast.makeText(
                                            context,
                                            if (ok) "Applied ${selectedPreset.name} wallpaper" else "Unable to set wallpaper",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                            StudioPrimaryButton(
                                text = "Apply",
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.control,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectForBlur(selectedPreset.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WallpaperCollectionCard(
    preset: WallpaperPreset,
    isSelected: Boolean,
    badgeLabel: String,
    actionLabel: String,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFav: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val cardShape = RoundedCornerShape(PrismaticRadius.card)
    Column(
        modifier = modifier
            .clip(cardShape)
            .background(glassFillBrush(c))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                brush = if (isSelected) androidx.compose.ui.graphics.SolidColor(c.mint) else glassRimBrush(c),
                shape = cardShape
            )
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(PrismaticSpace.sm),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                MeshWallpaperSurface(
                    wallpaperKey = preset.collectionKey,
                    cornerRadius = PrismaticRadius.control,
                    contentPadding = PaddingValues(10.dp),
                    previewWidth = 280,
                    previewHeight = 220,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .clip(RoundedCornerShape(PrismaticRadius.pill))
                                .background(Color(0xC0101A31))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = PrismaticSpace.sm),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    preset.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${preset.modeLabel} · ${preset.recommendedMaterial}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                PaletteDotRow(colors = preset.paletteColors, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(PrismaticSize.touchMinimum)
                    .clip(RoundedCornerShape(PrismaticRadius.chip))
                    .background(c.primaryContainer)
                    .border(1.dp, c.mint.copy(alpha = 0.25f), RoundedCornerShape(PrismaticRadius.chip))
                    .clickable(role = Role.Button, onClick = onApply),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = c.onPrimaryContainer,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(PrismaticSize.touchMinimum)
                    .clip(CircleShape)
                    .background(c.glassFillElevated)
                    .border(1.dp, c.glassRimTop.copy(alpha = 0.5f), CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleFav),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Unfavorite ${preset.name}" else "Favorite ${preset.name}",
                    tint = if (isFavorite) c.favoritePink else c.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
