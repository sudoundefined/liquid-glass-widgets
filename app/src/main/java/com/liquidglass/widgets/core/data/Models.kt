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
enum class StudioUiStyle(val key: String, val label: String) {
    PRISMATIC("PRISMATIC", "Prismatic"),
    TIMTIM("TIMTIM", "Timtim");

    companion object {
        fun fromKey(key: String?): StudioUiStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PRISMATIC
    }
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
    val favoriteWallpaperKeys: Set<String> = emptySet(),
    val permissionsBannerDismissed: Boolean = false,
    val uiStyle: String = StudioUiStyle.PRISMATIC.key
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
    val name: String = "Glascend backup",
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
    val presets: List<SavedGlassPreset> = emptyList(),
    // v3 extensions (backward-compatible defaults for v1/v2 backups)
    val customCollections: List<GlasoraCollection> = emptyList(),
    val customTemplatesV2: List<CustomCardTemplateV2> = emptyList(),
    val customMeshSpecs: List<com.liquidglass.widgets.core.glass.MeshWallpaperSpec> = emptyList(),
    val typeDefaults: Map<String, WidgetConfigOverride> = emptyMap(),
    val activeCustomMeshSpecId: String? = null
)

/**
 * Pure JVM validator for full versioned JSON backups (v1/v2 backward-compatible, v3 current).
 */
object BackupValidator {
    const val SUPPORTED_VERSION = 3
    const val MAX_BACKUP_CHARS = 256_000
    const val MAX_BACKUP_BYTES = 256_000

