package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.SurfaceFinish
import com.liquidglass.widgets.core.util.UnitConversionMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
enum class AppAppearance(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

@Serializable
data class StudioUiPrefs(
    val onboardingDone: Boolean = false,
    val appearance: AppAppearance = AppAppearance.SYSTEM,
    val dynamicColor: Boolean = true,
    val defaultWidgetSize: String = "AUTO",
    val refreshMinutes: Int = 30,
    val batterySaver: Boolean = false,
    val proPreview: Boolean = false,
    val dateFormat: String = "EEE, MMM d",
    val bedsideMode: String = "Standard Dim",
    val bedsideEnabled: Boolean = false,
    val bedsideQuickTile: Boolean = true,
    val appliedThemeKey: String = "midnight",
    val favoriteWidgetIds: Set<String> = emptySet(),
    val addedWidgetIds: Set<String> = emptySet(),
    val favoriteWallpaperKeys: Set<String> = emptySet()
)

@Serializable
data class AppearanceSnapshot(
    val appearance: AppAppearance = AppAppearance.SYSTEM,
    val dynamicColor: Boolean = true
)

@Serializable
data class GlassPresetSnapshot(
    val theme: String = "midnight",
    val material: String = "Adaptive",
    val finish: String = "Frosted",
    val opacity: Int = 28,
    val blur: Int = 26,
    val rounding: Int = 24,
    val accent: String = "Dynamic",
    val autoNight: Boolean = false
) {
    fun applyTo(base: GlassStyleConfig): GlassStyleConfig {
        val mat = GlassMaterial.fromLabel(material)
        val wall = ProceduralWallpaperGenerator.findByKey(theme)
        return base.copy(
            proceduralWallpaperId = wall.id,
            wallpaperUri = null,
            glassMaterial = mat,
            preset = mat.toLegacyPreset(),
            finish = SurfaceFinish.fromLabel(finish),
            opacity = (opacity.coerceIn(10, 85) / 100f),
            blurRadiusPx = blur.coerceIn(0, 40).toFloat(),
            cornerRadiusDp = rounding.coerceIn(8, 40).toFloat(),
            accentKey = accent.take(24).ifBlank { "Dynamic" },
            autoDayNight = autoNight
        )
    }

    companion object {
        fun fromConfig(config: GlassStyleConfig): GlassPresetSnapshot {
            val wall = ProceduralWallpaperGenerator.findByKey(config.proceduralWallpaperId)
            return GlassPresetSnapshot(
                theme = wall.collectionKey,
                material = config.glassMaterial.label,
                finish = config.finish.label,
                opacity = (config.opacity * 100f).toInt().coerceIn(10, 85),
                blur = config.blurRadiusPx.toInt().coerceIn(0, 40),
                rounding = config.cornerRadiusDp.toInt().coerceIn(8, 40),
                accent = config.accentKey.ifBlank { "Dynamic" },
                autoNight = config.autoDayNight
            )
        }
    }
}

@Serializable
data class SavedGlassPreset(
    val id: String,
    val name: String,
    val state: GlassPresetSnapshot
)

@Serializable
data class PresetSharePayload(
    val name: String,
    val theme: String,
    val material: String,
    val finish: String,
    val opacity: Int,
    val blur: Int,
    val rounding: Int,
    val accent: String = "Dynamic",
    val autoNight: Boolean = false
)

@Serializable
data class LiquidGlassBackupPayload(
    val name: String = "Glasora backup",
    val version: Int = 1,
    val snapshot: GlassPresetSnapshot,
    val appearance: AppAppearance,
    val dynamicColor: Boolean,
    val widgetSize: String,
    val refreshMinutes: Int,
    val batterySaver: Boolean,
    val proPreview: Boolean = false,
    val city: String,
    val useFahrenheit: Boolean,
    val use24HourClock: Boolean,
    val dateFormat: String,
    val baseCurrency: String,
    val targetCurrency: String,
    val bedsideMode: String,
    val bedsideEnabled: Boolean,
    val bedsideQuickTile: Boolean,
    val presets: List<SavedGlassPreset> = emptyList()
)

/**
 * Pure JVM validator for full versioned JSON backups (LG-015).
 */
object BackupValidator {
    const val SUPPORTED_VERSION = 1
    private val validRefresh = setOf(30, 60, 120)
    private val validSizes = setOf("AUTO", "2×2", "4×2")
    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun parseAndValidate(rawJson: String): Result<LiquidGlassBackupPayload> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Backup file is empty."))
        return runCatching {
            val payload = jsonParser.decodeFromString(LiquidGlassBackupPayload.serializer(), trimmed)
            if (payload.version != SUPPORTED_VERSION) {
                throw IllegalArgumentException("Unsupported backup version v${payload.version}.")
            }
            val s = payload.snapshot
            if (s.opacity !in 10..85 || s.blur !in 0..40 || s.rounding !in 8..40) {
                throw IllegalArgumentException("Glass values are out of safe bounds.")
            }
            if (s.material !in PresetValidator.validMaterials || s.finish !in PresetValidator.validFinishes) {
                throw IllegalArgumentException("Unsupported material or finish in backup.")
            }
            if (payload.refreshMinutes !in validRefresh) {
                throw IllegalArgumentException("Invalid refresh interval in backup.")
            }
            val safeSize = if (payload.widgetSize in validSizes) payload.widgetSize else "AUTO"
            val safePresets = payload.presets.filter { p ->
                p.name.isNotBlank() &&
                    p.state.opacity in 10..85 &&
                    p.state.blur in 0..40 &&
                    p.state.rounding in 8..40 &&
                    p.state.material in PresetValidator.validMaterials &&
                    p.state.finish in PresetValidator.validFinishes
            }.map { it.copy(name = it.name.trim().take(60)) }

            payload.copy(
                widgetSize = safeSize,
                city = payload.city.trim().take(64).ifBlank { "Bengaluru" },
                proPreview = false,
                presets = safePresets
            )
        }
    }
}

