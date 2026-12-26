package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import android.util.LruCache

/**
 * Shared bounded LRU cache for rendered glass card bitmaps and blurred backdrops.
 * Respects ComponentCallbacks2.onTrimMemory so widget refreshes never cause OOM spikes.
 */
object GlassBitmapCache {

    const val MAX_CACHE_BYTES: Int = 12 * 1024 * 1024 // 12 MB aggregate budget

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            if (value.isRecycled) 1 else value.allocationByteCount.coerceAtLeast(1)
    }

    @Synchronized
    fun get(key: String): Bitmap? {
        val bmp = cache.get(key) ?: return null
        return if (bmp.isRecycled) {
            cache.remove(key)
            null
        } else {
            bmp
        }
    }

    @Synchronized
    fun put(key: String, bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        if (bitmap.allocationByteCount > MAX_CACHE_BYTES / 4) return
        cache.put(key, bitmap)
    }

    @Synchronized
    fun trim(level: Int) {
        when {
            level >= 60 -> cache.evictAll() // TRIM_MEMORY_MODERATE / RUNNING_CRITICAL
            level >= 40 -> cache.trimToSize(MAX_CACHE_BYTES / 4) // TRIM_MEMORY_BACKGROUND
            level >= 20 -> cache.trimToSize(MAX_CACHE_BYTES / 2) // TRIM_MEMORY_UI_HIDDEN
        }
    }

    @Synchronized
    fun clear() {
        cache.evictAll()
    }

    fun sizeBytes(): Int = cache.size()

    fun cardKey(
        width: Int,
        height: Int,
        cornerRadiusPx: Float,
        config: GlassStyleConfig,
        isDark: Boolean,
        splitCrease: Boolean,
        accentColor: Int
    ): String = buildString(96) {
        append(width).append('x').append(height)
        append(':').append(cornerRadiusPx.toInt())
        append(':').append(config.glassMaterial.name)
        append(':').append(config.preset.name)
        append(':').append(config.finish.name)
        append(':').append((config.opacity * 100).toInt())
        append(':').append(config.blurRadiusPx.toInt())
        append(':').append((config.specularIntensity * 100).toInt())
        append(':').append((config.tintStrength * 100).toInt())
        append(':').append(if (config.grainEnabled) 1 else 0)
        append(':').append(if (config.wallpaperBlurEnabled) 1 else 0)
        append(':').append(config.proceduralWallpaperId.orEmpty())
        append(':').append(config.wallpaperUri.orEmpty())
        append(':').append(config.cropRect.left.toBits())
        append(':').append(config.cropRect.top.toBits())
        append(':').append(config.cropRect.width.toBits())
        append(':').append(config.cropRect.height.toBits())
        append(':').append(if (config.smartContrastEnabled) 1 else 0)
        append(':').append(if (config.highContrastGlass) 1 else 0)
        append(':').append(config.customMeshSpecId.orEmpty())
        append(':').append(config.customMeshSignature.orEmpty())
        append(':').append(if (isDark) 'D' else 'L')
        append(':').append(if (splitCrease) 'S' else 'N')
        append(':').append(accentColor)
    }
}
