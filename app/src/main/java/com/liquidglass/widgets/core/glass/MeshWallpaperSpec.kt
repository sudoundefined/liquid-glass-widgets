package com.liquidglass.widgets.core.glass

import android.graphics.Bitmap
import kotlinx.serialization.Serializable

/**
 * Editable mesh gradient anchor node for Wallpaper Studio (Phase 7).
 */
@Serializable
data class MeshNode(
    val id: String,
    val xFrac: Float,
    val yFrac: Float,
    val colorArgb: Long,
    val radiusFrac: Float = 0.58f
)

@Serializable
data class MeshWallpaperSpec(
    val id: String = "custom_mesh_1",
    val name: String = "Custom Mesh",
    val baseStartArgb: Long = 0xFF13223EL,
    val baseEndArgb: Long = 0xFF1B1E47L,
    val intensity: Float = 0.72f,
    val softness: Float = 0.78f,
    val isLight: Boolean = false,
    val nodes: List<MeshNode> = defaultNodes()
) {
    companion object {
        const val MAX_NODES = 6

        fun defaultNodes(): List<MeshNode> = listOf(
            MeshNode("n1", 0.22f, 0.18f, 0xFF2A71C8L, 0.62f),
            MeshNode("n2", 0.80f, 0.34f, 0xFF7863E4L, 0.58f),
            MeshNode("n3", 0.42f, 0.76f, 0xFF2097ABL, 0.68f)
        )

        fun fromPreset(preset: WallpaperPreset): MeshWallpaperSpec = MeshWallpaperSpec(
            id = "mesh_${preset.collectionKey}",
            name = "${preset.name} Custom",
            baseStartArgb = preset.baseStart.toLong() and 0xFFFFFFFFL,
            baseEndArgb = preset.baseEnd.toLong() and 0xFFFFFFFFL,
            intensity = 0.75f,
            softness = 0.80f,
            isLight = preset.isLight,
            nodes = listOf(
                MeshNode("n1", 0.20f, 0.16f, preset.orb1.toLong() and 0xFFFFFFFFL, 0.66f),
                MeshNode("n2", 0.84f, 0.32f, preset.orb2.toLong() and 0xFFFFFFFFL, 0.60f),
                MeshNode("n3", 0.36f, 0.78f, preset.orb3.toLong() and 0xFFFFFFFFL, 0.72f)
            )
        )

        /** Extracts 3 representative colors from an imported bitmap using bounded sparse sampling. */
        fun extractDominantColors(bitmap: Bitmap): List<Int> {
            if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return listOf(0xFF2A71C8.toInt(), 0xFF7863E4.toInt(), 0xFF2097AB.toInt())
            }
            val bands = listOf(0.20f, 0.50f, 0.80f)
            return bands.map { yFrac ->
                val y = (bitmap.height * yFrac).toInt().coerceIn(0, bitmap.height - 1)
                var r = 0
                var g = 0
                var b = 0
                var n = 0
                val step = (bitmap.width / 8).coerceAtLeast(1)
                var x = 0
                while (x < bitmap.width) {
                    val px = bitmap.getPixel(x, y)
                    r += (px ushr 16) and 0xFF
                    g += (px ushr 8) and 0xFF
                    b += px and 0xFF
                    n++
                    x += step
                }
                if (n == 0) 0xFF2A71C8.toInt()
                else (0xFF shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
            }
        }
    }

    fun sanitized(): MeshWallpaperSpec {
        val safeNodes = nodes.take(MAX_NODES).mapIndexed { i, n ->
            n.copy(
                id = n.id.ifBlank { "n${i + 1}" }.take(16),
                xFrac = n.xFrac.coerceIn(0.05f, 0.95f),
                yFrac = n.yFrac.coerceIn(0.05f, 0.95f),
                radiusFrac = n.radiusFrac.coerceIn(0.25f, 1.0f),
                colorArgb = n.colorArgb or 0xFF000000L
            )
        }.ifEmpty { defaultNodes() }
        val avgLum = safeNodes.map { SmartContrastEngine.relativeLuminance(it.colorArgb.toInt()) }.average()
        return copy(
            id = id.ifBlank { "custom_mesh" }.take(32),
            name = name.trim().ifBlank { "Custom Mesh" }.take(32),
            baseStartArgb = baseStartArgb or 0xFF000000L,
            baseEndArgb = baseEndArgb or 0xFF000000L,
            intensity = intensity.coerceIn(0.15f, 1.0f),
            softness = softness.coerceIn(0.25f, 1.0f),
            isLight = avgLum > 0.48,
            nodes = safeNodes
        )
    }

    /** Deterministic content signature used to invalidate wallpaper and card bitmap caches on any edit. */
    fun contentSignature(): String {
        val s = sanitized()
        val raw = buildString(128) {
            append(s.id).append('|')
            append(s.baseStartArgb.toString(16)).append('|')
            append(s.baseEndArgb.toString(16)).append('|')
            append((s.intensity * 100f).toInt()).append('|')
            append((s.softness * 100f).toInt()).append('|')
            s.nodes.forEach { n ->
                append(n.id).append(':')
                append((n.xFrac * 1000f).toInt()).append(',')
                append((n.yFrac * 1000f).toInt()).append(',')
                append((n.radiusFrac * 1000f).toInt()).append(',')
                append(n.colorArgb.toString(16)).append(';')
            }
        }
        return Integer.toHexString(raw.hashCode())
    }
}