    fun readBounded(input: java.io.InputStream): String {
        val out = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val count = input.read(chunk)
            if (count < 0) break
            if (count == 0) continue
            require(out.size() + count <= MAX_BACKUP_BYTES) { "Backup exceeds the 256 KB size limit." }
            out.write(chunk, 0, count)
        }
        return Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(out.toByteArray())).toString()
    }

    // Bound nesting before invoking the serialization parser, including unknown fields.
    internal fun validateNesting(raw: String) {
        var depth = 0
        var inString = false
        var escaped = false
        for (c in raw) {
            if (inString) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') inString = false
            } else when (c) {
                '"' -> inString = true
                '{', '[' -> { depth++; require(depth <= 32) { "Backup nesting is too deep." } }
                '}', ']' -> depth--
            }
        }
    }
    const val MAX_PRESETS = 100
    const val MAX_COLLECTIONS = 30
    const val MAX_TEMPLATES = 24
    const val MAX_MESH_SPECS = 12
    const val MAX_TYPE_DEFAULTS = 35
    private val validRefresh = setOf(30, 60, 120)
    private val validSizes = setOf("AUTO", "2×2", "4×2")
    private val validDateFormats = setOf("EEE, MMM d", "d MMM", "MMM d", "EEE d MMM", "dd/MM/yyyy", "MM/dd/yyyy", "yyyy-MM-dd")
    private val validCurrencies = setOf("INR", "USD", "EUR", "GBP", "JPY", "AED", "SGD", "AUD", "CAD")
    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun parseAndValidate(rawJson: String): Result<LiquidGlassBackupPayload> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Backup file is empty."))
        if (rawJson.length > MAX_BACKUP_CHARS || rawJson.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return Result.failure(IllegalArgumentException("Backup file exceeds maximum safe size (256 KB)."))
        }
        return runCatching {
            validateNesting(trimmed)
            val payload = jsonParser.decodeFromString(LiquidGlassBackupPayload.serializer(), trimmed)
            if (payload.version !in 1..SUPPORTED_VERSION) {
                throw IllegalArgumentException("Unsupported backup version v${payload.version}.")
            }
            val s = payload.snapshot
            if (s.opacity !in 10..85 || s.blur !in 0..40 || s.rounding !in 8..40) {
                throw IllegalArgumentException("Glass values are out of safe bounds.")
            }
            if (s.material !in PresetValidator.validMaterials || s.finish !in PresetValidator.validFinishes) {
                throw IllegalArgumentException("Unsupported material or finish in backup.")
            }
            val normTheme = s.theme.trim().lowercase().let { if (it == "dusk") "sunset" else it }
            if (normTheme !in PresetValidator.validThemes) {
                throw IllegalArgumentException("Unsupported theme in backup.")
            }
            if (payload.refreshMinutes !in validRefresh) {
                throw IllegalArgumentException("Invalid refresh interval in backup.")
            }
            val safeAccent = PresetValidator.sanitizeAccent(s.accent)
            val safeSize = if (payload.widgetSize in validSizes) payload.widgetSize else "AUTO"
            val safeDateFormat = if (payload.dateFormat in validDateFormats) payload.dateFormat else "EEE, MMM d"
            val safeBase = payload.baseCurrency.uppercase().let { if (it in validCurrencies) it else "USD" }
            val safeTarget = payload.targetCurrency.uppercase().let { if (it in validCurrencies) it else "EUR" }
            val safeBedside = if (payload.bedsideMode in setOf("Standard Dim", "Extra Dim")) payload.bedsideMode else "Standard Dim"
            val safeCity = sanitizeText(payload.city, 64).ifBlank { "Bengaluru" }

            val seenIds = mutableSetOf<String>()
            val safePresets = payload.presets.take(MAX_PRESETS).mapNotNull { p ->
                val cleanName = sanitizeText(p.name, 60)
                val pTheme = p.state.theme.trim().lowercase().let { if (it == "dusk") "sunset" else it }
                if (cleanName.isBlank() ||
                    pTheme !in PresetValidator.validThemes ||
                    p.state.opacity !in 10..85 ||
                    p.state.blur !in 0..40 ||
                    p.state.rounding !in 8..40 ||
                    p.state.material !in PresetValidator.validMaterials ||
                    p.state.finish !in PresetValidator.validFinishes
                ) return@mapNotNull null
                val rawId = sanitizeText(p.id, 64).replace(Regex("[^a-zA-Z0-9_-]"), "")
                val finalId = if (rawId.isNotBlank() && seenIds.add(rawId)) rawId
                else {
                    var idx = seenIds.size + 1
                    while (!seenIds.add("preset_restored_$idx")) idx++
                    "preset_restored_$idx"
                }
                p.copy(
                    id = finalId,
                    name = cleanName,
                    state = p.state.copy(
                        theme = pTheme,
                        accent = PresetValidator.sanitizeAccent(p.state.accent)
                    )
                )
            }

            // Sanitize v3 custom collections
            val safeCollections = payload.customCollections.take(MAX_COLLECTIONS).mapNotNull { col ->
                val validSlots = col.widgets.take(CollectionValidator.MAX_SLOTS)
                    .filter { WidgetRegistry.resolveByIdOrAlias(it.widgetId) != null }
                if (validSlots.isEmpty()) return@mapNotNull null
                col.copy(
                    id = col.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "col_restored" }.take(36),
                    name = sanitizeText(col.name, 32).ifBlank { "Custom Collection" },
                    subtitle = sanitizeText(col.subtitle, 80),
                    opacityPct = col.opacityPct.coerceIn(10, 85),
                    blurDp = col.blurDp.coerceIn(0, 40),
                    cornerRadiusDp = col.cornerRadiusDp.coerceIn(12, 36),
                    textScalePct = col.textScalePct.coerceIn(90, 110),
                    isBuiltIn = false,
                    widgets = validSlots
                )
            }

            // Sanitize v3 Custom Builder V2 templates (blocks content://-only, strips non-content URIs)
            val safeTemplates = payload.customTemplatesV2.take(MAX_TEMPLATES)
                .map { CustomBuilderValidator.sanitize(it).copy(photoUri = null) }.distinctBy { it.id }

            // Sanitize v3 custom mesh wallpaper specs
            val safeMeshSpecs = payload.customMeshSpecs.take(MAX_MESH_SPECS)
                .map { it.sanitized() }.distinctBy { it.id }

            // Sanitize v3 widget-type defaults (only known registry IDs, safe numeric bounds)
            val safeTypeDefaults = payload.typeDefaults.entries
                .filter { (k, _) -> WidgetRegistry.resolveByIdOrAlias(k) != null }
                .take(MAX_TYPE_DEFAULTS)
                .associate { (k, v) ->
                    val clean = v.copy(
                        opacityPct = v.opacityPct?.coerceIn(10, 85),
                        blurDp = v.blurDp?.coerceIn(0, 40),
                        cornerRadiusDp = v.cornerRadiusDp?.coerceIn(12, 36),
                        textScalePct = v.textScalePct.coerceIn(85, 120),
                        customLabel = v.customLabel?.let { sanitizeText(it, 32).ifBlank { null } },
                        // Persisted URI grants are not portable across installations.
                        photoUris = emptyList(),
                        visualConfig = v.visualConfig?.copy(wallpaperUri = null, wallpaperBlurEnabled = false, opacity = v.visualConfig.opacity.coerceIn(0.1f, 0.86f), blurRadiusPx = v.visualConfig.blurRadiusPx.coerceIn(0f, 40f), cornerRadiusDp = v.visualConfig.cornerRadiusDp.coerceIn(8f, 40f), specularIntensity = v.visualConfig.specularIntensity.coerceIn(0f, 1f), tintStrength = v.visualConfig.tintStrength.coerceIn(0f, 1f), cropRect = v.visualConfig.cropRect.clamped()),
                        instanceCityName = null, instanceLat = null, instanceLon = null
                    )
                    k to clean
                }

            val safeActiveMeshId = payload.activeCustomMeshSpecId?.takeIf { id ->
                safeMeshSpecs.any { it.id == id }
            }

            payload.copy(
                name = sanitizeText(payload.name, 60).ifBlank { "Glascend backup" },
                snapshot = s.copy(theme = normTheme, accent = safeAccent),
                widgetSize = safeSize,
                city = safeCity,
                dateFormat = safeDateFormat,
                baseCurrency = safeBase,
                targetCurrency = safeTarget,
                bedsideMode = safeBedside,
                proPreview = false,
                presets = safePresets,
                customCollections = safeCollections,
                customTemplatesV2 = safeTemplates,
                customMeshSpecs = safeMeshSpecs,
                typeDefaults = safeTypeDefaults,
                activeCustomMeshSpecId = safeActiveMeshId
            )
        }
    }

    internal fun sanitizeText(raw: String, maxLen: Int): String =
        raw.filter { it >= ' ' || it == '\t' }.trim().take(maxLen)
}

