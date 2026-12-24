package com.liquidglass.widgets.core.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.NetworkStatsManager
import android.app.usage.UsageStatsManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZoneId

/**
 * Unified system metrics reader and Android 14-safe Quick Toggle controller.
 */
class SystemStatsProvider(
    private val context: Context,
    private val prefs: GlassPreferencesRepository
) {

    fun getPhoneBattery(): BatteryAccessory {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 82
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatteryAccessory(name = "Phone", levelPct = pct.coerceIn(0, 100), isCharging = charging, isPhone = true)
    }

    @SuppressLint("MissingPermission")
    suspend fun getAllBatteryAccessories(): List<BatteryAccessory> {
        val list = mutableListOf(getPhoneBattery())
        val cachedMap = prefs.getCachedBluetoothBatteries()

        val hasBt = ContextCompat.checkSelfPermission(
            context, Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasBt) {
            cachedMap.entries.take(3).forEach { (name, pct) ->
                list.add(BatteryAccessory(name = name, levelPct = pct))
            }
            return list
        }

        runCatching {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = btManager?.adapter ?: return@runCatching
            adapter.bondedDevices?.forEach { device ->
                val reflected = readReflectiveBatteryLevel(device)
                val cached = cachedMap[device.name]
                val pct = reflected ?: cached
                if (pct != null && pct in 0..100 && list.size < 4) {
                    val shortName = (device.alias ?: device.name ?: "Audio").take(12)
                    list.add(BatteryAccessory(name = shortName, levelPct = pct))
                }
            }
        }
        return list
    }

    private fun readReflectiveBatteryLevel(device: BluetoothDevice): Int? = runCatching {
        val method = device.javaClass.getMethod("getBatteryLevel")
        val value = method.invoke(device) as? Int
        value?.takeIf { it in 0..100 }
    }.getOrNull()

    fun getStorageStats(): StorageStats = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val avail = stat.availableBytes
        StorageStats(usedBytes = (total - avail).coerceAtLeast(0L), totalBytes = total)
    }.getOrDefault(StorageStats(usedBytes = 108L * 1024 * 1024 * 1024, totalBytes = 256L * 1024 * 1024 * 1024))

    fun getRamStats(): RamStats = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val used = (info.totalMem - info.availMem).coerceAtLeast(0L)
        RamStats(usedBytes = used, totalBytes = info.totalMem)
    }.getOrDefault(RamStats(usedBytes = 5L * 1024 * 1024 * 1024, totalBytes = 12L * 1024 * 1024 * 1024))

    fun hasUsageStatsPermission(): Boolean = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun getScreenTimeToday(): ScreenTimeSummary {
        if (!hasUsageStatsPermission()) {
            return ScreenTimeSummary(hasPermission = false, totalMinutes = 0L, topApps = emptyList())
        }
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now)
                ?.filter { it.totalTimeInForeground >= 60_000L && it.packageName != context.packageName }
                ?: emptyList()

            val grouped = stats.groupBy { it.packageName }
                .mapValues { (_, items) -> items.sumOf { it.totalTimeInForeground } / 60_000L }
                .entries
                .sortedByDescending { it.value }

            val total = grouped.sumOf { it.value }
            val pm = context.packageManager
            val top = grouped.take(3).map { (pkg, mins) ->
                val label = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
                AppUsageEntry(appName = label.take(14), minutes = mins)
            }
            ScreenTimeSummary(hasPermission = true, totalMinutes = total, topApps = top)
        }.getOrDefault(ScreenTimeSummary(hasPermission = true, totalMinutes = 0L, topApps = emptyList()))
    }

    @Suppress("DEPRECATION")
    fun getDataUsageSummary(): DataUsageSummary {
        if (!hasUsageStatsPermission()) {
            return DataUsageSummary(false, 0L, 0L, 0L, 0L)
        }
        return runCatching {
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
            val zone = ZoneId.systemDefault()
            val todayStart = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
            val monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val now = System.currentTimeMillis()

            fun queryBytes(type: Int, start: Long): Long = runCatching {
                val b = nsm.querySummaryForDevice(type, null, start, now)
                (b.rxBytes + b.txBytes).coerceAtLeast(0L)
            }.getOrDefault(0L)

            DataUsageSummary(
                hasPermission = true,
                wifiTodayBytes = queryBytes(ConnectivityManager.TYPE_WIFI, todayStart),
                mobileTodayBytes = queryBytes(ConnectivityManager.TYPE_MOBILE, todayStart),
                wifiMonthBytes = queryBytes(ConnectivityManager.TYPE_WIFI, monthStart),
                mobileMonthBytes = queryBytes(ConnectivityManager.TYPE_MOBILE, monthStart)
            )
        }.getOrDefault(DataUsageSummary(true, 0L, 0L, 0L, 0L))
    }

    // ==================== QUICK TOGGLES ====================

    fun isDndEnabled(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun isAutoRotateEnabled(): Boolean = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    }.getOrDefault(false)

    fun getRingerMode(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.ringerMode
    }

    suspend fun toggleTorch(): Boolean {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        val next = !prefs.isTorchOn()
        return runCatching {
            cm.setTorchMode(cameraId, next)
            prefs.setTorchOn(next)
            next
        }.getOrDefault(false)
    }

    fun toggleDnd(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return false
        }
        val nextFilter = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        nm.setInterruptionFilter(nextFilter)
        return true
    }

    fun cycleRingerMode() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val next = when (am.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> if (nm.isNotificationPolicyAccessGranted) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { am.ringerMode = next }
    }

    fun toggleAutoRotate() {
        if (!Settings.System.canWrite(context)) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                    .setData(android.net.Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val current = isAutoRotateEnabled()
        Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (current) 0 else 1)
    }
}
