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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.SystemStatsProvider
import com.liquidglass.widgets.studio.components.StudioChip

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
    BLUETOOTH("Nearby devices", "Read supported accessory batteries.", Manifest.permission.BLUETOOTH_CONNECT),
    ACTIVITY("Physical activity", "Read steps from a hardware counter.", Manifest.permission.ACTIVITY_RECOGNITION),
    USAGE("Usage access", "Show screen time and data usage."),
    DND("Do Not Disturb", "Control interruptions from Quick Toggles."),
    WRITE("Modify system settings", "Control auto-rotate from Quick Toggles.")
}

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
    val enableLocation: () -> Unit
)

@Composable
internal fun rememberAccessControls(
    prefs: GlassPreferencesRepository,
    onMessage: (String) -> Unit,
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
        if (now != granted) {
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
        if (result.values.any { !it }) latestMessage("Access is off. You can change it in Android settings.")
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
    return AccessControls(granted, denied.toSet(), { request(it) }) {
        if (Access.LOCATION in granted) latestLocation() else {
            locationPending = true
            request(Access.LOCATION)
        }
    }
}

@Composable
internal fun PermissionControls(controls: AccessControls) {
    val c = LocalStudioColors.current
    val pm = LocalContext.current.packageManager
    val stepSensor = remember(pm) { pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER) }
    Access.entries.forEach { access ->
        if (access == Access.LOCATION || access == Access.USAGE) {
            Text(if (access == Access.LOCATION) "Device permissions" else "Special access",
                style = MaterialTheme.typography.titleSmall, color = c.mint)
        }
        val granted = access in controls.granted
        val missingSensor = access == Access.ACTIVITY && !stepSensor
        val settings = access.permission?.let { it in controls.settingsOnly } ?: true
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(access.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(if (missingSensor) "No step counter on this device." else access.detail,
                    style = MaterialTheme.typography.bodySmall, color = c.sub)
                Text(if (granted) "Granted" else "Not granted",
                    style = MaterialTheme.typography.labelMedium, color = if (granted) c.mint else c.sub)
            }
            if (!missingSensor || granted) {
                val action = if (granted) "Manage" else if (settings) "Settings" else "Allow"
                StudioChip(
                    label = action,
                    modifier = Modifier.semantics { contentDescription = "$action · ${access.title}" },
                    selected = false,
                    onClick = { controls.request(access) }
                )
            }
        }
    }
}

@Composable
fun PermissionCenterScreen() {
    val context = LocalContext.current
    val prefs = remember(context) { GlassPreferencesRepository(context.applicationContext) }
    val controls = rememberAccessControls(prefs, { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() })
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Permissions", style = MaterialTheme.typography.headlineSmall, color = LocalStudioColors.current.ink)
        PermissionControls(controls)
    }
}
