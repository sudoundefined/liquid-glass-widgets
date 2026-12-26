package com.liquidglass.widgets.core.data

import android.content.Context
import com.liquidglass.widgets.core.glass.GlassAccent
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.NormalizedRect
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.SurfaceFinish
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/** Explicit allowlist: this format cannot deserialize URI grants, widget IDs, or live state. */
@Serializable
data class PortableGlassAppearance(
    val preset: GlassPreset,
    val material: GlassMaterial,
    val finish: SurfaceFinish,
    val opacity: Float,
    val specular: Float,
    val cornerDp: Float,
    val blurPx: Float,
    val tint: Float,
    val grain: Boolean,
    val wallpaperBlur: Boolean,
    val builtInWallpaper: String,
    val crop: NormalizedRect,
    val accent: String,
    val autoDayNight: Boolean,
    val smartContrast: Boolean,
    val highContrast: Boolean
) {
    fun toStyle(): GlassStyleConfig = GlassStyleConfig(
        preset = preset, glassMaterial = material, finish = finish,
        opacity = opacity, specularIntensity = specular, cornerRadiusDp = cornerDp,
        blurRadiusPx = blurPx, tintStrength = tint, grainEnabled = grain,
        wallpaperBlurEnabled = wallpaperBlur, proceduralWallpaperId = builtInWallpaper,
        cropRect = crop, accentKey = accent, autoDayNight = autoDayNight,
        smartContrastEnabled = smartContrast, highContrastGlass = highContrast
    )

    companion object {
        fun fromStyle(style: GlassStyleConfig): PortableGlassAppearance {
            val externalBackdrop = !style.wallpaperUri.isNullOrBlank() || !style.customMeshSpecId.isNullOrBlank()
            return PortableGlassAppearance(
                style.preset, style.glassMaterial, style.finish,
                style.opacity, style.specularIntensity, style.cornerRadiusDp, style.blurRadiusPx,
                style.tintStrength, style.grainEnabled, style.wallpaperBlurEnabled && !externalBackdrop,
                ProceduralWallpaperGenerator.findByKey(style.proceduralWallpaperId).id,
                style.cropRect.clamped(), GlassAccent.fromLabel(style.accentKey).label,
                style.autoDayNight, style.smartContrastEnabled, style.highContrastGlass
            )
        }
    }
}

@Serializable
data class PortableWidgetContent(
    val label: String? = null,
    val tasks: List<TaskItem>? = null,
    val notes: List<String>? = null,
    val stackSlides: List<String>? = null
)

@Serializable
data class PortableWidgetProfile(
    val schema: String,
    val version: Int,
    val widgetTypeId: String,
    val appearance: PortableGlassAppearance,
    val textScalePct: Int,
    val content: PortableWidgetContent? = null
) {
    /** Apply only the selected fields; local identifiers, photos and lifecycle data stay intact. */
    fun applyTo(target: WidgetConfigOverride, includeContent: Boolean): WidgetConfigOverride =
        target.withoutVisualOverrides().copy(
            visualConfig = appearance.toStyle(), textScalePct = textScalePct,
            customLabel = if (includeContent && content != null) content.label else target.customLabel
        )
}

