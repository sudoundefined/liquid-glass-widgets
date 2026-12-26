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
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZoneId

enum class ToggleResult {
    TOGGLED,
    PERMISSION_REQUIRED,
    BLOCKED_BY_SYSTEM,
    FAILED
}

/**
 * Unified system metrics reader and Android 14/15/16-safe Quick Toggle controller.
 * Never returns fabricated battery, storage, or RAM figures, and never calls
 * startActivity() from a BroadcastReceiver context.
 */
class SystemStatsProvider(
    private val context: Context,
    private val prefs: GlassPreferencesRepository
) {

    fun getPhoneBattery(): BatteryAccessory {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return if (level >= 0 && scale > 0) {
            val pct = ((level * 100) / scale).coerceIn(0, 100)
            BatteryAccessory(name = "Phone", levelPct = pct, isCharging = charging, isPhone = true, isAvailable = true)
        } else {
            BatteryAccessory(name = "Phone", levelPct = null, isCharging = charging, isPhone = true, isAvailable = false)
        }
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
                list.add(BatteryAccessory(name = name, levelPct = pct, isAvailable = true))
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
                    list.add(BatteryAccessory(name = shortName, levelPct = pct, isAvailable = true))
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
        if (total <= 0L) StorageStats(usedBytes = null, totalBytes = null)
        else StorageStats(usedBytes = (total - avail).coerceAtLeast(0L), totalBytes = total)
    }.getOrDefault(StorageStats(usedBytes = null, totalBytes = null))

    fun getRamStats(): RamStats = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        if (info.totalMem <= 0L) RamStats(usedBytes = null, totalBytes = null)
        else RamStats(usedBytes = (info.totalMem - info.availMem).coerceAtLeast(0L), totalBytes = info.totalMem)
    }.getOrDefault(RamStats(usedBytes = null, totalBytes = null))

    @Suppress("DEPRECATION")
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

    /**
     * Android 14/15/16-safe DND toggle. Never calls startActivity() from a BroadcastReceiver.
     * On API 35+, validates actual filter change because Modes/Zen rules can block legacy changes.
     */
    fun toggleDnd(): ToggleResult {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            return ToggleResult.PERMISSION_REQUIRED
        }
        val before = nm.currentInterruptionFilter
        val target = if (before == NotificationManager.INTERRUPTION_FILTER_ALL) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        return try {
            nm.setInterruptionFilter(target)
            if (Build.VERSION.SDK_INT >= 35 && nm.currentInterruptionFilter == before) {
                ToggleResult.BLOCKED_BY_SYSTEM
            } else {
                ToggleResult.TOGGLED
            }
        } catch (_: SecurityException) {
            ToggleResult.PERMISSION_REQUIRED
        } catch (_: Throwable) {
            ToggleResult.FAILED
        }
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

    /**
     * Safe Auto-Rotate toggle that reports PERMISSION_REQUIRED instead of calling
     * startActivity() from background receiver contexts.
     */
    fun toggleAutoRotate(): ToggleResult {
        if (!Settings.System.canWrite(context)) {
            return ToggleResult.PERMISSION_REQUIRED
        }
        return runCatching {
            val current = isAutoRotateEnabled()
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (current) 0 else 1)
            ToggleResult.TOGGLED
        }.getOrDefault(ToggleResult.FAILED)
    }
}
