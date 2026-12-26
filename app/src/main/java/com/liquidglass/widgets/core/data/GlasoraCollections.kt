package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.SurfaceFinish
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CollectionWidgetSlot(
    val widgetId: String,
    val sizeLabel: String,
    val spanCols: Int = 2,
    val spanRows: Int = 2
)

@Serializable
data class GlasoraCollection(
    val id: String,
    val name: String,
    val subtitle: String,
    val wallpaperKey: String,
    val material: GlassMaterial,
    val finish: SurfaceFinish,
    val opacityPct: Int,
    val blurDp: Int,
    val cornerRadiusDp: Int,
    val accentKey: String,
    val highContrastGlass: Boolean = false,
    val textScalePct: Int = 100,
    val isBuiltIn: Boolean = false,
    val widgets: List<CollectionWidgetSlot>
) {
    fun toGlassStyleConfig(current: GlassStyleConfig): GlassStyleConfig = current.copy(
        glassMaterial = material,
        preset = material.toLegacyPreset(),
        finish = finish,
        opacity = (opacityPct / 100f).coerceIn(0.10f, 0.85f),
        blurRadiusPx = blurDp.coerceIn(0, 40).toFloat(),
        cornerRadiusDp = cornerRadiusDp.coerceIn(12, 36).toFloat(),
        accentKey = accentKey,
        proceduralWallpaperId = wallpaperKey,
        wallpaperUri = null,
        customMeshSpecId = null,
        customMeshSignature = null,
        highContrastGlass = highContrastGlass,
        smartContrastEnabled = true
    )
}

object BuiltInCollections {
    val all: List<GlasoraCollection> = listOf(
        GlasoraCollection(
            id = "col_essential",
            name = "Essential",
            subtitle = "Balanced daily clock, weather & battery kit",
            wallpaperKey = "midnight",
            material = GlassMaterial.ADAPTIVE,
            finish = SurfaceFinish.FROSTED,
            opacityPct = 32,
            blurDp = 24,
            cornerRadiusDp = 24,
            accentKey = "Mint",
            isBuiltIn = true,
            widgets = listOf(
                CollectionWidgetSlot("digital_pill", "4×1", 4, 1),
                CollectionWidgetSlot("current_weather", "4×2", 4, 2),
                CollectionWidgetSlot("battery_rings", "2×2", 2, 2),
                CollectionWidgetSlot("shortcuts_dock", "4×1", 4, 1)
            )
        ),
        GlasoraCollection(
            id = "col_focus",
            name = "Focus",
            subtitle = "Deep work desk with timer, tasks & quick notes",
            wallpaperKey = "obsidian",
            material = GlassMaterial.OBSIDIAN,
            finish = SurfaceFinish.SATIN,
            opacityPct = 76,
            blurDp = 18,
            cornerRadiusDp = 22,
            accentKey = "Cyan",
            highContrastGlass = true,
            isBuiltIn = true,
            widgets = listOf(
                CollectionWidgetSlot("pomodoro", "4×2", 4, 2),
                CollectionWidgetSlot("tasks", "2×2", 2, 2),
                CollectionWidgetSlot("notes", "2×2", 2, 2),
                CollectionWidgetSlot("agenda", "4×2", 4, 2)
            )
        ),
        GlasoraCollection(
            id = "col_wellness",
            name = "Wellness",
            subtitle = "Calm steps, hydration, breathing & solar arc",
            wallpaperKey = "emerald",
            material = GlassMaterial.FROSTED,
            finish = SurfaceFinish.FROSTED,
            opacityPct = 42,
            blurDp = 28,
            cornerRadiusDp = 26,
            accentKey = "Mint",
            isBuiltIn = true,
            widgets = listOf(
                CollectionWidgetSlot("step_counter", "2×2", 2, 2),
                CollectionWidgetSlot("water_habit", "2×2", 2, 2),
                CollectionWidgetSlot("breathing", "2×2", 2, 2),
                CollectionWidgetSlot("sun_moon_arc", "4×2", 4, 2)
            )
        ),
        GlasoraCollection(
            id = "col_midnight",
            name = "Midnight",
            subtitle = "Low-glare sapphire & violet evening setup",
            wallpaperKey = "midnight",
            material = GlassMaterial.SMOKED,
            finish = SurfaceFinish.OBSIDIAN,
            opacityPct = 70,
            blurDp = 22,
            cornerRadiusDp = 24,
            accentKey = "Indigo",
            isBuiltIn = true,
            widgets = listOf(
                CollectionWidgetSlot("analog_clock", "2×2", 2, 2),
                CollectionWidgetSlot("media_player", "4×2", 4, 2),
                CollectionWidgetSlot("smart_stack", "4×2", 4, 2),
                CollectionWidgetSlot("world_clock", "4×2", 4, 2)
            )
        ),
        GlasoraCollection(
            id = "col_aurora",
            name = "Aurora",
            subtitle = "Luminous dusk coral & crystalline reflections",
            wallpaperKey = "aurora",
            material = GlassMaterial.CRYSTAL,
            finish = SurfaceFinish.CRYSTAL,
            opacityPct = 24,
            blurDp = 16,
            cornerRadiusDp = 28,
            accentKey = "Wallpaper auto",
            isBuiltIn = true,
            widgets = listOf(
                CollectionWidgetSlot("flip_date", "4×2", 4, 2),
                CollectionWidgetSlot("hourly_forecast", "4×2", 4, 2),
                CollectionWidgetSlot("photo_frame", "2×2", 2, 2),
                CollectionWidgetSlot("daily_quotes", "2×2", 2, 2)
            )
        ),
        GlasoraCollection(
            id = "col_arctic",
            name = "Arctic",
            subtitle = "Airy frost light mode with crisp dark typography",
            wallpaperKey = "arctic",
            material = GlassMaterial.PEARL,
            finish = SurfaceFinish.FROSTED,
            opacityPct = 58,
            blurDp = 26,
            cornerRadiusDp = 24,
            accentKey = "Blue",
            highContrastGlass = true,
            isBuiltIn = true,
            widgets = listOf(
                CollectionWidgetSlot("digital_pill", "4×2", 4, 2),
                CollectionWidgetSlot("uv_aqi", "2×2", 2, 2),
                CollectionWidgetSlot("rain_radar", "4×2", 4, 2),
                CollectionWidgetSlot("currency_unit", "2×2", 2, 2)
            )
        )
    )
}