object PortableWidgetProfileCodec {
    const val SCHEMA = "glasora-widget-profile"
    const val VERSION = 1
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false }

    fun validate(profile: PortableWidgetProfile): PortableWidgetProfile {
        require(profile.schema == SCHEMA && profile.version == VERSION) { "Unsupported widget profile" }
        require(WidgetRegistry.catalog.any { it.id == profile.widgetTypeId }) { "Unknown widget type" }
        require(profile.textScalePct in 85..120) { "Invalid text scale" }
        val a = profile.appearance
        require(a.opacity in 0.10f..0.86f && a.specular in 0f..1f &&
            a.cornerDp in 8f..40f && a.blurPx in 0f..40f && a.tint in 0f..1f) { "Invalid optical settings" }
        val r = a.crop
        require(r.left in 0f..1f && r.top in 0f..1f && r.width in 0.05f..1f &&
            r.height in 0.05f..1f && r.left + r.width <= 1.000001f &&
            r.top + r.height <= 1.000001f) { "Invalid crop" }
        require(ProceduralWallpaperGenerator.presets.any { it.id == a.builtInWallpaper }) { "Unknown wallpaper" }
        require(GlassAccent.entries.any { it.label == a.accent }) { "Unknown accent" }
        profile.content?.let { c ->
            require(c.label == null || c.label.length <= 32) { "Label too long" }
            c.tasks?.let { tasks ->
                require(profile.widgetTypeId == "tasks" && tasks.size <= 100 &&
                    tasks.all { it.title.length <= 256 }) { "Invalid tasks" }
            }
            c.notes?.let { notes ->
                require(profile.widgetTypeId == "notes" && notes.size <= 100 &&
                    notes.all { it.length <= 2048 }) { "Invalid notes" }
            }
            c.stackSlides?.let { slides ->
                require(profile.widgetTypeId == "smart_stack" && slides.isNotEmpty() &&
                    slides.size <= SmartStackConfig.ALL_SLIDES.size &&
                    slides.distinct().size == slides.size &&
                    slides.all { it in SmartStackConfig.ALL_SLIDES }) { "Invalid stack slides" }
            }
        }
        return profile
    }

    fun decode(raw: String): PortableWidgetProfile {
        require(raw.length <= BackupValidator.MAX_BACKUP_CHARS &&
            raw.toByteArray(Charsets.UTF_8).size <= BackupValidator.MAX_BACKUP_BYTES) { "Profile exceeds 256 KB" }
        BackupValidator.validateNesting(raw)
        return validate(json.decodeFromString(PortableWidgetProfile.serializer(), raw))
    }

    fun encode(profile: PortableWidgetProfile): String {
        val raw = json.encodeToString(validate(profile))
        require(raw.toByteArray(Charsets.UTF_8).size <= BackupValidator.MAX_BACKUP_BYTES) { "Profile exceeds 256 KB" }
        return raw
    }
}

/**
 * Stores a single parsed [PortableWidgetProfile] confirmation draft in app-private cache storage
 * so the confirmation dialog survives configuration changes and process death without exceeding
 * Android's Binder saved-instance-state transaction limits.
 */
object PendingProfileDraftStore {
    private const val FILE_NAME = "pending_profile_import.json"
    private const val TMP_SUFFIX = ".tmp"

    fun draftFile(cacheDir: File): File = File(cacheDir, FILE_NAME)

    fun save(context: Context, profile: PortableWidgetProfile) = save(context.cacheDir, profile)

    fun save(cacheDir: File, profile: PortableWidgetProfile) {
        val raw = PortableWidgetProfileCodec.encode(profile).toByteArray(Charsets.UTF_8)
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val target = draftFile(cacheDir)
        val tmp = File(cacheDir, FILE_NAME + TMP_SUFFIX)
        try {
            FileOutputStream(tmp).use { out ->
                out.write(raw)
                out.flush()
                runCatching { out.fd.sync() }
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } catch (t: Throwable) {
            tmp.delete()
            throw t
        }
    }

    fun load(context: Context, expectedWidgetTypeId: String): PortableWidgetProfile? =
        load(context.cacheDir, expectedWidgetTypeId)

    fun load(cacheDir: File, expectedWidgetTypeId: String): PortableWidgetProfile? {
        val target = draftFile(cacheDir)
        if (!target.isFile) return null
        return try {
            val raw = FileInputStream(target).use { BackupValidator.readBounded(it) }
            val profile = PortableWidgetProfileCodec.decode(raw)
            if (profile.widgetTypeId != expectedWidgetTypeId) {
                clear(cacheDir)
                null
            } else {
                profile
            }
        } catch (_: Exception) {
            clear(cacheDir)
            null
        }
    }

    fun clear(context: Context) = clear(context.cacheDir)

    fun clear(cacheDir: File) {
        File(cacheDir, FILE_NAME + TMP_SUFFIX).delete()
        draftFile(cacheDir).delete()
    }
}
