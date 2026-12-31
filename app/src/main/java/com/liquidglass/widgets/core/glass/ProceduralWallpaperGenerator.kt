package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.LruCache

data class WallpaperPreset(
    val id: String,
    val collectionKey: String,
    val name: String,
    val subtitle: String,
    val isLight: Boolean,
    val recommendedMaterial: String,
    val baseStart: Int,
    val baseEnd: Int,
    val orb1: Int,
    val orb2: Int,
    val orb3: Int
) {
    val paletteColors: List<Int> get() = listOf(orb1, orb2, orb3)
    val modeLabel: String get() = if (isLight) "Light" else "Dark"
}

/**
 * Generates silky mesh/aurora wallpapers procedurally on-device with an LRU bitmap cache
 * so scrolling grids and Glass Studio sliders never regenerate bitmaps repeatedly.
 */
object ProceduralWallpaperGenerator {

    private const val CACHE_BYTES = 16 * 1024 * 1024
    private val bitmapCache = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }

    val presets: List<WallpaperPreset> = listOf(
        WallpaperPreset(
            id = "midnight_glass",
            collectionKey = "midnight",
            name = "Midnight",
            subtitle = "Deep sapphire & violet glow",
            isLight = false,
            recommendedMaterial = "Smoked Glass",
            baseStart = Color.parseColor("#13223E"),
            baseEnd = Color.parseColor("#1B1E47"),
            orb1 = Color.parseColor("#2A71C8"),
            orb2 = Color.parseColor("#7863E4"),
            orb3 = Color.parseColor("#2097AB")
        ),
        WallpaperPreset(
            id = "dawn_aurora",
            collectionKey = "aurora",
            name = "Aurora",
            subtitle = "Soft coral, magenta & dusk teal",
            isLight = false,
            recommendedMaterial = "Smoked Glass",
            baseStart = Color.parseColor("#342747"),
            baseEnd = Color.parseColor("#1F2A44"),
            orb1 = Color.parseColor("#D68E78"),
            orb2 = Color.parseColor("#B73D91"),
            orb3 = Color.parseColor("#397FA2")
        ),
        WallpaperPreset(
            id = "arctic_mist",
            collectionKey = "arctic",
            name = "Arctic",
            subtitle = "Airy frost ideal for Liquid Clear",
            isLight = true,
            recommendedMaterial = "Liquid Clear",
            baseStart = Color.parseColor("#DBE7F6"),
            baseEnd = Color.parseColor("#EEF4FC"),
            orb1 = Color.parseColor("#72C8FF"),
            orb2 = Color.parseColor("#B7A8EE"),
            orb3 = Color.parseColor("#86E2CE")
        ),
        WallpaperPreset(
            id = "emerald_silk",
            collectionKey = "emerald",
            name = "Emerald",
            subtitle = "Botanical teal & deep slate",
            isLight = false,
            recommendedMaterial = "Smoked Glass",
            baseStart = Color.parseColor("#103A41"),
            baseEnd = Color.parseColor("#0D2532"),
            orb1 = Color.parseColor("#42BD91"),
            orb2 = Color.parseColor("#1B9FA8"),
            orb3 = Color.parseColor("#2562B0")
        ),
        WallpaperPreset(
            id = "sunset_prism",
            collectionKey = "sunset",
            name = "Sunset",
            subtitle = "Warm amber, rose & dusk plum",
            isLight = false,
            recommendedMaterial = "Smoked Glass",
            baseStart = Color.parseColor("#512C48"),
            baseEnd = Color.parseColor("#2C1934"),
            orb1 = Color.parseColor("#E4A35C"),
            orb2 = Color.parseColor("#B53F60"),
            orb3 = Color.parseColor("#794BB8")
        ),
        WallpaperPreset(
            id = "obsidian_wave",
            collectionKey = "obsidian",
            name = "Obsidian",
            subtitle = "Minimal graphite & silver sheen",
            isLight = false,
            recommendedMaterial = "Smoked Glass",
            baseStart = Color.parseColor("#161D2B"),
            baseEnd = Color.parseColor("#0E131D"),
            orb1 = Color.parseColor("#7F92AC"),
            orb2 = Color.parseColor("#475674"),
            orb3 = Color.parseColor("#62778D")
        )
    )

    fun findByKey(keyOrId: String?): WallpaperPreset {
        if (keyOrId.isNullOrBlank()) return presets.first()
        val normalized = when (val low = keyOrId.lowercase()) {
            "dusk" -> "sunset"
            else -> low
        }
        return presets.firstOrNull {
            it.id.equals(normalized, ignoreCase = true) ||
                it.collectionKey.equals(normalized, ignoreCase = true) ||
                it.name.equals(normalized, ignoreCase = true)
        } ?: presets.first()
    }

    /** Non-rendering lookup for known preset IDs and normalized preview sizes. */
    internal fun cachedPreset(id: String, width: Int, height: Int): Bitmap? =
        bitmapCache.get("${id}_${width}x$height")?.takeUnless { it.isRecycled }

    fun generate(presetId: String, width: Int = 1080, height: Int = 2400): Bitmap {
        val preset = findByKey(presetId)
        val w = width.coerceIn(120, 1440)
        val h = height.coerceIn(160, 3200)
        val cacheKey = "${preset.id}_${w}x$h"

        // Only cache preview-sized bitmaps to stay memory-light; full-res wallpapers render fresh.
        val shouldCache = w <= 720 && h <= 1600
        if (shouldCache) {
            synchronized(bitmapCache) {
                bitmapCache.get(cacheKey)?.let { cached ->
                    if (!cached.isRecycled) return cached
                }
            }
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        canvas.drawRect(
            0f, 0f, w.toFloat(), h.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    preset.baseStart, preset.baseEnd, Shader.TileMode.CLAMP
                )
            }
        )

        drawOrb(canvas, w * 0.14f, h * 0.10f, maxOf(w, h) * 0.58f, preset.orb1, if (preset.isLight) 0.56f else 0.58f)
        drawOrb(canvas, w * 0.88f, h * 0.34f, maxOf(w, h) * 0.60f, preset.orb2, if (preset.isLight) 0.48f else 0.50f)
        drawOrb(canvas, w * 0.32f, h * 0.90f, maxOf(w, h) * 0.56f, preset.orb3, if (preset.isLight) 0.48f else 0.46f)

        if (shouldCache) {
            synchronized(bitmapCache) {
                bitmapCache.put(cacheKey, bmp)
            }
        }
        return bmp
    }

    fun generateMesh(rawSpec: MeshWallpaperSpec, width: Int = 1080, height: Int = 2400): Bitmap {
        val spec = rawSpec.sanitized()
        val w = width.coerceIn(120, 1440)
        val h = height.coerceIn(160, 3200)
        val cacheKey = "mesh_${spec.id}_${w}x${h}_${spec.contentSignature()}"
        val shouldCache = w <= 720 && h <= 1600
        if (shouldCache) {
            synchronized(bitmapCache) {
                bitmapCache.get(cacheKey)?.let { cached ->
                    if (!cached.isRecycled) return cached
                }
            }
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawRect(
            0f, 0f, w.toFloat(), h.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    spec.baseStartArgb.toInt(), spec.baseEndArgb.toInt(), Shader.TileMode.CLAMP
                )
            }
        )
        val maxDim = maxOf(w, h).toFloat()
        val alphaScale = spec.intensity.coerceIn(0.15f, 1.0f)
        spec.nodes.forEach { node ->
            val r = maxDim * node.radiusFrac * (0.65f + spec.softness * 0.45f)
            drawOrb(canvas, w * node.xFrac, h * node.yFrac, r, node.colorArgb.toInt(), 0.72f * alphaScale)
        }
        if (shouldCache) {
            synchronized(bitmapCache) {
                bitmapCache.put(cacheKey, bmp)
            }
        }
        return bmp
    }

    fun trimMemory(level: Int) {
        val target = BitmapCacheTrimPolicy.targetBytes(level, CACHE_BYTES)
        if (target < CACHE_BYTES) synchronized(bitmapCache) { bitmapCache.trimToSize(target) }
    }

    fun clearCache() {
        synchronized(bitmapCache) {
            bitmapCache.evictAll()
        }
    }

    fun estimatedCacheMb(): Float {
        val bytes = synchronized(bitmapCache) { bitmapCache.size() }
        return bytes / (1024f * 1024f)
    }

    private fun drawOrb(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, alpha: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(
                    GlassPaletteResolver.withAlpha(color, alpha),
                    GlassPaletteResolver.withAlpha(color, alpha * 0.24f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }
}