@Serializable
data class CollectionExportPayload(
    val schemaVersion: Int = CollectionValidator.SCHEMA_VERSION,
    val collection: GlasoraCollection
)

object CollectionValidator {
    const val SCHEMA_VERSION = 1
    const val MAX_JSON_CHARS = 16_000
    const val MAX_CUSTOM_COLLECTIONS = 30
    const val MAX_SLOTS = 12
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun exportJson(collection: GlasoraCollection): String =
        json.encodeToString(CollectionExportPayload(SCHEMA_VERSION, collection.copy(isBuiltIn = false)))

    fun parseAndValidate(raw: String): Result<GlasoraCollection> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= MAX_JSON_CHARS) { "Collection JSON is empty or exceeds size limit" }
        val payload = json.decodeFromString<CollectionExportPayload>(trimmed)
        require(payload.schemaVersion in 1..SCHEMA_VERSION) { "Unsupported collection schema version ${payload.schemaVersion}" }
        val c = payload.collection
        val safeSlots = c.widgets.take(MAX_SLOTS).filter { WidgetRegistry.resolveByIdOrAlias(it.widgetId) != null }
        require(safeSlots.isNotEmpty()) { "Collection must include at least one valid widget" }
        c.copy(
            id = c.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "col_custom" }.take(36),
            name = c.name.trim().filterNot { it.isISOControl() }.ifBlank { "Custom Collection" }.take(32),
            subtitle = c.subtitle.trim().filterNot { it.isISOControl() }.take(80),
            opacityPct = c.opacityPct.coerceIn(10, 85),
            blurDp = c.blurDp.coerceIn(0, 40),
            cornerRadiusDp = c.cornerRadiusDp.coerceIn(12, 36),
            textScalePct = c.textScalePct.coerceIn(90, 110),
            isBuiltIn = false,
            widgets = safeSlots
        )
    }
}
