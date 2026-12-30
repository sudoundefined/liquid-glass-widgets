package com.liquidglass.widgets.core.data

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.liquidglass.widgets.widgets.system.BatteryRingsWidget
import com.liquidglass.widgets.widgets.system.QuickTogglesWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndSystemReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = GlassPreferencesRepository(context)
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED -> {
                        StepRepository(context, prefs).resetBaselineAfterBoot()
                        SyncWorkers.scheduleAll(context)
                        SyncWorkers.refreshAllWidgets(context)
                    }
                    Intent.ACTION_POWER_CONNECTED,
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        // Allow the sticky battery snapshot to settle after a cable transition.
                        kotlinx.coroutines.delay(500)
                        BatteryUpdates.refresh(context)
                    }
                    "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                        val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        val level = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                        val hasBtPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) == PackageManager.PERMISSION_GRANTED
                        val name = if (hasBtPerm) {
                            runCatching { device?.alias ?: device?.name }.getOrNull()
                        } else {
                            null
                        }
                        if (!name.isNullOrBlank() && level in 0..100) {
                            prefs.updateBluetoothBattery(name.take(12), level)
                        }
                        SyncWorkers.refreshProviders(context, listOf(BatteryRingsWidget::class.java))
                    }
                    "android.media.RINGER_MODE_CHANGED",
                    "android.app.action.INTERRUPTION_FILTER_CHANGED" -> {
                        SyncWorkers.refreshProviders(context, listOf(QuickTogglesWidget::class.java))
                    }
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_DATE_CHANGED,
                    "android.app.action.NEXT_ALARM_CLOCK_CHANGED" -> {
                        SyncWorkers.refreshAllWidgets(context)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
