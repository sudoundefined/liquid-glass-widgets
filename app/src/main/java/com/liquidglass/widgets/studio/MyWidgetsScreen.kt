package com.liquidglass.widgets.studio

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.liquidglass.widgets.core.data.ConfigHierarchyResolver
import com.liquidglass.widgets.core.data.ConfigSourceTier
import com.liquidglass.widgets.core.data.DataState
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.data.WidgetCatalogEntry
import com.liquidglass.widgets.core.data.WidgetCategory
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.components.StudioBannerCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioEmptyState
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class ManagedWidgetItem(
    val appWidgetId: Int,
    val entry: WidgetCatalogEntry,
    val override: WidgetConfigOverride,
    val sourceTier: ConfigSourceTier,
    val dataBadge: String,
    val refreshedLabel: String
)

/**
 * My Widgets 2.0 (Phase 1): comprehensive management surface for all placed instances.
 * Honors launcher boundaries — never claims it can remove or rearrange home-screen widgets directly.
 */
@Composable
fun MyWidgetsScreen(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onBack: () -> Unit,
    onOpenLibrary: () -> Unit,
    onPinWidget: (WidgetCatalogEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = LocalStudioColors.current

    var instances by remember { mutableStateOf<List<ManagedWidgetItem>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WidgetCategory.ALL) }
    var reloadTick by remember { mutableIntStateOf(0) }

    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    LaunchedEffect(reloadTick, glassConfig) {
        val mgr = AppWidgetManager.getInstance(context)
        val weather = prefs.getWeatherCache()
        val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasAct = ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        val hasBt = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        val units = prefs.getUnitsConfig()

        val found = mutableListOf<ManagedWidgetItem>()
        WidgetRegistry.catalog.forEach { entry ->
            val ids = runCatching {
                mgr.getAppWidgetIds(ComponentName(context, entry.providerClass))
            }.getOrDefault(IntArray(0))
            val typeDefault = prefs.getTypeDefault(entry.id)
            ids.forEach { id ->
                val override = prefs.getWidgetOverride(id)
                val resolved = ConfigHierarchyResolver.resolve(override, typeDefault, glassConfig)
                val badge = when (entry.category) {
                    WidgetCategory.WEATHER -> {
                        val instSnap = prefs.getInstanceWeatherCache(id) ?: weather
                        when {
                            units.useGpsLocation && override.instanceCityName.isNullOrBlank() && !hasLoc -> "Permission"
                            instSnap.hasData -> instSnap.status().shortBadge
                            else -> DataState.UNAVAILABLE.name.lowercase().replaceFirstChar { it.uppercase() }
                        }
                    }
                    WidgetCategory.HEALTH -> if (entry.id == "step_counter" && !hasAct) "Permission" else "On-device"
                    WidgetCategory.SYSTEM -> if (entry.id == "battery_rings" && !hasBt) "Phone only" else "Live"
                    else -> "Local"
                }
                val ts = when {
                    override.lastRefreshedMs > 0L -> override.lastRefreshedMs
                    entry.category == WidgetCategory.WEATHER -> (prefs.getInstanceWeatherCache(id) ?: weather).updatedAtMs
                    else -> 0L
                }
                val refreshedLabel = if (ts > 0L) {
                    "Updated ${Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(timeFmt)}"
                } else {
                    "No refresh timestamp"
                }
                found.add(ManagedWidgetItem(id, entry, override, resolved.sourceTier, badge, refreshedLabel))
            }
        }
        instances = found
    }

    val filtered = remember(instances, search, selectedCategory) {
        val q = search.trim().lowercase()
        instances.filter { item ->
            val catOk = selectedCategory == WidgetCategory.ALL || item.entry.category == selectedCategory
            val displayName = item.override.customLabel?.takeIf { it.isNotBlank() } ?: item.entry.title
            val qOk = q.isEmpty() ||
                displayName.lowercase().contains(q) ||
                item.entry.title.lowercase().contains(q) ||
                item.appWidgetId.toString().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "My Widgets",
            subtitle = "${instances.size} active ${if (instances.size == 1) "instance" else "instances"} · ${WidgetRegistry.count} providers",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search placed widgets or #ID…") },
                    singleLine = true,
                    shape = RoundedCornerShape(PrismaticRadius.control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = c.surface,
                        unfocusedContainerColor = c.surface,
                        focusedBorderColor = c.mint,
                        unfocusedBorderColor = c.edge,
                        focusedTextColor = c.ink,
                        unfocusedTextColor = c.ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetCategory.entries) { cat ->
                        val count = if (cat == WidgetCategory.ALL) instances.size else instances.count { it.entry.category == cat }
                        StudioChip(
                            label = if (count > 0) "${cat.label} ($count)" else cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioPrimaryButton(
                        text = "Refresh all (${instances.size})",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = {
                            SyncWorkers.refreshAllWidgets(context)
                            SyncWorkers.enqueueOneTimeWeatherSync(context)
                            reloadTick++
                            onToast("Triggered refresh for ${instances.size} placed widgets")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioGhostButton(
                        text = "+ Add",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = onOpenLibrary
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    StudioEmptyState(
                        icon = Icons.Rounded.Widgets,
                        title = if (instances.isEmpty()) "No widgets placed yet" else "No matching instances",
                        subtitle = if (instances.isEmpty()) {
                            "Pin a widget from the Library to manage its style, city, tasks, and refresh status here."
                        } else {
                            "Try clearing your search or category filter."
                        },
                        buttonLabel = if (instances.isEmpty()) "Open Library" else "Reset filters",
                        onButtonClick = {
                            if (instances.isEmpty()) onOpenLibrary()
                            else {
                                search = ""
                                selectedCategory = WidgetCategory.ALL
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.appWidgetId }) { item ->
                    val displayName = item.override.customLabel?.takeIf { it.isNotBlank() }
                        ?: "${item.entry.title} (#${item.appWidgetId})"
                    val citySuffix = item.override.instanceCityName?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()

                    Surface(
                        shape = RoundedCornerShape(PrismaticRadius.card),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.edge),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(PrismaticSpace.md),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                                    Text(
                                        "${item.entry.title} · ${item.entry.sizeLabel}$citySuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.sub
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (item.sourceTier == ConfigSourceTier.INSTANCE_OVERRIDE) c.mint.copy(alpha = 0.16f) else c.bg
                                ) {
                                    Text(
                                        text = item.sourceTier.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.sourceTier == ConfigSourceTier.INSTANCE_OVERRIDE) c.mint else c.sub,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.dataBadge} · ${item.refreshedLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.sub
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                StudioPrimaryButton(
                                    text = "Edit",
                                    minHeight = PrismaticSize.touchMinimum,
                                    onClick = {
                                        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.appWidgetId)
                                        }
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioGhostButton(
                                    text = "Refresh",
                                    minHeight = PrismaticSize.touchMinimum,
                                    onClick = {
                                        scope.launch {
                                            prefs.saveWidgetOverride(item.appWidgetId, item.override.copy(lastRefreshedMs = System.currentTimeMillis()))
                                            SyncWorkers.refreshSingleWidget(context, item.appWidgetId, item.entry.providerClass)
                                            reloadTick++
                                            onToast("Refreshed $displayName")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                StudioGhostButton(
                                    text = "Duplicate & pin",
                                    minHeight = PrismaticSize.touchMinimum,
                                    onClick = {
                                        onPinWidget(item.entry)
                                        onToast("Pinning another ${item.entry.title} — customize it in Edit after placement")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioGhostButton(
                                    text = "Reset",
                                    minHeight = PrismaticSize.touchMinimum,
                                    onClick = {
                                        scope.launch {
                                            prefs.deleteWidgetOverride(item.appWidgetId)
                                            SyncWorkers.refreshSingleWidget(context, item.appWidgetId, item.entry.providerClass)
                                            reloadTick++
                                            onToast("$displayName reset to inherited theme")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                StudioBannerCard(
                    icon = Icons.Rounded.Widgets,
                    title = "Launcher controls placement",
                    subtitle = "Android launchers control moving and removing placed widgets. Long-press a widget on your home screen (Pixel, One UI, Nova) to resize or remove it.",
                    buttonLabel = "Done",
                    onButtonClick = onBack
                )
            }
        }
    }
}
