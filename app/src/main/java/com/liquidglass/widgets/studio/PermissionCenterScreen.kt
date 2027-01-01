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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.glassFillBrush

@Composable
internal fun RefreshOnResume(onResume: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val latest by rememberUpdatedState(onResume)
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) latest()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

internal enum class Access(val title: String, val detail: String, val permission: String? = null) {
    LOCATION("Approximate location", "Find your weather city automatically.", Manifest.permission.ACCESS_COARSE_LOCATION),
    ACTIVITY("Physical activity", "Read steps from a hardware counter.", Manifest.permission.ACTIVITY_RECOGNITION),
    BLUETOOTH("Nearby devices", "Read supported accessory batteries.", Manifest.permission.BLUETOOTH_CONNECT),
    USAGE("Usage access", "Show screen time and data usage."),
    DND("Do Not Disturb", "Control interruptions from Quick Toggles."),
    WRITE("Modify system settings", "Control auto-rotate from Quick Toggles.")
}

internal fun accessIcon(access: Access): ImageVector = when (access) {
    Access.LOCATION -> Icons.Rounded.LocationOn
    Access.ACTIVITY -> Icons.Rounded.DirectionsWalk
    Access.BLUETOOTH -> Icons.Rounded.Bluetooth
    Access.USAGE -> Icons.Rounded.QueryStats
    Access.DND -> Icons.Rounded.DoNotDisturbOn
    Access.WRITE -> Icons.Rounded.Tune
}

/**
 * Pure helper returning optional core runtime accesses (Location + hardware Activity)
 * that are not yet granted. Never requests precise location.
 */
internal fun missingCoreRuntimeAccess(
    granted: Set<Access>,
    hasStepSensor: Boolean
): List<Access> = buildList {
    if (Access.LOCATION !in granted) add(Access.LOCATION)
    if (hasStepSensor && Access.ACTIVITY !in granted) add(Access.ACTIVITY)
}

/** Denied permissions stay individually manageable. Only ask for missing, eligible access. */
internal fun requestableAccess(items: List<Access>, granted: Set<Access>, settingsOnly: Collection<String>) =
    items.distinct().filter { access ->
        access !in granted && access.permission?.let { it !in settingsOnly } == true
    }

internal fun PackageManager.hasBluetoothHardware() =
    hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) || hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

internal fun runtimeAccessList(hasStepSensor: Boolean, hasBluetooth: Boolean = true): List<Access> = buildList {
    add(Access.LOCATION)
    if (hasStepSensor) add(Access.ACTIVITY)
    if (hasBluetooth) add(Access.BLUETOOTH)
}

internal fun specialAccessList(): List<Access> = listOf(Access.USAGE, Access.DND, Access.WRITE)

internal fun readAccess(context: Context, sys: SystemStatsProvider): Set<Access> =
    Access.entries.filterTo(mutableSetOf()) { access ->
        runCatching {
            when (access) {
                Access.USAGE -> sys.hasUsageStatsPermission()
                Access.DND -> context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true
                Access.WRITE -> Settings.System.canWrite(context)
                else -> ContextCompat.checkSelfPermission(context, requireNotNull(access.permission)) == PackageManager.PERMISSION_GRANTED
            }
        }.getOrDefault(false)
    }

internal data class AccessControls(
    val granted: Set<Access>,
    val settingsOnly: Set<String>,
    val request: (Access) -> Unit,
    val requestAllRuntime: (List<Access>) -> Unit,
    val enableLocation: () -> Unit
)

@Composable
internal fun rememberAccessControls(
    prefs: GlassPreferencesRepository,
    onMessage: (String) -> Unit,
    showDenialMessage: Boolean = true,
    onEnableLocation: () -> Unit = {}
): AccessControls {
    val context = LocalContext.current
    val sys = remember(context, prefs) { SystemStatsProvider(context, prefs) }
    var granted by remember(context) { mutableStateOf(readAccess(context, sys)) }
    var denied by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var locationPending by rememberSaveable { mutableStateOf(false) }
    val latestLocation by rememberUpdatedState(onEnableLocation)
    val latestMessage by rememberUpdatedState(onMessage)
    fun refresh() {
        val now = readAccess(context, sys)
        denied = denied.filterNot { name -> now.any { it.permission == name } }
        if (now != granted) {
            if (Access.LOCATION in now && Access.LOCATION !in granted) {
                // Cached RemoteViews alone cannot obtain a new forecast. The worker checks active widget IDs.
                SyncWorkers.enqueueOneTimeWeatherSync(context)
            }
            granted = now
            SyncWorkers.refreshAllWidgets(context)
        }
        if (locationPending && Access.LOCATION in now) {
            locationPending = false
            latestLocation()
        }
    }
    RefreshOnResume { refresh() }
    val system = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refresh()
        locationPending = false
    }
    val runtime = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        result.forEach { (name, allowed) ->
            denied = if (allowed) denied - name else (denied + name).distinct()
        }
        refresh()
        if (showDenialMessage && result.values.any { !it }) latestMessage("Access is off. You can change it in Android settings.")
        locationPending = false
    }
    fun manage(access: Access) {
        val uri = Uri.fromParts("package", context.packageName, null)
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
        val intent = when (access) {
            Access.USAGE -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            Access.DND -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            Access.WRITE -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, uri)
            else -> details
        }
        if (runCatching { system.launch(intent) }.isFailure &&
            runCatching { system.launch(details) }.isFailure) {
            locationPending = false
            latestMessage("Open Android settings, then Apps and Glascend.")
        }
    }
    fun request(access: Access) {
        val name = access.permission
        if (name == null || access in granted || name in denied) {
            manage(access)
        } else {
            runCatching { runtime.launch(arrayOf(name)) }.onFailure { manage(access) }
        }
    }
    fun requestAllRuntime(items: List<Access>) {
        val askable = requestableAccess(items, granted, denied).mapNotNull { it.permission }
        if (askable.isEmpty()) {
            val firstDenied = items.firstOrNull { it !in granted }
            if (firstDenied != null) manage(firstDenied)
            return
        }
        runCatching { runtime.launch(askable.toTypedArray()) }.onFailure {
            val first = items.firstOrNull { it !in granted }
            if (first != null) manage(first)
        }
    }
    return AccessControls(
        granted = granted,
        settingsOnly = denied.toSet(),
        request = { request(it) },
        requestAllRuntime = { requestAllRuntime(it) },
        enableLocation = {
            if (Access.LOCATION in granted) latestLocation() else {
                locationPending = true
                request(Access.LOCATION)
            }
        }
    )
}

