package com.liquidglass.widgets.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.liquidglass.widgets.studio.components.StudioSizeTag
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import com.liquidglass.widgets.studio.components.glassFillBrush
import com.liquidglass.widgets.studio.components.glassRimBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun primaryDisplaySize(entry: WidgetCatalogEntry): String {
    val raw = entry.supportedSizes.firstOrNull()?.replace('×', 'x')?.lowercase() ?: "4x2"
    return when {
        raw.startsWith("2x2") -> "2×2"
        raw.startsWith("4x1") -> "4×1"
        else -> "4×2"
    }
}

/**
 * Mixed-span grid packer matching the Timtim prototype:
 * - When multi-column is disallowed (narrow phone or fontScale >= 1.2f), emit 1 item per row.
 * - Otherwise, pair consecutive 2×2 cards side-by-side and give 4×2 / 4×1 cards full-width rows.
 */
internal fun packMixedSpanRows(
    entries: List<WidgetCatalogEntry>,
    allowMultiColumn: Boolean
): List<List<WidgetCatalogEntry>> {
    if (!allowMultiColumn) return entries.map { listOf(it) }
    val rows = mutableListOf<List<WidgetCatalogEntry>>()
    val pendingSquare = mutableListOf<WidgetCatalogEntry>()
    for (entry in entries) {
        if (primaryDisplaySize(entry) == "2×2") {
            pendingSquare.add(entry)
            if (pendingSquare.size == 2) {
                rows.add(pendingSquare.toList())
                pendingSquare.clear()
            }
        } else {
            if (pendingSquare.isNotEmpty()) {
                rows.add(pendingSquare.toList())
                pendingSquare.clear()
            }
            rows.add(listOf(entry))
        }
    }
    if (pendingSquare.isNotEmpty()) {
        rows.add(pendingSquare.toList())
    }
    return rows
}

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
    val allowMultiColumn = LocalDensity.current.fontScale < 1.2f &&
        LocalConfiguration.current.screenWidthDp >= 420
    val currentPairs = remember(currentList, allowMultiColumn) {
        packMixedSpanRows(currentList, allowMultiColumn)
    }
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
            subtitle = pluralStringResource(R.plurals.library_preview_hint, WidgetRegistry.count, WidgetRegistry.count),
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
            // Search + favorites toggle aligned to identical 56dp row height & 16dp radius
            item(key = "searchBar") {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = {
                            Text(
                                "Search widgets",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.sub,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = c.sub, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = if (search.isNotEmpty()) {
                            {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = c.sub, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.ink),
                        shape = RoundedCornerShape(PrismaticRadius.control),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = c.glassFillElevated,
                            unfocusedContainerColor = c.glassFillTop,
                            focusedBorderColor = c.mint,
                            unfocusedBorderColor = c.glassRimTop.copy(alpha = 0.55f),
                            focusedTextColor = c.ink,
                            unfocusedTextColor = c.ink,
                            cursorColor = c.mint
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                    )
                    val favShape = RoundedCornerShape(PrismaticRadius.control)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(favShape)
                            .background(if (favoritesOnly) c.favoritePink.copy(alpha = 0.16f) else c.glassFillTop)
                            .border(
                                width = 1.dp,
                                color = if (favoritesOnly) c.favoritePink else c.glassRimTop.copy(alpha = 0.55f),
                                shape = favShape
                            )
                            .clickable(role = Role.Button) {
                                favoritesOnly = !favoritesOnly
                                if (favoritesOnly) category = WidgetCategory.ALL
                            }
                            .semantics {
                                selected = favoritesOnly
                                contentDescription = "Filter favorites"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (favoritesOnly) c.favoritePink else c.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Category FilterChips
            item(key = "categoryChips") {
                LazyRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                ) {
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
                    trailing = "${currentList.size}"
                )
            }

            // Mixed-span virtualized rows (2×2 pairs, full-width 4×2 / 4×1; single-column on narrow/large text)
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
                    val isWideSingle = pair.size == 1 && allowMultiColumn && primaryDisplaySize(pair[0]) != "2×2"
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                    ) {
                        pair.forEach { entry ->
                            WidgetLibraryTile(
                                entry = entry,
                                wallKey = activeWall.collectionKey,
                                glassConfig = glassConfig,
                                isFavorite = entry.id in uiPrefs.favoriteWidgetIds,
                                isAdded = installed[entry.id]?.isNotEmpty() ?: (entry.id in uiPrefs.addedWidgetIds),
                                instanceId = installed[entry.id]?.singleOrNull(),
                                isWide = isWideSingle,
                                onToggleFav = { onToggleFavorite(entry.id) },
                                onAdd = { onAddWidget(entry) },
                                onOpenDetail = { onOpenDetail(entry) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                        if (allowMultiColumn && pair.size == 1 && !isWideSingle) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // More categories glass rows
            item(key = "moreCategoriesHeader") {
                Spacer(Modifier.height(PrismaticSpace.xs))
                SectionHeaderRow(title = "More categories")
            }
            items(moreCategories, key = { "more_${it.name}" }) { cat ->
                val rowShape = RoundedCornerShape(PrismaticRadius.control)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(rowShape)
                        .background(glassFillBrush(c))
                        .border(1.dp, glassRimBrush(c), rowShape)
                        .clickable(role = Role.Button) {
                            category = cat
                            favoritesOnly = false
                            search = ""
                        }
                        .padding(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(cat.dotColorHex))
                    )
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = c.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = c.sub,
                        modifier = Modifier.size(20.dp)
                    )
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
    isWide: Boolean = false,
    onOpenDetail: () -> Unit = onAdd
) {
    val c = LocalStudioColors.current
    val cardShape = RoundedCornerShape(PrismaticRadius.card)
    val primarySize = remember(entry) { primaryDisplaySize(entry) }
    val previewHeight = when {
        isWide && primarySize == "4×1" -> 112.dp
        isWide -> 158.dp
        else -> 132.dp
    }
    Column(
        modifier = modifier
            .clip(cardShape)
            .background(glassFillBrush(c))
            .border(1.dp, glassRimBrush(c), cardShape)
            .clickable(role = Role.Button, onClick = onOpenDetail)
            .padding(PrismaticSpace.sm),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            MeshWallpaperSurface(
                wallpaperKey = wallKey,
                cornerRadius = PrismaticRadius.control,
                contentPadding = PaddingValues(PrismaticSpace.sm),
                previewWidth = if (isWide) 520 else 320,
                previewHeight = if (isWide) 220 else 192,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .clearAndSetSemantics { }
            ) {
                WidgetLibraryMiniPreview(
                    widgetId = entry.id,
                    glassConfig = glassConfig,
                    size = primarySize,
                    instanceId = instanceId
                )
            }
            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = PrismaticSpace.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        entry.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    StudioSizeTag(sizeLabel = primarySize)
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${entry.category.label} · ${entry.sizeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isAdded) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(PrismaticRadius.pill))
                                .background(c.primaryContainer.copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                stringResource(R.string.library_on_home),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = c.onPrimaryContainer
                            )
                        }
                    }
                }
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
                shape = RoundedCornerShape(PrismaticRadius.pill),
                color = if (isAdded) c.primaryContainer else c.ctaBg,
                contentColor = if (isAdded) c.onPrimaryContainer else c.ctaFg,
                border = if (isAdded) BorderStroke(1.dp, c.mint.copy(alpha = 0.40f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PrismaticSize.touchMinimum)
                    .semantics { contentDescription = spoken }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        action,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(PrismaticSize.touchMinimum)
                    .clip(CircleShape)
                    .background(c.glassFillElevated)
                    .border(1.dp, c.glassRimTop.copy(alpha = if (isFavorite) 0.7f else 0.45f), CircleShape)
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
