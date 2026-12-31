package com.liquidglass.widgets.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.R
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
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

    val context = LocalContext.current.applicationContext
    var refresh by remember { mutableIntStateOf(0) }
    RefreshOnResume { refresh++ }
    // Pin requests can be cancelled or completed outside the app. Read actual bindings off the UI thread.
    var installed by remember { mutableStateOf<Map<String, List<Int>>>(emptyMap()) }
    LaunchedEffect(refresh, uiPrefs.addedWidgetIds) {
        if (refresh > 0) {
            installed = withContext(Dispatchers.IO) {
                val manager = AppWidgetManager.getInstance(context)
                WidgetRegistry.catalog.mapNotNull { entry ->
                    runCatching {
                        entry.id to manager.getAppWidgetIds(ComponentName(context, entry.providerClass)).toList()
                    }.getOrNull()
                }.toMap()
            }
        }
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
    val columns = if (LocalDensity.current.fontScale >= 1.2f ||
        LocalConfiguration.current.screenWidthDp < 392) 1 else 2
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
            subtitle = stringResource(R.string.library_preview_hint, WidgetRegistry.count),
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
                                glassConfig = glassConfig,
                                isFavorite = entry.id in uiPrefs.favoriteWidgetIds,
                                isAdded = installed[entry.id]?.isNotEmpty() ?: (entry.id in uiPrefs.addedWidgetIds),
                                instanceId = installed[entry.id]?.singleOrNull(),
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
    glassConfig: GlassStyleConfig,
    isFavorite: Boolean,
    isAdded: Boolean,
    instanceId: Int?,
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
            MeshWallpaperSurface(
                wallpaperKey = wallKey,
                cornerRadius = PrismaticRadius.control,
                contentPadding = PaddingValues(8.dp),
                previewWidth = 320,
                previewHeight = 192,
                modifier = Modifier.fillMaxWidth().height(128.dp).clearAndSetSemantics { }
            ) {
                WidgetLibraryMiniPreview(entry.id, glassConfig, instanceId = instanceId)
            }
            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        entry.sizeLabel, style = MaterialTheme.typography.bodySmall,
                        color = c.sub, modifier = Modifier.weight(1f)
                    )
                    if (isAdded) Text(
                        stringResource(R.string.library_on_home),
                        style = MaterialTheme.typography.labelMedium, color = c.success
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val action = stringResource(if (isAdded) R.string.library_add_again else R.string.library_add)
                val spoken = stringResource(
                    if (isAdded) R.string.library_add_another_description else R.string.library_add_description,
                    entry.title
                )
                Surface(
                    onClick = onAdd,
                    shape = RoundedCornerShape(PrismaticRadius.chip),
                    color = c.primaryContainer,
                    contentColor = c.onPrimaryContainer,
                    modifier = Modifier.weight(1f).heightIn(min = PrismaticSize.touchMinimum)
                        .semantics { contentDescription = spoken }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                        Text(action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clearAndSetSemantics { })
                    }
                }
                Box(
                    modifier = Modifier
                        .size(PrismaticSize.touchMinimum)
                        .clip(CircleShape)
                        .background(c.surfaceElevated)
                        .toggleable(value = isFavorite, role = Role.Checkbox) { onToggleFav() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite ${entry.title}",
                        tint = if (isFavorite) c.favoritePink else c.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}
