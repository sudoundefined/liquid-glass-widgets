package com.liquidglass.widgets.studio

import android.app.WallpaperManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.WallpaperPreset
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.PaletteDotRow
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioBannerCard
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioEmptyState
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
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

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Wallpapers",
            subtitle = "Collections & extracted palettes.",
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StudioBannerCard(
                    icon = Icons.Rounded.Wallpaper,
                    title = "Mesh Wallpaper Studio",
                    subtitle = "Drag anchor nodes, extract photo colors & export PNG.",
                    buttonLabel = "Create",
                    onButtonClick = onOpenWallpaperStudio
                )
            }

            item {
                StudioBannerCard(
                    icon = Icons.Rounded.Wallpaper,
                    title = "Theme presets & bundles",
                    subtitle = "Discover or manage coordinated glass looks.",
                    buttonLabel = "Themes",
                    onButtonClick = onOpenThemes
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    trailing = "${filtered.size} ${if (filtered.size == 1) "wallpaper" else "wallpapers"}"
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                modifier = Modifier.weight(1f)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Selected wallpaper", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            Text(selectedPreset.name, style = MaterialTheme.typography.bodySmall, color = c.sub)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioGhostButton(
                                text = "Set home",
                                minHeight = 40.dp,
                                cornerRadius = 14.dp,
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
                                minHeight = 40.dp,
                                cornerRadius = 14.dp,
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
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = c.surface,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) c.mint else c.edge),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                MeshWallpaperSurface(
                    wallpaperKey = preset.collectionKey,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(10.dp),
                    previewWidth = 280,
                    previewHeight = 220,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clickable(onClick = onSelect)
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xB0101A31))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(badgeLabel, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xA0101A31))
                        .clickable(onClick = onToggleFav),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Unfavorite ${preset.name}" else "Favorite ${preset.name}",
                        tint = if (isFavorite) c.favoritePink else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(preset.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1)
                Text("${preset.modeLabel} · ${preset.recommendedMaterial}", fontSize = 11.sp, color = c.sub, maxLines = 1)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PaletteDotRow(colors = preset.paletteColors)
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.mint,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onApply)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