/**
 * Pure JVM validator matching the Liquid Glass JSON preset schema.
 */
object PresetValidator {
    val validMaterials: Set<String> = setOf(
        "Adaptive", "Clear", "Frosted", "Smoked", "Crystal", "Satin", "Obsidian", "Pearl"
    )
    val validFinishes: Set<String> = setOf("Crystal", "Frosted", "Satin", "Obsidian")
    val validThemes: Set<String> = setOf("midnight", "aurora", "arctic", "emerald", "sunset", "dusk", "obsidian")

    private val prettyJson = Json { prettyPrint = true; encodeDefaults = true }

    fun encodeShareJson(preset: SavedGlassPreset): String = prettyJson.encodeToString(
        PresetSharePayload.serializer(),
        PresetSharePayload(
            name = preset.name.take(60),
            theme = preset.state.theme,
            material = preset.state.material,
            finish = preset.state.finish,
            opacity = preset.state.opacity,
            blur = preset.state.blur,
            rounding = preset.state.rounding,
            accent = preset.state.accent,
            autoNight = preset.state.autoNight
        )
    )

    fun parseAndValidate(rawJson: String): Result<SavedGlassPreset> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Paste a valid JSON preset."))
        return runCatching {
            val obj = Json.parseToJsonElement(trimmed).jsonObject
            val name = obj["name"]?.jsonPrimitive?.takeIf { it.isString }?.content?.trim().orEmpty()
            val theme = obj["theme"]?.jsonPrimitive?.takeIf { it.isString }?.content?.lowercase().orEmpty()
            val material = obj["material"]?.jsonPrimitive?.takeIf { it.isString }?.content.orEmpty()
            val finish = obj["finish"]?.jsonPrimitive?.takeIf { it.isString }?.content.orEmpty()
            val opacity = obj["opacity"]?.jsonPrimitive?.intOrNull
            val blur = obj["blur"]?.jsonPrimitive?.intOrNull
            val rounding = obj["rounding"]?.jsonPrimitive?.intOrNull
            val accent = obj["accent"]?.jsonPrimitive?.takeIf { it.isString }?.content?.trim()?.take(24)
                ?.ifBlank { "Dynamic" } ?: "Dynamic"
            val autoNight = obj["autoNight"]?.jsonPrimitive?.booleanOrNull ?: false

            val valid = name.isNotEmpty() &&
                theme in validThemes &&
                material in validMaterials &&
                finish in validFinishes &&
                opacity != null && opacity in 10..85 &&
                blur != null && blur in 0..40 &&
                rounding != null && rounding in 8..40

            if (!valid) {
                throw IllegalArgumentException("This code does not match the preset format.")
            }

            SavedGlassPreset(
                id = "preset_${System.currentTimeMillis()}_${(100..999).random()}",
                name = name.take(60),
                state = GlassPresetSnapshot(
                    theme = if (theme == "dusk") "sunset" else theme,
                    material = material,
                    finish = finish,
                    opacity = opacity!!,
                    blur = blur!!,
                    rounding = rounding!!,
                    accent = accent,
                    autoNight = autoNight
                )
            )
        }.recoverCatching { err ->
            if (err.message == "This code does not match the preset format.") throw err
            throw IllegalArgumentException("Paste a valid JSON preset.")
        }
    }
}

