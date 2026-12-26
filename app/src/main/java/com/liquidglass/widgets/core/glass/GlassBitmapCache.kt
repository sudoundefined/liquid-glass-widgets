package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import android.util.LruCache

/**
 * Shared bounded cache for rendered cards. Entries are borrowed, never recycled
 * by eviction: RemoteViews may still reference them. Structured keys retain
 * exact optical inputs; striped locks avoid duplicate concurrent same-key renders
 * without holding the LRU monitor during Canvas work.
 */
object GlassBitmapCache {
    const val MAX_CACHE_BYTES: Int = 12 * 1024 * 1024

    data class CardKey(
        val width: Int,
        val height: Int,
        val cornerRadiusPx: Float,
        val config: GlassStyleConfig,
        val isDark: Boolean,
        val splitCrease: Boolean,
        val accentColor: Int,
        val densityScale: Float,
        val palette: GlassPalette?
    )

    private val cache = object : LruCache<CardKey, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: CardKey, value: Bitmap): Int =
            if (value.isRecycled) 1 else value.allocationByteCount.coerceAtLeast(1)
    }
    private val renderLocks = Array(16) { Any() }
    private var generation = 0L

    @Synchronized
    fun get(key: CardKey): Bitmap? {
        val bmp = cache.get(key) ?: return null
        if (bmp.isRecycled) {
            cache.remove(key)
            return null
        }
        return bmp
    }

    /**
     * No URI-backed cards are eligible. A trim/clear occurring during a render
     * invalidates the in-flight insertion, but not the bitmap returned to the caller.
     */
    fun getOrRender(key: CardKey, render: () -> Bitmap): Bitmap {
        require(key.config.wallpaperUri.isNullOrBlank()) { "Photo-backed bitmaps must not be cached" }
        get(key)?.let { return it }
        val lock = renderLocks[Math.floorMod(key.hashCode(), renderLocks.size)]
        return synchronized(lock) {
            get(key)?.let { return@synchronized it }
            val started = synchronized(this) { generation }
            val bitmap = render()
            synchronized(this) {
                if (started == generation && !bitmap.isRecycled &&
                    bitmap.allocationByteCount <= MAX_CACHE_BYTES / 4
                ) {
                    cache.put(key, bitmap)
                }
            }
            bitmap
        }
    }

    @Synchronized
    fun trim(level: Int) {
        val target = BitmapCacheTrimPolicy.targetBytes(level, MAX_CACHE_BYTES)
        if (target < MAX_CACHE_BYTES) {
            generation++
            cache.trimToSize(target)
        }
    }

    @Synchronized
    fun clear() {
        generation++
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
        accentColor: Int,
        densityScale: Float = 2f,
        palette: GlassPalette? = null
    ): CardKey = CardKey(width, height, cornerRadiusPx, config, isDark, splitCrease,
        accentColor, densityScale, palette)
}
