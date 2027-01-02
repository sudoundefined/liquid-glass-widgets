package com.liquidglass.widgets.studio

import androidx.compose.ui.res.stringResource
import com.liquidglass.widgets.R
import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.liquidglass.widgets.core.data.BackupValidator
import com.liquidglass.widgets.core.data.ConfigHierarchyResolver
import com.liquidglass.widgets.core.data.ConfigSourceTier
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.PendingProfileDraftStore
import com.liquidglass.widgets.core.data.PortableWidgetProfile
import com.liquidglass.widgets.core.data.PortableWidgetProfileCodec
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
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    onDuplicatePinWidget: (WidgetCatalogEntry, Int) -> Unit = { entry, _ -> onPinWidget(entry) },
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit,
    pendingStyle: GlassStyleConfig? = null,
    onStyleApplied: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = LocalStudioColors.current

    var instances by remember { mutableStateOf<List<ManagedWidgetItem>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WidgetCategory.ALL) }
    var reloadTick by remember { mutableIntStateOf(0) }
    RefreshOnResume { reloadTick++ }

    // Save picker targets and pending import draft flag across configuration changes and process death.
    // The validated JSON lives in app-private cache storage to avoid Binder TransactionTooLargeException.
    var profileTargetId by rememberSaveable { mutableIntStateOf(-1) }
    var profileTargetType by rememberSaveable { mutableStateOf("") }
    var exportContent by rememberSaveable { mutableStateOf(false) }
    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    var profileBusy by remember { mutableStateOf(false) }
    var hasPendingImportDraft by rememberSaveable { mutableStateOf(false) }
    var importedProfile by remember { mutableStateOf<PortableWidgetProfile?>(null) }
    var restoreContent by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(hasPendingImportDraft, profileTargetType, profileTargetId) {
        if (hasPendingImportDraft && importedProfile == null) {
            val restored = if (profileTargetId >= 0 && profileTargetType.isNotEmpty()) {
                withContext(Dispatchers.IO) { PendingProfileDraftStore.load(context, profileTargetType) }
            } else {
                withContext(Dispatchers.IO) { PendingProfileDraftStore.clear(context) }
                null
            }
            if (restored != null) {
                importedProfile = restored
            } else {
                hasPendingImportDraft = false
                restoreContent = false
            }
        }
    }

    fun dismissImportDraft() {
        importedProfile = null
        hasPendingImportDraft = false
        restoreContent = false
        scope.launch(Dispatchers.IO) { PendingProfileDraftStore.clear(context) }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val id = profileTargetId
            val type = profileTargetType
            val include = exportContent
            scope.launch {
                profileBusy = true
                try {
                    withContext(Dispatchers.IO) {
                        val raw = PortableWidgetProfileCodec.encode(prefs.exportWidgetProfile(id, type, include))
                        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
                            it.write(raw.toByteArray(Charsets.UTF_8))
                        }
                    }
                    onToast("Widget profile exported")
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    onToast("Could not export profile. Check that the widget and document are available.")
                } finally { profileBusy = false }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val type = profileTargetType
            scope.launch {
                profileBusy = true
                try {
                    val profile = withContext(Dispatchers.IO) {
                        val raw = checkNotNull(context.contentResolver.openInputStream(uri)).use { BackupValidator.readBounded(it) }
                        PortableWidgetProfileCodec.decode(raw)
                    }
                    if (profile.widgetTypeId != type) {
                        withContext(Dispatchers.IO) { PendingProfileDraftStore.clear(context) }
                        hasPendingImportDraft = false
                        importedProfile = null
                        onToast("Choose a profile for the same widget type")
                    } else {
                        withContext(Dispatchers.IO) { PendingProfileDraftStore.save(context, profile) }
                        restoreContent = false
                        hasPendingImportDraft = true
                        importedProfile = profile
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    onToast("Invalid or unreadable widget profile")
                } finally { profileBusy = false }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export widget profile") },
            text = {
                Column {
                    Text("Save this widget's appearance to a JSON file. Photos, custom mesh, location and live state are not exported. External backdrops fall back to built-in glass.")
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(value = exportContent, role = Role.Checkbox, onValueChange = { exportContent = it })) {
                        Checkbox(checked = exportContent, onCheckedChange = null)
                        Text("Include personal label and supported tasks, notes or Stack layout")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showExportDialog = false
                    scope.launch {
                        profileBusy = true
                        try {
                            withContext(Dispatchers.IO) {
                                PortableWidgetProfileCodec.encode(prefs.exportWidgetProfile(profileTargetId, profileTargetType, exportContent))
                            }
                            exportLauncher.launch("glascend-$profileTargetType.json")
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            onToast("Profile cannot be exported; check content size and widget availability")
                        } finally { profileBusy = false }
                    }
                }) { Text("Choose file") }
            },
            dismissButton = { TextButton(onClick = { showExportDialog = false }) { Text("Cancel") } }
        )
    }

    importedProfile?.let { profile ->
        val id = profileTargetId
        val typeTitle = WidgetRegistry.catalog.firstOrNull { it.id == profile.widgetTypeId }?.title.orEmpty()
        AlertDialog(
            onDismissRequest = { dismissImportDraft() },
            title = { Text("Apply $typeTitle profile?") },
            text = {
                Column {
                    Text("Replace appearance and text scale of the selected widget (#$id). The widget background may change; other widgets, global theme, photo-frame content and location settings are unchanged.")
                    if (profile.content != null) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(value = restoreContent, role = Role.Checkbox, onValueChange = { restoreContent = it })) {
                            Checkbox(checked = restoreContent, onCheckedChange = null)
                            Text("Also replace included personal content")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val include = restoreContent
                    dismissImportDraft()
                    scope.launch {
                        profileBusy = true
                        try {
                            prefs.importWidgetProfile(id, profile, include)
                            val entry = WidgetRegistry.catalog.first { it.id == profile.widgetTypeId }
                            SyncWorkers.refreshSingleWidget(context, id, entry.providerClass)
                            reloadTick++
                            onToast("Widget profile applied")
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            onToast("Could not apply profile; check that the selected widget is still placed")
                        } finally { profileBusy = false }
                    }
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { dismissImportDraft() }) { Text("Cancel") } }
        )
    }

    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    fun fmtTs(ts: Long): String = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(timeFmt)

    LaunchedEffect(reloadTick, glassConfig) {
        val mgr = AppWidgetManager.getInstance(context)
        val weather = WeatherRepository(context, prefs).getWeather()
        val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasAct = ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        val hasBt = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        val snapshot = prefs.widgetPreferencesSnapshot()
        val units = snapshot.getUnitsConfig()

        val found = mutableListOf<ManagedWidgetItem>()
        WidgetRegistry.catalog.forEach { entry ->
            val ids = runCatching {
                mgr.getAppWidgetIds(ComponentName(context, entry.providerClass))
            }.getOrDefault(IntArray(0))
            if (ids.isEmpty()) return@forEach
            val typeDefault = snapshot.getTypeDefault(entry.id)
            ids.forEach { id ->
                val override = snapshot.getWidgetOverride(id)
                val resolved = ConfigHierarchyResolver.resolve(override, typeDefault, glassConfig)
                val instWx = if (entry.category == WidgetCategory.WEATHER) {
                    if (!override.instanceCityName.isNullOrBlank()) {
                        val expectedKey = WeatherRepository.locationKeyForInstance(override)
                        prefs.getInstanceWeatherCache(id)?.takeIf { expectedKey != null && it.locationKey == expectedKey }
                    } else {
                        weather
                    }
                } else null

                val badge = when (entry.category) {
                    WidgetCategory.WEATHER -> when {
                        !override.instanceCityName.isNullOrBlank() && WeatherRepository.locationKeyForInstance(override) == null -> "City unverified"
                        override.instanceCityName.isNullOrBlank() && units.useGpsLocation && !hasLoc -> "Permission"
                        instWx != null -> instWx.status().shortBadge
                        else -> "Pending"
                    }
                    WidgetCategory.HEALTH -> if (entry.id == "step_counter" && !hasAct) "Permission" else "On-device"
                    WidgetCategory.SYSTEM -> if (entry.id == "battery_rings" && !hasBt) "Phone only" else "On-device"
                    else -> "Local"
                }

                val reqTs = override.lastRefreshRequestedMs
                val fetchTs = maxOf(override.lastFetchSuccessMs, instWx?.takeIf { it.hasData && it.lastError == null }?.updatedAtMs ?: 0L)
                val renderTs = override.lastRenderSuccessMs
                val parts = buildList {
                    if (reqTs > 0L) add("Req ${fmtTs(reqTs)}")
                    if (fetchTs > 0L) add("Fetch ${fmtTs(fetchTs)}")
                    if (renderTs > 0L) add("Render ${fmtTs(renderTs)}")
                }
                val refreshedLabel = if (parts.isNotEmpty()) parts.joinToString(" · ") else "Not yet rendered"
                found.add(ManagedWidgetItem(id, entry, override, resolved.sourceTier, badge, refreshedLabel))
            }
        }
        instances = found
    }

    val styleTargets = remember(instances) {
        instances.map { item ->
            val label = item.override.customLabel?.takeIf { it.isNotBlank() } ?: item.entry.title
            StyleTarget(item.appWidgetId, item.entry.id, "$label · #${item.appWidgetId}")
        }
    }
    val transfer = rememberStyleTransfer(prefs, styleTargets, onToast) { reloadTick++ }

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
            subtitle = if (pendingStyle != null) "Select a widget to apply the Studio draft" else "${instances.size} active ${if (instances.size == 1) "instance" else "instances"} · ${WidgetRegistry.count} providers",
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
                    items(WidgetCategory.entries, key = { it.name }) { cat ->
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
                            SyncWorkers.enqueueOneTimeCurrencySync(context)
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

            if (pendingStyle == null && instances.isNotEmpty()) {
                item(key = "transfer_styles") {
                    StudioGhostButton(
                        text = stringResource(R.string.pack_transfer),
                        onClick = transfer,
                        enabled = !profileBusy,
                        modifier = Modifier.fillMaxWidth()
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
                        ?: item.entry.title
                    val citySuffix = item.override.instanceCityName?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()

                    Surface(
                        shape = RoundedCornerShape(PrismaticRadius.card),
                        color = c.glassFillTop,
                        border = BorderStroke(1.dp, c.glassRimTop.copy(alpha = 0.45f)),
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
                                        (if (displayName != item.entry.title) "${item.entry.title} · " else "") +
                                            "${item.entry.sizeLabel}$citySuffix · #${item.appWidgetId}",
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

                            WidgetLibraryMiniPreview(
                                widgetId = item.entry.id,
                                glassConfig = glassConfig,
                                instance = item.override,
                                instanceId = item.appWidgetId,
                                modifier = Modifier.fillMaxWidth().height(126.dp)
                            )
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

                            if (item.sourceTier == ConfigSourceTier.WIDGET_TYPE_DEFAULT) {
                                StudioGhostButton(text = "Reset type default", onClick = {
                                    scope.launch {
                                        prefs.clearTypeDefault(item.entry.id)
                                        SyncWorkers.refreshProviders(context, listOf(item.entry.providerClass))
                                        reloadTick++
                                        onToast("Type default cleared; global appearance inherited")
                                    }
                                })
                            }
                            if (pendingStyle != null) {
                                StudioPrimaryButton(
                                    text = "Apply draft here",
                                    minHeight = PrismaticSize.touchMinimum,
                                    onClick = {
                                        scope.launch {
                                            if (com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isOwnedWidget(context, item.appWidgetId, item.entry.providerClass)) {
                                                prefs.updateWidgetOverride(item.appWidgetId) { it.withoutVisualOverrides().copy(visualConfig = pendingStyle) }
                                                SyncWorkers.refreshSingleWidget(context, item.appWidgetId, item.entry.providerClass)
                                                onToast("Applied to $displayName")
                                                onStyleApplied()
                                            }
                                        }
                                    }
                                )
                                StudioGhostButton(text = "Save as default for this type", onClick = {
                                    scope.launch {
                                        prefs.saveTypeDefault(item.entry.id, com.liquidglass.widgets.core.data.WidgetConfigOverride(visualConfig = pendingStyle))
                                        SyncWorkers.refreshProviders(context, listOf(item.entry.providerClass))
                                        onToast("Type default saved; individual overrides retained")
                                        onStyleApplied()
                                    }
                                })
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
                                            prefs.recordRefreshRequested(item.appWidgetId, System.currentTimeMillis())
                                            SyncWorkers.refreshSingleWidget(context, item.appWidgetId, item.entry.providerClass)
                                            if (item.entry.category == WidgetCategory.WEATHER) {
                                                SyncWorkers.enqueueOneTimeWeatherSync(context)
                                            }
                                            reloadTick++
                                            onToast("Refresh requested for $displayName")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (pendingStyle == null && !profileBusy) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    StudioGhostButton(
                                        text = "Export profile",
                                        minHeight = PrismaticSize.touchMinimum,
                                        onClick = {
                                            profileTargetId = item.appWidgetId
                                            profileTargetType = item.entry.id
                                            exportContent = false
                                            showExportDialog = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StudioGhostButton(
                                        text = "Import profile",
                                        minHeight = PrismaticSize.touchMinimum,
                                        onClick = {
                                            profileTargetId = item.appWidgetId
                                            profileTargetType = item.entry.id
                                            importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                StudioGhostButton(
                                    text = "Duplicate & pin",
                                    minHeight = PrismaticSize.touchMinimum,
                                    onClick = {
                                        onDuplicatePinWidget(item.entry, item.appWidgetId)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioGhostButton(
                                    text = "Reset style",
                                    minHeight = PrismaticSize.touchMinimum,
                                    onClick = {
                                        scope.launch {
                                            prefs.updateWidgetOverride(item.appWidgetId) { it.withoutVisualOverrides() }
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