/**
 * Pure JVM validator matching the Glasora JSON preset schema.
 */
object PresetValidator {
    const val MAX_PRESET_CHARS = 8_192
    val validMaterials: Set<String> = setOf(
        "Adaptive", "Clear", "Frosted", "Smoked", "Crystal", "Satin", "Obsidian", "Pearl"
    )
    val validFinishes: Set<String> = setOf("Crystal", "Frosted", "Satin", "Obsidian")
    val validThemes: Set<String> = setOf("midnight", "aurora", "arctic", "emerald", "sunset", "dusk", "obsidian")
    val validAccents: Set<String> = setOf("Dynamic", "Wallpaper auto", "Mint", "Blue", "Cyan", "Indigo")

    private val sharedJson = Json { ignoreUnknownKeys = true }
    private val prettyJson = Json { prettyPrint = true; encodeDefaults = true }

    fun sanitizeAccent(raw: String?): String {
        val candidate = raw?.trim().orEmpty()
        return validAccents.firstOrNull { it.equals(candidate, ignoreCase = true) } ?: "Dynamic"
    }

    fun encodeShareJson(preset: SavedGlassPreset): String = prettyJson.encodeToString(
        PresetSharePayload.serializer(),
        PresetSharePayload(
            name = BackupValidator.sanitizeText(preset.name, 60),
            theme = preset.state.theme,
            material = preset.state.material,
            finish = preset.state.finish,
            opacity = preset.state.opacity,
            blur = preset.state.blur,
            rounding = preset.state.rounding,
            accent = sanitizeAccent(preset.state.accent),
            autoNight = preset.state.autoNight
        )
    )

