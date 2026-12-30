package com.liquidglass.widgets.core.data

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.liquidglass.widgets.R
import com.liquidglass.widgets.widgets.custom.CustomBuilderWidget
import com.liquidglass.widgets.widgets.smart.SmartStackWidget
import com.liquidglass.widgets.widgets.system.BatteryRingsWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class PhonePower(val label: Int) {
    CHARGING(R.string.power_charging),
    DISCHARGING(R.string.power_discharging),
    FULL(R.string.power_full),
    PAUSED(R.string.power_paused),
    UNKNOWN(R.string.power_unknown);

    companion object {
        fun resolve(status: Int, plugged: Int): PhonePower = when {
            // A stale FULL/CHARGING status can survive the unplug broadcast.
            plugged == 0 -> DISCHARGING
            status == BatteryManager.BATTERY_STATUS_DISCHARGING -> DISCHARGING
            status == BatteryManager.BATTERY_STATUS_FULL -> FULL
            status == BatteryManager.BATTERY_STATUS_CHARGING -> CHARGING
            status == BatteryManager.BATTERY_STATUS_NOT_CHARGING && plugged > 0 -> PAUSED
            else -> UNKNOWN
        }
    }
}

/** Keep the dynamic sticky receiver only while a potential battery consumer is installed. */
object BatteryUpdates {
    private val providers = listOf(
        BatteryRingsWidget::class.java, SmartStackWidget::class.java, CustomBuilderWidget::class.java
    )
    private var registered = false
    private var last: BatteryAccessory? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
            val sample = phoneBattery(intent)
            synchronized(BatteryUpdates) {
                if (!registered || sample == last) return
                last = sample
            }
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    refresh(context.applicationContext)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    @Synchronized
    fun reconcile(context: Context) {
        val app = context.applicationContext
        val needed = SyncWorkers.hasWidgets(app, providers)
        if (needed == registered) return
        if (needed) {
            registered = true
            try {
                app.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), Context.RECEIVER_NOT_EXPORTED)
            } catch (_: SecurityException) {
                registered = false
            }
        } else {
            registered = false
            last = null
            app.unregisterReceiver(receiver)
        }
    }

    fun phoneBattery(intent: Intent?): BatteryAccessory {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val power = PhonePower.resolve(
            intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1,
            intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        )
        val pct = if (scale > 0 && level in 0..scale) (level * 100L / scale).toInt() else null
        return BatteryAccessory("Phone", pct, isCharging = power == PhonePower.CHARGING,
            isPhone = true, power = power)
    }

    suspend fun refresh(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val prefs = GlassPreferencesRepository(context)
        for (provider in providers) {
            val ids = mgr.getAppWidgetIds(ComponentName(context, provider))
            for (id in ids) {
                val usesBattery = when (provider) {
                    SmartStackWidget::class.java -> {
                        val stack = prefs.getSmartStackConfig(id)
                        stack.slides.isNotEmpty() &&
                            stack.slides[Math.floorMod(stack.activeIndex, stack.slides.size)] == "BATTERY"
                    }
                    CustomBuilderWidget::class.java ->
                        prefs.getCustomTemplateForWidget(id).blocks.any { it.type == CustomBlockType.BATTERY }
                    else -> true
                }
                if (usesBattery) SyncWorkers.refreshSingleWidget(context, id, provider)
            }
        }
    }
}
