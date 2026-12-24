package com.liquidglass.widgets.studio

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.StepRepository
import com.liquidglass.widgets.core.data.SystemStatsProvider

private data class PermissionEntry(
    val title: String,
    val detail: String,
    val granted: Boolean,
    val onAction: () -> Unit
)

@Composable
fun PermissionCenterScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val prefs = remember { GlassPreferencesRepository(context) }
    val sys = remember { SystemStatsProvider(context, prefs) }
    val stepRepo = remember { StepRepository(context, prefs) }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { tick++ }

    LaunchedEffect(Unit) { tick++ }

    val hasLoc = isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    val hasBt = isGranted(context, Manifest.permission.BLUETOOTH_CONNECT)
    val hasAct = isGranted(context, Manifest.permission.ACTIVITY_RECOGNITION)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val hasDnd = nm.isNotificationPolicyAccessGranted
    val hasWriteSettings = Settings.System.canWrite(context)
    val hasUsage = sys.hasUsageStatsPermission()
    val hasStepSensor = remember { stepRepo.hasStepSensor() }

    val entries = remember(tick, hasLoc, hasBt, hasAct, hasDnd, hasWriteSettings, hasUsage) {
        listOf(
            PermissionEntry(
                title = "Location",
                detail = "Auto-detect city for Open-Meteo weather & AQI",
                granted = hasLoc,
                onAction = {
                    runtimePermLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                    )
                }
            ),
            PermissionEntry(
                title = "Bluetooth Connect",
                detail = "Read earbud & watch battery rings",
                granted = hasBt,
                onAction = { runtimePermLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT)) }
            ),
            PermissionEntry(
                title = "Activity Recognition",
                detail = if (hasStepSensor) "On-device hardware step counter sensor" else "No hardware step sensor detected on this device",
                granted = hasAct,
                onAction = { runtimePermLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION)) }
            ),
            PermissionEntry(
                title = "Usage Access",
                detail = "Powers Screen Time & Wi-Fi/Mobile Data Usage widgets",
                granted = hasUsage,
                onAction = {
                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            ),
            PermissionEntry(
                title = "Do Not Disturb Policy",
                detail = "Enables one-tap DND & Silent mode in Quick Toggles",
                granted = hasDnd,
                onAction = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            ),
            PermissionEntry(
                title = "Modify System Settings",
                detail = "Enables one-tap Auto-Rotate toggle",
                granted = hasWriteSettings,
                onAction = {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                            .setData(Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Permission Center", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Optional, just-in-time access for live widgets", fontSize = 13.sp, color = GlassColors.InkSecondary)
        }
        items(entries) { entry ->
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                opacity = 0.18f,
                onClick = entry.onAction
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(entry.detail, fontSize = 12.sp, color = GlassColors.InkSecondary)
                    }
                    GlassPillChip(
                        label = if (entry.granted) "Granted" else "Allow",
                        selected = entry.granted,
                        onClick = entry.onAction
                    )
                }
            }
        }
    }
}

private fun isGranted(context: Context, perm: String): Boolean =
    ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