    fun parseAndValidate(rawJson: String): Result<SavedGlassPreset> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Paste a valid JSON preset."))
        if (trimmed.length > MAX_PRESET_CHARS) {
            return Result.failure(IllegalArgumentException("Preset code exceeds maximum safe size (8 KB)."))
        }
        return runCatching {
            val obj = sharedJson.parseToJsonElement(trimmed).jsonObject
            val name = BackupValidator.sanitizeText(
                obj["name"]?.jsonPrimitive?.takeIf { it.isString }?.content.orEmpty(),
                60
            )
            val theme = obj["theme"]?.jsonPrimitive?.takeIf { it.isString }?.content?.trim()?.lowercase().orEmpty()
            val material = obj["material"]?.jsonPrimitive?.takeIf { it.isString }?.content?.trim().orEmpty()
            val finish = obj["finish"]?.jsonPrimitive?.takeIf { it.isString }?.content?.trim().orEmpty()
            val opacity = obj["opacity"]?.jsonPrimitive?.intOrNull
            val blur = obj["blur"]?.jsonPrimitive?.intOrNull
            val rounding = obj["rounding"]?.jsonPrimitive?.intOrNull
            val accent = sanitizeAccent(obj["accent"]?.jsonPrimitive?.takeIf { it.isString }?.content)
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
                name = name,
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
    val finish: SurfaceFinish? = null,
    val opacityPct: Int? = null,
    val blurDp: Int? = null,
    val cornerRadiusDp: Int? = null,
    val flipModeOverride: String? = null, // "AUTO", "FLIP", "DATE"
    val worldZones: List<String> = listOf("Asia/Kolkata", "Europe/London", "America/New_York", "Asia/Tokyo"),
    val photoUris: List<String> = emptyList(),
    val photoCaption: String = "Captured Moment",
    val activePhotoIndex: Int = 0,
    val countdownId: String? = null,
    val converterMode: UnitConversionMode = UnitConversionMode.CURRENCY,
    val textScalePct: Int = 100,
    // v1.3 multi-instance & My Widgets 2.0 fields (backward-compatible defaults)
    val customLabel: String? = null,
    val smartContrastOverride: Boolean? = null,
    val highContrastOverride: Boolean? = null,
    val instanceCityName: String? = null,
    val instanceLat: Double? = null,
    val instanceLon: Double? = null,
    val customTemplateId: String? = null,
    // Legacy field kept for backward-compatible JSON deserialization
    val lastRefreshedMs: Long = 0L,
    // v1.3.1 separated lifecycle timestamps (never fabricated)
    val lastRefreshRequestedMs: Long = 0L,
    val lastFetchSuccessMs: Long = 0L,
    val lastRenderSuccessMs: Long = 0L,
    val visualConfig: GlassStyleConfig? = null
) {
    /** Pin only this widget to the factory appearance, even over a custom global or type style. */
    fun withGalleryStyle(): WidgetConfigOverride = withoutVisualOverrides().copy(visualConfig = GlassStyleConfig())

    fun withoutVisualOverrides(): WidgetConfigOverride = copy(preset = null, finish = null, opacityPct = null, blurDp = null, cornerRadiusDp = null, smartContrastOverride = null, highContrastOverride = null, visualConfig = null)
}

@Serializable
data class HourlyPoint(
    val timeIso: String,
    val tempC: Double,
    val weatherCode: Int?,
    val precipPct: Int?,
    val isDay: Boolean? = null
)

@Serializable
data class DailyPoint(
    val dateIso: String,
    val minC: Double,
    val maxC: Double,
    val weatherCode: Int?,
    val uvMax: Double?,
    val sunriseIso: String,
    val sunsetIso: String
)

@Serializable
data class WeatherSnapshot(
    val cityName: String = "",
    val currentTempC: Double = 0.0,
    val feelsLikeC: Double? = null,
    val humidityPct: Int? = null,
    val windKmh: Double? = null,
    val weatherCode: Int? = null,
    val isDay: Boolean? = null,
    val uvIndex: Double? = null,
    val usAqi: Int? = null,
    val hourly: List<HourlyPoint> = emptyList(),
    val daily: List<DailyPoint> = emptyList(),
    val updatedAtMs: Long = 0L,
    val lastError: String? = null,
    val locationKey: String = "",
    val resolvedLat: Double? = null,
    val resolvedLon: Double? = null,
    val isGpsResolved: Boolean = false,
    val permissionMissing: Boolean = false,
    val measurementSchema: Int = 0
) {
    val hasData: Boolean get() = updatedAtMs > 0L

    fun status(
        ttlMs: Long = WeatherRepository.CACHE_TTL_MS,
        nowMs: Long = System.currentTimeMillis()
    ): DataStatus = DataStateResolver.resolve(
        hasData = hasData,
        updatedAtMs = updatedAtMs,
        ttlMs = ttlMs,
        hasPermission = !permissionMissing,
        lastError = lastError,
        nowMs = nowMs
    )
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
    val rate: Double? = null,
    val amount: Double = 1000.0,
    val source: String = "",
    val updatedAtMs: Long = 0L,
    val lastError: String? = null
) {
    val hasData: Boolean get() = updatedAtMs > 0L && rate != null && !rate.isNaN() && rate > 0.0

    fun status(
        ttlMs: Long = CurrencyRepository.CACHE_TTL_MS,
        nowMs: Long = System.currentTimeMillis()
    ): DataStatus = DataStateResolver.resolve(
        hasData = hasData,
        updatedAtMs = updatedAtMs,
        ttlMs = ttlMs,
        hasPermission = true,
        lastError = lastError,
        nowMs = nowMs
    )
}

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
    val consumedMl: Int = 0,
    val goalMl: Int = 2500,
    val habitTitle: String = "Morning Stretch",
    val habitDoneToday: Boolean = false
)