@Composable
internal fun PermissionRowCard(
    access: Access,
    granted: Boolean,
    missingSensor: Boolean,
    settingsOnly: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val shape = RoundedCornerShape(PrismaticRadius.control)
    val accent = if (granted) c.success else c.mint
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glassFillBrush(c, elevated = true))
            .border(1.dp, if (granted) c.success.copy(alpha = 0.32f) else c.glassRimTop.copy(alpha = 0.55f), shape)
            .padding(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.md)
    ) {
        val compact = maxWidth < 330.dp || LocalDensity.current.fontScale >= 1.2f
        val actionButton: @Composable () -> Unit = {
            if (!missingSensor || granted) {
                val action = if (granted) "Manage" else if (settingsOnly) "Settings" else "Allow"
                StudioChip(
                    label = action,
                    modifier = (if (compact) Modifier.fillMaxWidth() else Modifier.widthIn(min = 88.dp)).semantics { contentDescription = "$action · ${access.title}" },
                    selected = false,
                    onClick = onClick
                )
            }
        }
        val copy: @Composable (Modifier) -> Unit = { textModifier ->
            Column(modifier = textModifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = access.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.ink,
                )
                Text(
                    text = if (missingSensor) "No step counter on this device." else access.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.sub,
                )
                Text(
                    text = when {
                        missingSensor -> "Unavailable"
                        granted -> "Granted"
                        settingsOnly && access.permission != null -> "Off · Change in Settings"
                        settingsOnly -> "Open Settings"
                        else -> "Optional"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = if (granted) c.success else c.sub
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md),
            verticalAlignment = if (compact) Alignment.Top else Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(PrismaticRadius.chip))
                    .background(accent.copy(alpha = if (c.isDark) 0.16f else 0.14f))
                    .border(1.dp, accent.copy(alpha = if (c.isDark) 0.30f else 0.24f), RoundedCornerShape(PrismaticRadius.chip)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else accessIcon(access),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (compact) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                    copy(Modifier.fillMaxWidth())
                    actionButton()
                }
            } else {
                copy(Modifier.weight(1f))
                actionButton()
            }
        }
    }
}

@Composable
internal fun PermissionControls(controls: AccessControls) {
    val c = LocalStudioColors.current
    val pm = LocalContext.current.packageManager
    val stepSensor = remember(pm) { pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER) }
    val bluetooth = remember(pm) { pm.hasBluetoothHardware() }
    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
        Text("Device permissions", style = MaterialTheme.typography.labelLarge, color = c.mint)
        runtimeAccessList(hasStepSensor = true, hasBluetooth = bluetooth).forEach { access ->
            val granted = access in controls.granted
            val missingSensor = access == Access.ACTIVITY && !stepSensor
            val settings = access.permission?.let { it in controls.settingsOnly } ?: true
            PermissionRowCard(
                access = access,
                granted = granted,
                missingSensor = missingSensor,
                settingsOnly = settings,
                onClick = { controls.request(access) }
            )
        }
        Spacer(Modifier.height(PrismaticSpace.sm))
        Text("Special access", style = MaterialTheme.typography.labelLarge, color = c.mint)
        specialAccessList().forEach { access ->
            val granted = access in controls.granted
            PermissionRowCard(
                access = access,
                granted = granted,
                missingSensor = false,
                settingsOnly = true,
                onClick = { controls.request(access) }
            )
        }
    }
}

@Composable
fun PermissionCenterScreen() {
    val context = LocalContext.current
    val prefs = remember(context) { GlassPreferencesRepository(context.applicationContext) }
    val controls = rememberAccessControls(prefs, { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() })
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(PrismaticSize.screenPadding),
        verticalArrangement = Arrangement.spacedBy(PrismaticSpace.lg)
    ) {
        Text("Permissions", style = MaterialTheme.typography.headlineSmall, color = LocalStudioColors.current.ink)
        PermissionControls(controls)
    }
}