@Serializable
data class UnitsConfig(
    val useFahrenheit: Boolean = false,
    val useMph: Boolean = false,
    val use24HourClock: Boolean = false,
    val cityName: String = "Bengaluru",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val useGpsLocation: Boolean = true,
    val baseCurrency: String = "INR",
    val targetCurrency: String = "USD",
    val secondaryCityName: String = "",
    val secondaryLat: Double = 0.0,
    val secondaryLon: Double = 0.0
)

@Serializable
data class WidgetConfigOverride(
    val preset: GlassPreset? = null,
    val flipModeOverride: String? = null, // "AUTO", "FLIP", "DATE"
    val worldZones: List<String> = listOf("Asia/Kolkata", "Europe/London", "America/New_York", "Asia/Tokyo"),
    val photoUris: List<String> = emptyList(),
    val photoCaption: String = "Captured Moment",
    val activePhotoIndex: Int = 0,
    val countdownId: String? = null,
    val converterMode: UnitConversionMode = UnitConversionMode.CURRENCY,
    val textScalePct: Int = 100
)

@Serializable
data class HourlyPoint(
    val timeIso: String,
    val tempC: Double,
    val weatherCode: Int,
    val precipPct: Int,
    val isDay: Boolean = true
)

@Serializable
data class DailyPoint(
    val dateIso: String,
    val minC: Double,
    val maxC: Double,
    val weatherCode: Int,
    val uvMax: Double,
    val sunriseIso: String,
    val sunsetIso: String
)

@Serializable
data class WeatherSnapshot(
    val cityName: String = "",
    val currentTempC: Double = 0.0,
    val feelsLikeC: Double = 0.0,
    val humidityPct: Int = 0,
    val windKmh: Double = 0.0,
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val uvIndex: Double = 0.0,
    val usAqi: Int? = null,
    val hourly: List<HourlyPoint> = emptyList(),
    val daily: List<DailyPoint> = emptyList(),
    val updatedAtMs: Long = 0L,
    val lastError: String? = null
) {
    val hasData: Boolean get() = updatedAtMs > 0L
}

