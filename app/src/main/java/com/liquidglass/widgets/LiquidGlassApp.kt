package com.liquidglass.widgets

import android.app.Application
import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.glass.GlassBitmapCache
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.widgets.system.QuickTogglesWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LiquidGlassApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch { SyncWorkers.scheduleAllAsync(this@LiquidGlassApp) }
        registerTorchCallback()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        GlassBitmapCache.trim(level)
        ProceduralWallpaperGenerator.trimMemory(level)
        if (com.liquidglass.widgets.core.glass.BitmapCacheTrimPolicy.targetBytes(level, 1_000) < 1_000) {
            com.liquidglass.widgets.studio.components.MeshPreviewBitmapCache.clear()
        }
    }

    private fun registerTorchCallback() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val prefs = GlassPreferencesRepository(this)
        runCatching {
            cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    appScope.launch {
                        prefs.setTorchOn(enabled)
                        SyncWorkers.refreshProviders(this@LiquidGlassApp, listOf(QuickTogglesWidget::class.java))
                    }
                }
            }, Handler(Looper.getMainLooper()))
        }
    }
}
