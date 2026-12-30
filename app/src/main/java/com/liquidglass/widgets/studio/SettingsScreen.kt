package com.liquidglass.widgets.studio

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.liquidglass.widgets.BuildConfig
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.AppAppearance
import com.liquidglass.widgets.core.data.BackupValidator
import com.liquidglass.widgets.core.data.CurrencyRepository
import com.liquidglass.widgets.core.data.GeoCity
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.LiquidGlassBackupPayload
import com.liquidglass.widgets.core.data.StepRepository
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.core.data.UnitsConfig
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSegmentedControl
import com.liquidglass.widgets.studio.components.StudioSwitchRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SettingsScreen(
    glassConfig: GlassStyleConfig,
    unitsConfig: UnitsConfig,
    uiPrefs: StudioUiPrefs,
    prefs: GlassPreferencesRepository,
    onBack: () -> Unit,
    onOpenStudio: () -> Unit,
    onUpdatePrefs: (StudioUiPrefs) -> Unit,
    onUpdateUnits: (UnitsConfig) -> Unit,
    onRecordAppearanceChange: (AppAppearance, Boolean) -> Unit,
    onRestoreAppearance: () -> Unit,
    onRefreshAll: () -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenImportModal: () -> Unit,
    onToast: (String) -> Unit
) {
    val c = LocalStudioColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var openGroups by remember { mutableStateOf(setOf("Appearance", "Widgets & Refresh")) }
    var cityQuery by remember(unitsConfig.cityName) { mutableStateOf(unitsConfig.cityName) }
    var cityResults by remember { mutableStateOf<List<GeoCity>>(emptyList()) }
    var city2Query by remember(unitsConfig.secondaryCityName) { mutableStateOf(unitsConfig.secondaryCityName) }
    var city2Results by remember { mutableStateOf<List<GeoCity>>(emptyList()) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var diagnosticsText by remember { mutableStateOf("") }
    var cacheMb by remember { mutableFloatStateOf(ProceduralWallpaperGenerator.estimatedCacheMb()) }
    var permTick by remember { mutableIntStateOf(0) }
    var pendingBackup by remember { mutableStateOf<LiquidGlassBackupPayload?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = prefs.exportBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        } != null
                    }.getOrDefault(false)
                }
                onToast(if (ok) "Backup JSON exported" else "Unable to export backup")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.use { BackupValidator.readBounded(it) }
                            ?: error("Unable to read backup file")
                        BackupValidator.parseAndValidate(raw).getOrThrow()
                    }
                }
                result.onSuccess { payload -> pendingBackup = payload }
                    .onFailure { err -> onToast(err.message ?: "Invalid backup file") }
            }
        }
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permTick++ }

    LaunchedEffect(Unit) { permTick++ }

    fun toggleGroup(name: String) {
        openGroups = if (name in openGroups) openGroups - name else openGroups + name
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Settings",
            subtitle = "Appearance, widgets & preferences.",
            showBack = true,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Appearance
            item {
                SettingsAccordionGroup(
                    title = "Appearance",
                    subtitle = "${uiPrefs.appearance.label} · ${if (uiPrefs.dynamicColor) "Dynamic" else "Fixed"} · ${glassConfig.glassMaterial.label}",
                    icon = Icons.Rounded.AutoAwesome,
                    expanded = "Appearance" in openGroups,
                    onToggle = { toggleGroup("Appearance") }
                ) {
                    SettingsFieldLabel("App theme")
                    StudioSegmentedControl(
                        options = AppAppearance.entries.map { it.label },
                        selected = uiPrefs.appearance.label,
                        onSelect = { label ->
                            val next = AppAppearance.entries.firstOrNull { it.label == label } ?: AppAppearance.SYSTEM
                            onRecordAppearanceChange(next, uiPrefs.dynamicColor)
                        }
                    )
                    StudioSwitchRow(
                        title = "Dynamic color",
                        subtitle = "Match your wallpaper colors.",
                        checked = uiPrefs.dynamicColor,
                        onCheckedChange = { onRecordAppearanceChange(uiPrefs.appearance, it) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioGhostButton(
                            text = "Accent in Studio",
                            onClick = onOpenStudio,
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Restore previous",
                            onClick = onRestoreAppearance,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Widgets & Refresh
            item {
                val refreshLabel = "${uiPrefs.refreshMinutes}m"
                SettingsAccordionGroup(
                    title = "Widgets & Refresh",
                    subtitle = "${uiPrefs.defaultWidgetSize} · Every $refreshLabel",
                    icon = Icons.Rounded.GridView,
                    expanded = "Widgets & Refresh" in openGroups,
                    onToggle = { toggleGroup("Widgets & Refresh") }
                ) {
                    // Stats strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.bg)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Preview cache", fontSize = 10.sp, color = c.sub)
                            Text(
                                text = String.format(Locale.US, "%.1f MB", cacheMb),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.ink
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                            Text("Registered providers", fontSize = 10.sp, color = c.sub)
                            Text(
                                text = WidgetRegistry.count.toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.ink
                            )
                        }
                    }

                    SettingsFieldLabel("Default widget size")
                    StudioSegmentedControl(
                        options = listOf("AUTO", "2×2", "4×2"),
                        selected = uiPrefs.defaultWidgetSize,
                        onSelect = { onUpdatePrefs(uiPrefs.copy(defaultWidgetSize = it)) }
                    )

                    SettingsFieldLabel("Refresh interval")
                    StudioSegmentedControl(
                        options = listOf("30m", "60m", "120m"),
                        selected = refreshLabel,
                        onSelect = { chosen ->
                            val mins = chosen.removeSuffix("m").toIntOrNull() ?: 30
                            if (uiPrefs.batterySaver && mins < 60) {
                                onToast("Battery saver requires 60m or longer")
                            } else {
                                onUpdatePrefs(uiPrefs.copy(refreshMinutes = mins))
                                SyncWorkers.scheduleAll(context, replace = true)
                            }
                        }
                    )

                    StudioSwitchRow(
                        title = "Battery saver",
                        subtitle = "Lighter optics, sync at least every 60m.",
                        checked = uiPrefs.batterySaver,
                        onCheckedChange = { enabled ->
                            val nextRefresh = if (enabled && uiPrefs.refreshMinutes < 60) 60 else uiPrefs.refreshMinutes
                            onUpdatePrefs(uiPrefs.copy(batterySaver = enabled, refreshMinutes = nextRefresh))
                            SyncWorkers.scheduleAll(context, replace = true)
                        }
                    )
                    if (BuildConfig.SHOW_DEV_TOOLS) {
                        StudioSwitchRow(
                            title = "Pro themes preview",
                            subtitle = "Debug build only toggle.",
                            checked = uiPrefs.proPreview,
                            onCheckedChange = { onUpdatePrefs(uiPrefs.copy(proPreview = it)) }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioGhostButton(
                            text = "Clear cache",
                            onClick = {
                                ProceduralWallpaperGenerator.clearCache()
                                cacheMb = ProceduralWallpaperGenerator.estimatedCacheMb()
                                onToast("Preview cache cleared")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StudioPrimaryButton(
                            text = "Refresh all",
                            minHeight = 42.dp,
                            cornerRadius = 14.dp,
                            onClick = onRefreshAll,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Weather & Location
            item {
                val unitLabel = if (unitsConfig.useFahrenheit) "°F" else "°C"
                SettingsAccordionGroup(
                    title = "Weather & Location",
                    subtitle = "${unitsConfig.cityName} · $unitLabel",
                    icon = Icons.Rounded.WbSunny,
                    expanded = "Weather & Location" in openGroups,
                    onToggle = { toggleGroup("Weather & Location") }
                ) {
                    SettingsFieldLabel("Preferred city")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = cityQuery,
                            onValueChange = { cityQuery = it },
                            placeholder = { Text("Search city", color = c.sub, fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = c.bg,
                                unfocusedContainerColor = c.bg,
                                focusedBorderColor = c.mint,
                                unfocusedBorderColor = c.edge,
                                focusedTextColor = c.ink,
                                unfocusedTextColor = c.ink
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        StudioChip(
                            label = "Find",
                            selected = true,
                            onClick = {
                                scope.launch {
                                    val query = cityQuery
                                    val results = WeatherRepository(context, prefs).searchCities(query)
                                    if (cityQuery == query) {
                                        cityResults = results
                                        if (results.isEmpty()) onToast("No verified city found. Existing location unchanged.")
                                    }
                                }
                            }
                        )
                    }
                    if (cityResults.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(cityResults) { city ->
                                StudioChip(
                                    label = city.displayLabel,
                                    selected = false,
                                    onClick = {
                                        onUpdateUnits(
                                            unitsConfig.copy(
                                                cityName = city.name,
                                                latitude = city.latitude,
                                                longitude = city.longitude,
                                                useGpsLocation = false
                                            )
                                        )
                                        cityQuery = city.name
                                        cityResults = emptyList()
                                    }
                                )
                            }
                        }
                    }

                    SettingsFieldLabel("2nd city (City Compare widget)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = city2Query,
                            onValueChange = { city2Query = it },
                            placeholder = { Text("Optional 2nd city", color = c.sub, fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = c.bg,
                                unfocusedContainerColor = c.bg,
                                focusedBorderColor = c.mint,
                                unfocusedBorderColor = c.edge,
                                focusedTextColor = c.ink,
                                unfocusedTextColor = c.ink
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        StudioChip(
                            label = "Find",
                            selected = unitsConfig.secondaryCityName.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    city2Results = WeatherRepository(context, prefs).searchCities(city2Query)
                                    if (city2Results.isEmpty() && city2Query.isBlank()) {
                                        onUpdateUnits(unitsConfig.copy(secondaryCityName = "", secondaryLat = 0.0, secondaryLon = 0.0))
                                        onToast("Cleared 2nd city")
                                    } else if (city2Results.isEmpty()) {
                                        onToast("No matching city found")
                                    }
                                }
                            }
                        )
                    }
                    if (city2Results.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(city2Results) { city ->
                                StudioChip(
                                    label = city.displayLabel,
                                    selected = false,
                                    onClick = {
                                        onUpdateUnits(
                                            unitsConfig.copy(
                                                secondaryCityName = city.name,
                                                secondaryLat = city.latitude,
                                                secondaryLon = city.longitude
                                            )
                                        )
                                        city2Query = city.name
                                        city2Results = emptyList()
                                        onRefreshWeather()
                                    }
                                )
                            }
                        }
                    }

                    SettingsFieldLabel("Temperature units")
                    StudioSegmentedControl(
                        options = listOf("°C", "°F"),
                        selected = unitLabel,
                        onSelect = { onUpdateUnits(unitsConfig.copy(useFahrenheit = it == "°F")) }
                    )

                    StudioSwitchRow(
                        title = "Wind in mph",
                        subtitle = "Display wind speed in miles per hour.",
                        checked = unitsConfig.useMph,
                        onCheckedChange = { onUpdateUnits(unitsConfig.copy(useMph = it)) }
                    )
                    StudioSwitchRow(
                        title = "GPS auto-location",
                        subtitle = "Detect local city automatically when permitted.",
                        checked = unitsConfig.useGpsLocation,
                        onCheckedChange = { onUpdateUnits(unitsConfig.copy(useGpsLocation = it)) }
                    )
                    StudioGhostButton(
                        text = "Refresh weather",
                        onClick = onRefreshWeather,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 4. Regional Preferences
            item {
                val clockLabel = if (unitsConfig.use24HourClock) "24h" else "12h"
                val pairLabel = "${unitsConfig.baseCurrency} → ${unitsConfig.targetCurrency}"
                SettingsAccordionGroup(
                    title = "Regional Preferences",
                    subtitle = "$clockLabel · $pairLabel",
                    icon = Icons.Rounded.Schedule,
                    expanded = "Regional Preferences" in openGroups,
                    onToggle = { toggleGroup("Regional Preferences") }
                ) {
                    SettingsFieldLabel("Time format")
                    StudioSegmentedControl(
                        options = listOf("12h", "24h"),
                        selected = clockLabel,
                        onSelect = { onUpdateUnits(unitsConfig.copy(use24HourClock = it == "24h")) }
                    )

                    SettingsFieldLabel("Date format")
                    StudioSegmentedControl(
                        options = listOf("EEE, MMM d", "dd/MM/yyyy"),
                        selected = uiPrefs.dateFormat,
                        onSelect = { onUpdatePrefs(uiPrefs.copy(dateFormat = it)) }
                    )

                    SettingsFieldLabel("Base currency (${unitsConfig.baseCurrency})")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CurrencyRepository.supportedCurrencies) { code ->
                            StudioChip(
                                label = code,
                                selected = unitsConfig.baseCurrency == code,
                                onClick = { onUpdateUnits(unitsConfig.copy(baseCurrency = code)) }
                            )
                        }
                    }

                    SettingsFieldLabel("Target currency (${unitsConfig.targetCurrency})")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CurrencyRepository.supportedCurrencies) { code ->
                            StudioChip(
                                label = code,
                                selected = unitsConfig.targetCurrency == code,
                                onClick = { onUpdateUnits(unitsConfig.copy(targetCurrency = code)) }
                            )
                        }
                    }
                }
            }

            // 5. Bedside Mode (LG-013)
            item {
                SettingsAccordionGroup(
                    title = "Bedside Mode",
                    subtitle = uiPrefs.bedsideMode,
                    icon = Icons.Rounded.DarkMode,
                    expanded = "Bedside Mode" in openGroups,
                    onToggle = { toggleGroup("Bedside Mode") }
                ) {
                    Text(
                        text = "Full-screen landscape bedside clock with OLED pixel shift and battery/cached weather display. Screen stays awake only while Bedside Mode is open.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                    Spacer(Modifier.height(8.dp))
                    StudioSegmentedControl(
                        options = listOf("Standard Dim", "Extra Dim"),
                        selected = if (uiPrefs.bedsideMode.equals("Extra Dim", ignoreCase = true)) "Extra Dim" else "Standard Dim",
                        onSelect = { onUpdatePrefs(uiPrefs.copy(bedsideMode = it)) }
                    )
                    Spacer(Modifier.height(10.dp))
                    StudioPrimaryButton(
                        text = "Open Bedside Mode",
                        onClick = {
                            context.startActivity(Intent(context, StandByActivity::class.java))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tip: Add the “Glascend Bedside” tile in Quick Settings for one-swipe launch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                }
            }

            // 6. Backup & Restore
            item {
                SettingsAccordionGroup(
                    title = "Backup & Restore",
                    subtitle = "JSON backup · file & code",
                    icon = Icons.Rounded.SwapVert,
                    expanded = "Backup & Restore" in openGroups,
                    onToggle = { toggleGroup("Backup & Restore") }
                ) {
                    Text(
                        text = "Export preferences as a portable versioned JSON file, restore from a backup file, or paste a shared preset code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioPrimaryButton(
                            text = "Export JSON",
                            minHeight = 42.dp,
                            cornerRadius = 14.dp,
                            onClick = { exportBackupLauncher.launch("glascend-preferences.json") },
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Import JSON",
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StudioGhostButton(
                        text = "Import preset code",
                        onClick = onOpenImportModal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 7. Permissions
            item {
                val sys = remember { SystemStatsProvider(context, prefs) }
                val stepRepo = remember { StepRepository(context, prefs) }
                val nm = remember { context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager }
                val hasLoc = remember(permTick) { isPermissionGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION) }
                val hasBt = remember(permTick) { isPermissionGranted(context, Manifest.permission.BLUETOOTH_CONNECT) }
                val hasAct = remember(permTick) { isPermissionGranted(context, Manifest.permission.ACTIVITY_RECOGNITION) }
                val hasUsage = remember(permTick) { sys.hasUsageStatsPermission() }
                val hasDnd = remember(permTick) { nm.isNotificationPolicyAccessGranted }
                val hasWrite = remember(permTick) { Settings.System.canWrite(context) }
                val hasStepSensor = remember { stepRepo.hasStepSensor() }

                SettingsAccordionGroup(
                    title = "Permissions",
                    subtitle = "Optional access only",
                    icon = Icons.Rounded.Shield,
                    expanded = "Permissions" in openGroups,
                    onToggle = { toggleGroup("Permissions") }
                ) {
                    Text(
                        text = "Permissions for location, Bluetooth and steps are requested only when needed by the native widget.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                    PermissionActionRow("Location", "Auto-detect city for weather & AQI", hasLoc) {
                        runtimePermLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }
                    PermissionActionRow("Bluetooth Connect", "Read earbud & watch battery rings", hasBt) {
                        runtimePermLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                    }
                    PermissionActionRow(
                        "Activity Recognition",
                        if (hasStepSensor) "On-device hardware step counter sensor" else "No hardware step sensor detected on this device",
                        hasAct
                    ) {
                        runtimePermLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
                    }
                    PermissionActionRow("Usage Access", "Screen Time & Data Usage widgets", hasUsage) {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    PermissionActionRow("Do Not Disturb", "One-tap DND in Quick Toggles", hasDnd) {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    PermissionActionRow("Modify System Settings", "One-tap Auto-Rotate toggle", hasWrite) {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                                .setData(Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }

            item {
                SettingsAccordionGroup(
                    title = stringResource(R.string.settings_about_privacy),
                    subtitle = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                    icon = Icons.Rounded.Shield,
                    expanded = "About & Privacy" in openGroups,
                    onToggle = { toggleGroup("About & Privacy") }
                ) {
                    Text(stringResource(R.string.settings_privacy_summary),
                        style = MaterialTheme.typography.bodyMedium, color = c.ink)
                    val linkError = stringResource(R.string.settings_privacy_link_error)
                    if (BuildConfig.PRIVACY_POLICY_URL.isNotBlank()) {
                        StudioPrimaryButton(
                            text = stringResource(R.string.settings_privacy_policy),
                            modifier = Modifier.fillMaxWidth(), minHeight = 48.dp,
                            cornerRadius = 14.dp,
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,
                                    Uri.parse(BuildConfig.PRIVACY_POLICY_URL))) }
                                    .onFailure { onToast(linkError) }
                            }
                        )
                    } else {
                        Text(stringResource(R.string.settings_privacy_unconfigured),
                            style = MaterialTheme.typography.bodySmall, color = c.sub)
                    }
                    if (BuildConfig.SUPPORT_EMAIL.isNotBlank()) {
                        StudioGhostButton(
                            text = stringResource(R.string.settings_support),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO,
                                    Uri.fromParts("mailto", BuildConfig.SUPPORT_EMAIL, null))) }
                                    .onFailure { onToast(linkError) }
                            }
                        )
                    }
                }
            }

            // Local Diagnostics & Redacted Support Report (LG-021)
            item {
                SettingsAccordionGroup(
                    title = "Diagnostics & Report",
                    subtitle = "Redacted local health check",
                    icon = Icons.Rounded.Shield,
                    expanded = "Diagnostics & Report" in openGroups,
                    onToggle = { toggleGroup("Diagnostics & Report") }
                ) {
                    Text(
                        text = "Generates a local, redacted summary of app version, SDK, widget counts, permission flags, and weather sync status. Raw network errors, location coordinates, and personal widget content are omitted. Review before sharing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                    StudioPrimaryButton(
                        text = "Generate redacted report",
                        minHeight = 48.dp,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                val sys = SystemStatsProvider(context, prefs)
                                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                val mgr = android.appwidget.AppWidgetManager.getInstance(context)
                                val pinnedTotal = WidgetRegistry.allProviderClasses.sumOf { cls ->
                                    mgr.getAppWidgetIds(android.content.ComponentName(context, cls)).size
                                }
                                val wx = withContext(Dispatchers.IO) { prefs.getWeatherCache() }
                                val wxStatus = wx.status()
                                val ageMin = if (wx.hasData) ((System.currentTimeMillis() - wx.updatedAtMs) / 60_000L).coerceAtLeast(0L) else -1L
                                val cur = withContext(Dispatchers.IO) { prefs.getCurrencyCache() }
                                val curStatus = cur.status()
                                diagnosticsText = buildString {
                                    appendLine("Glascend Redacted Diagnostics Report")
                                    appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                                    appendLine("Build: ${BuildConfig.BUILD_TYPE} (channel=${if (BuildConfig.APPLICATION_ID.endsWith(".nightly")) "nightly" else "stable"})")
                                    appendLine("Package: ${context.packageName}")
                                    appendLine("Android API: ${android.os.Build.VERSION.SDK_INT} (target ${context.applicationInfo.targetSdkVersion})")
                                    appendLine("Registered widgets: ${WidgetRegistry.count}")
                                    appendLine("Pinned instances: $pinnedTotal")
                                    appendLine("Refresh interval: ${uiPrefs.refreshMinutes}m (batterySaver=${uiPrefs.batterySaver})")
                                    appendLine("Appearance: ${uiPrefs.appearance.name} (dynamicColor=${uiPrefs.dynamicColor})")
                                    appendLine("Glass material: ${glassConfig.glassMaterial.label} / ${glassConfig.finish.label}")
                                    appendLine("Weather state: ${wxStatus.state.name} (${if (wx.hasData) "${ageMin}m old" else "empty"}) | gps=${wx.isGpsResolved} | keySet=${wx.locationKey.isNotBlank()} | errorPresent=${!wx.lastError.isNullOrBlank()}")
                                    appendLine("Currency state: ${curStatus.state.name} | errorPresent=${!cur.lastError.isNullOrBlank()}")
                                    appendLine("2nd city configured: ${unitsConfig.secondaryCityName.isNotBlank()}")
                                    appendLine("Bitmap cache: ${com.liquidglass.widgets.core.glass.GlassBitmapCache.sizeBytes() / 1024} KB / ${com.liquidglass.widgets.core.glass.GlassBitmapCache.MAX_CACHE_BYTES / 1024} KB")
                                    appendLine("Permissions -> locCoarse=${isPermissionGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)}, bt=${isPermissionGranted(context, Manifest.permission.BLUETOOTH_CONNECT)}, act=${isPermissionGranted(context, Manifest.permission.ACTIVITY_RECOGNITION)}, usage=${sys.hasUsageStatsPermission()}, dnd=${nm.isNotificationPolicyAccessGranted}, write=${Settings.System.canWrite(context)}")
                                    appendLine("Attribution -> ${com.liquidglass.widgets.core.data.ExternalApiInfo.WEATHER_ATTRIBUTION}; ${com.liquidglass.widgets.core.data.ExternalApiInfo.CURRENCY_ATTRIBUTION}; ${com.liquidglass.widgets.core.data.ExternalApiInfo.FONTS_ATTRIBUTION}")
                                }.trim()
                                showDiagnosticsDialog = true
                            }
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${com.liquidglass.widgets.core.data.ExternalApiInfo.WEATHER_ATTRIBUTION}\n" +
                            "${com.liquidglass.widgets.core.data.ExternalApiInfo.CURRENCY_ATTRIBUTION}\n" +
                            com.liquidglass.widgets.core.data.ExternalApiInfo.FONTS_ATTRIBUTION,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                }
            }
        }
    }

    if (showDiagnosticsDialog) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            containerColor = c.surface,
            title = { Text("Redacted Diagnostics Report", color = c.ink) },
            text = {
                Text(
                    text = diagnosticsText,
                    color = c.sub,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(diagnosticsText))
                    onToast("Diagnostics report copied")
                    showDiagnosticsDialog = false
                }) { Text("Copy", color = c.mint) }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnosticsDialog = false }) { Text("Close", color = c.sub) }
            }
        )
    }

    pendingBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingBackup = null },
            containerColor = c.surface,
            title = { Text("Restore backup (v${backup.version})", color = c.ink) },
            text = {
                Text(
                    "Theme: ${backup.snapshot.theme} · ${backup.snapshot.material}\n" +
                        "Current location retained · Refresh: ${backup.refreshMinutes}m\n" +
                        "Saved presets: ${backup.presets.size}\n\n" +
                        "Merge keeps existing presets, collections, templates and type defaults; Replace overwrites them. Re-select personal photos and weather city on this device.",
                    color = c.sub,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        prefs.applyBackupPayload(backup, replacePresets = false)
                        SyncWorkers.scheduleAll(context, replace = true)
                        SyncWorkers.enqueueOneTimeWeatherSync(context)
                        SyncWorkers.enqueueOneTimeCurrencySync(context)
                        SyncWorkers.refreshAllWidgets(context)
                        pendingBackup = null
                        onToast("Backup restored (presets merged)")
                    }
                }) { Text("Merge", color = c.mint) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { pendingBackup = null }) { Text("Cancel", color = c.sub) }
                    TextButton(onClick = {
                        scope.launch {
                            prefs.applyBackupPayload(backup, replacePresets = true)
                            SyncWorkers.scheduleAll(context, replace = true)
                            SyncWorkers.refreshAllWidgets(context)
                            pendingBackup = null
                            onToast("Backup restored (presets replaced)")
                        }
                    }) { Text("Replace", color = c.ink) }
                }
            }
        )
    }
}

@Composable
private fun SettingsAccordionGroup(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalStudioColors.current
    val expansionState = stringResource(if (expanded) R.string.settings_expanded else R.string.settings_collapsed)
    Surface(
        shape = RoundedCornerShape(PrismaticRadius.card),
        color = c.surface,
        border = BorderStroke(1.dp, c.edge),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { stateDescription = expansionState }
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(PrismaticSpace.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(PrismaticRadius.chip))
                        .background(c.iconBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = c.mint, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Spacer(Modifier.height(PrismaticSpace.xs / 2))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.sub, maxLines = 1)
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.sub,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = PrismaticSpace.lg, end = PrismaticSpace.lg, bottom = PrismaticSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(c.edge)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsFieldLabel(text: String) {
    val c = LocalStudioColors.current
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = c.sub
    )
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val c = LocalStudioColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Text(subtitle, fontSize = 11.sp, color = c.sub)
        }
        StudioChip(
            label = if (granted) "Granted" else "Allow",
            selected = granted,
            onClick = onAction
        )
    }
}

private fun isPermissionGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