@Serializable
data class GeoCity(
    val name: String,
    val admin1: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = listOf(name, admin1, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

@Serializable
data class CurrencySnapshot(
    val base: String = "INR",
    val target: String = "USD",
    val rate: Double = 0.0119,
    val amount: Double = 1000.0,
    val source: String = "Cached",
    val updatedAtMs: Long = 0L
)

@Serializable
data class CountdownEvent(
    val id: String,
    val title: String,
    val targetEpochMs: Long,
    val startEpochMs: Long
)

@Serializable
data class QuoteItem(
    val text: String,
    val author: String
)

@Serializable
data class HydrationState(
    val dateKey: String = "",
    val consumedMl: Int = 750,
    val goalMl: Int = 2500,
    val habitTitle: String = "Morning Stretch",
    val habitDoneToday: Boolean = false
)

data class BatteryAccessory(
    val name: String,
    val levelPct: Int,
    val isCharging: Boolean = false,
    val isPhone: Boolean = false
)

data class StorageStats(
    val usedBytes: Long,
    val totalBytes: Long
) {
    val freeBytes: Long get() = (totalBytes - usedBytes).coerceAtLeast(0L)
    val usedFraction: Float get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class RamStats(
    val usedBytes: Long,
    val totalBytes: Long
) {
    val availableBytes: Long get() = (totalBytes - usedBytes).coerceAtLeast(0L)
    val usedFraction: Float get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AppUsageEntry(
    val appName: String,
    val minutes: Long
)

data class ScreenTimeSummary(
    val hasPermission: Boolean,
    val totalMinutes: Long,
    val topApps: List<AppUsageEntry>
)

data class DataUsageSummary(
    val hasPermission: Boolean,
    val wifiTodayBytes: Long,
    val mobileTodayBytes: Long,
    val wifiMonthBytes: Long,
    val mobileMonthBytes: Long
)

@Serializable
data class SmartStackConfig(
    val slides: List<String> = listOf("WEATHER", "CLOCK", "BATTERY", "STEPS", "QUOTE"),
    val activeIndex: Int = 0
) {
    companion object {
        val ALL_SLIDES: List<String> = listOf("WEATHER", "CLOCK", "BATTERY", "STEPS", "QUOTE", "DATA")
    }
}

@Serializable
data class TaskItem(
    val title: String,
    val done: Boolean = false
)

@Serializable
data class PomodoroState(
    val running: Boolean = false,
    val isBreak: Boolean = false,
    val remainingMs: Long = 25 * 60_000L,
    val endEpochMs: Long = 0L
)

@Serializable
data class ComposerSlot(
    val id: String,
    val widgetId: String,
    val spanCols: Int = 2,
    val spanRows: Int = 2
)

@Serializable
data class ExpenseState(
    val dateKey: String = "",
    val spent: Int = 0,
    val budget: Int = 2000
)

@Serializable
data class BreathingState(
    val phase: Int = 0, // 0 = INHALE 4s, 1 = HOLD 7s, 2 = EXHALE 8s
    val completedCycles: Int = 0
)

@Serializable
data class NetworkBaseline(
    val rxBytes: Long = -1L,
    val txBytes: Long = -1L,
    val capturedAtMs: Long = 0L
)

@Serializable
enum class CustomWidgetMetric(val label: String) {
    CLOCK("Live Clock"),
    DATE("Today Date"),
    BATTERY("Battery %"),
    WEATHER("Weather"),
    NOTE("Saved Note"),
    CUSTOM_TEXT("Custom Text")
}

@Serializable
enum class CustomWidgetTapAction(val label: String) {
    OPEN_APP("Open Glasora"),
    REFRESH("Refresh Card"),
    OPEN_CALENDAR("Calendar"),
    OPEN_CLOCK("Clock App")
}

@Serializable
data class CustomWidgetTemplate(
    val title: String = "CUSTOM CARD",
    val subtitle: String = "Tap to customize in Builder",
    val metric: CustomWidgetMetric = CustomWidgetMetric.CLOCK,
    val customValue: String = "Focus",
    val showKicker: Boolean = true,
    val tapAction: CustomWidgetTapAction = CustomWidgetTapAction.OPEN_APP
)
