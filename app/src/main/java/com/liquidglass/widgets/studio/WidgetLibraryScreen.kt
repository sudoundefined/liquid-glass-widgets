package com.liquidglass.widgets.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.WidgetCatalogEntry
import com.liquidglass.widgets.core.data.WidgetCategory
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioEmptyState
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview

@Composable
fun WidgetLibraryScreen(
    glassConfig: GlassStyleConfig,
    uiPrefs: StudioUiPrefs,
    onToggleFavorite: (String) -> Unit,
    onAddWidget: (WidgetCatalogEntry) -> Unit,
    onOpenDetail: (WidgetCatalogEntry) -> Unit = onAddWidget,
    onOpenSettings: () -> Unit
) {
    val c = LocalStudioColors.current
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(WidgetCategory.TIME) }
    var favoritesOnly by remember { mutableStateOf(false) }

    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }

    val moreCategories = remember(category) {
        WidgetCategory.entries.filter { it != WidgetCategory.ALL && it != category }
    }

    val activeQuery = search.trim()
    val currentList = remember(category, favoritesOnly, activeQuery, uiPrefs.favoriteWidgetIds) {
        WidgetRegistry.filter(
            category = category,
            query = activeQuery,
            favoritesOnly = favoritesOnly,
            favoriteIds = uiPrefs.favoriteWidgetIds
        )
    }
    val columns = if (LocalDensity.current.fontScale >= 1.3f ||
        LocalConfiguration.current.screenWidthDp < 360) 1 else 2
    val currentPairs = remember(currentList, columns) { currentList.chunked(columns) }
    val heading = remember(category, favoritesOnly) {
        when {
            favoritesOnly -> "Favorites"
            category == WidgetCategory.ALL -> "Browse widgets"
            else -> "${category.label} widgets"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Widget Library",
            subtitle = "Browse ${WidgetRegistry.count} native glass widgets.",
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search + favorites filter toggle
            item(key = "searchBar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search widgets", color = c.sub, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = c.surface,
                            unfocusedContainerColor = c.surface,
                            focusedBorderColor = c.mint,
                            unfocusedBorderColor = c.edge,
                            focusedTextColor = c.ink,
                            unfocusedTextColor = c.ink,
                            cursorColor = c.mint
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            favoritesOnly = !favoritesOnly
                            if (favoritesOnly) category = WidgetCategory.ALL
                        },
                        shape = RoundedCornerShape(15.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, if (favoritesOnly) c.favoritePink else c.edge),
                        modifier = Modifier.size(52.dp).semantics { selected = favoritesOnly }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Filter favorites",
                                tint = if (favoritesOnly) c.favoritePink else c.ink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Category FilterChips
            item(key = "categoryChips") {
                LazyRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetCategory.entries, key = { it.name }) { cat ->
                        StudioChip(
                            label = cat.label,
                            radio = true,
                            selected = cat == category && !favoritesOnly,
                            onClick = {
                                category = cat
                                search = ""
                                favoritesOnly = false
                            }
                        )
                    }
                }
            }

            // Result count heading
            item(key = "sectionHeading") {
                SectionHeaderRow(
                    title = heading,
                    trailing = "${currentList.size} ${if (currentList.size == 1) "widget" else "widgets"}"
                )
            }

            // Virtualized 2-column rows so only visible tiles compose and lay out during scroll
            if (currentPairs.isEmpty()) {
                item(key = "emptyState") {
                    StudioEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "No matching widgets",
                        subtitle = "Try another search or category.",
                        buttonLabel = "Show all",
                        onButtonClick = {
                            category = WidgetCategory.ALL
                            search = ""
                            favoritesOnly = false
                        }
                    )
                }
            } else {
                items(
                    items = currentPairs,
                    key = { pair -> pair.joinToString("_") { it.id } }
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { entry ->
                            WidgetLibraryTile(
                                entry = entry,
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                isFavorite = entry.id in uiPrefs.favoriteWidgetIds,
                                isAdded = entry.id in uiPrefs.addedWidgetIds,
                                onToggleFav = { onToggleFavorite(entry.id) },
                                onAdd = { onAddWidget(entry) },
                                onOpenDetail = { onOpenDetail(entry) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size < columns) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // More categories rows
            item(key = "moreCategoriesHeader") {
                Spacer(Modifier.height(4.dp))
                Text("More categories", style = MaterialTheme.typography.titleMedium, color = c.ink, fontSize = 16.sp)
            }
            items(moreCategories, key = { "more_${it.name}" }) { cat ->
                Surface(
                    onClick = {
                        category = cat
                        favoritesOnly = false
                        search = ""
                    },
                    shape = RoundedCornerShape(13.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.edge),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(cat.dotColorHex))
                        )
                        Text(cat.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.ink, modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = c.sub,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetLibraryTile(
    entry: WidgetCatalogEntry,
    wallKey: String,
    lightBackdrop: Boolean,
    isFavorite: Boolean,
    isAdded: Boolean,
    onToggleFav: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDetail: () -> Unit = onAdd
) {
    val c = LocalStudioColors.current
    Surface(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(PrismaticRadius.card),
        color = c.surface,
        border = BorderStroke(1.dp, c.edge),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(PrismaticSpace.sm)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                MeshWallpaperSurface(
                    wallpaperKey = wallKey,
                    cornerRadius = PrismaticRadius.control,
                    contentPadding = PaddingValues(PrismaticSpace.sm),
                    previewWidth = 260,
                    previewHeight = 200,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                        .clearAndSetSemantics { }
                ) {
                    WidgetLibraryMiniPreview(widgetId = entry.id, lightBackdrop = lightBackdrop)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(PrismaticSpace.xs)
                        .size(PrismaticSize.touchMinimum)
                        .clip(CircleShape)
                        .background(Color(0xA0101A31))
                        .toggleable(value = isFavorite, role = Role.Checkbox) { onToggleFav() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite ${entry.title}",
                        tint = if (isFavorite) c.favoritePink else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(PrismaticSpace.sm))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = c.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = PrismaticSpace.xs)
            )
            Spacer(Modifier.height(PrismaticSpace.xs / 2))
            Text(
                text = entry.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.sub,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = PrismaticSpace.xs)
            )
            Spacer(Modifier.height(PrismaticSpace.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PrismaticSpace.xs, vertical = PrismaticSpace.xs / 2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.sizeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.sub,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                StudioPrimaryButton(
                    text = if (isAdded) "✓ Added" else "+ Add",
                    minHeight = PrismaticSize.touchMinimum,
                    modifier = Modifier.semantics { contentDescription = "Add ${entry.title} to home screen" },
                    cornerRadius = PrismaticRadius.chip,
                    contentPadding = PaddingValues(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.xs),
                    onClick = onAdd
                )
            }
        }
    }
}