data class BatteryAccessory(
    val name: String,
    val levelPct: Int?,
    val isCharging: Boolean = false,
    val isPhone: Boolean = false,
    val isAvailable: Boolean = levelPct != null,
    val power: PhonePower = PhonePower.UNKNOWN
)

data class StorageStats(
    val usedBytes: Long?,
    val totalBytes: Long?
) {
    val isAvailable: Boolean get() = usedBytes != null && totalBytes != null && totalBytes > 0L
    val freeBytes: Long get() = if (isAvailable) (totalBytes!! - usedBytes!!).coerceAtLeast(0L) else 0L
    val usedFraction: Float get() = if (isAvailable) (usedBytes!!.toFloat() / totalBytes!!.toFloat()).coerceIn(0f, 1f) else 0f
}

data class RamStats(
    val usedBytes: Long?,
    val totalBytes: Long?
) {
    val isAvailable: Boolean get() = usedBytes != null && totalBytes != null && totalBytes > 0L
    val availableBytes: Long get() = if (isAvailable) (totalBytes!! - usedBytes!!).coerceAtLeast(0L) else 0L
    val usedFraction: Float get() = if (isAvailable) (usedBytes!!.toFloat() / totalBytes!!.toFloat()).coerceIn(0f, 1f) else 0f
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
    val endEpochMs: Long = 0L,
    val endElapsedMs: Long = 0L,
    val bootCount: Int? = null
) {
    fun computeRemainingMs(nowEpochMs: Long, nowElapsedMs: Long, currentBootCount: Int? = null): Long {
        val totalMs = if (isBreak) 5 * 60_000L else 25 * 60_000L
        if (!running) return remainingMs.coerceIn(0L, totalMs)
        val raw = when {
            endElapsedMs > 0L && nowElapsedMs > 0L && (currentBootCount == null || bootCount == currentBootCount) && endElapsedMs >= nowElapsedMs - totalMs -> endElapsedMs - nowElapsedMs
            endEpochMs > 0L -> endEpochMs - nowEpochMs
            else -> 0L
        }
        return raw.coerceIn(0L, totalMs)
    }
}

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
    OPEN_APP("Open Glascend"),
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
