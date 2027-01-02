package com.liquidglass.widgets.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.util.CalculatorState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Locale

private val Context.glassDataStore: DataStore<Preferences> by preferencesDataStore(name = "liquid_glass_prefs")

object DefaultQuotes {
    val curated: List<QuoteItem> = listOf(
        QuoteItem("Simplicity is about subtracting the obvious and adding the meaningful.", "John Maeda"),
        QuoteItem("Details are not the details. They make the design.", "Charles Eames"),
        QuoteItem("The best way to predict the future is to invent it.", "Alan Kay"),
        QuoteItem("Small daily improvements over time lead to stunning results.", "Robin Sharma"),
        QuoteItem("Clarity affords focus.", "Thomas Leonard"),
        QuoteItem("Move calmly, build deliberately, keep what matters.", "Studio Note"),
        QuoteItem("What you do every day matters more than what you do once in a while.", "Gretchen Rubin"),
        QuoteItem("Design is the silent ambassador of your attention.", "Paul Rand"),
        QuoteItem("Consistency turns tiny habits into lasting momentum.", "James Clear"),
        QuoteItem("Make it simple, but significant.", "Don Draper")
    )
}

class GlassPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val GLASS_CONFIG = stringPreferencesKey("glass_config")
        val UNITS_CONFIG = stringPreferencesKey("units_config")
        val WEATHER_CACHE = stringPreferencesKey("weather_cache")
        val CURRENCY_CACHE = stringPreferencesKey("currency_cache")
        val HYDRATION_STATE = stringPreferencesKey("hydration_state")
        val QUOTE_INDEX = intPreferencesKey("quote_index")
        val CUSTOM_QUOTES = stringPreferencesKey("custom_quotes")
        val COUNTDOWNS = stringPreferencesKey("countdowns")
        val CALC_STATE = stringPreferencesKey("calc_state")
        val TORCH_ON = booleanPreferencesKey("torch_on")
        val STEP_DATE = stringPreferencesKey("step_date")
        val STEP_BASELINE = longPreferencesKey("step_baseline")
        val STEP_TODAY = longPreferencesKey("step_today")
        val STEP_CARRY_OVER = longPreferencesKey("step_carry_over")
        val BT_BATTERY_MAP = stringPreferencesKey("bt_battery_map")
        val UI_PREFS = stringPreferencesKey("studio_ui_prefs")
        val SAVED_PRESETS = stringPreferencesKey("saved_glass_presets")
        val PREVIOUS_GLASS_SNAPSHOT = stringPreferencesKey("previous_glass_snapshot")
        val APPEARANCE_PREVIOUS = stringPreferencesKey("appearance_previous")
        val SMART_STACK = stringPreferencesKey("smart_stack_config")
        val TASKS = stringPreferencesKey("tasks_list")
        val NOTES = stringPreferencesKey("quick_notes_list")
        val NOTE_INDEX = intPreferencesKey("quick_note_index")
        val POMODORO = stringPreferencesKey("pomodoro_state")
        val COMPOSER_SLOTS = stringPreferencesKey("composer_slots")
        val REDO_GLASS_SNAPSHOT = stringPreferencesKey("redo_glass_snapshot")
        val SECONDARY_WEATHER_CACHE = stringPreferencesKey("secondary_weather_cache")
        val EXPENSE_STATE = stringPreferencesKey("expense_state")
        val BREATHING_STATE = stringPreferencesKey("breathing_state")
        val NETWORK_BASELINE = stringPreferencesKey("network_baseline")
        val CUSTOM_WIDGET_TEMPLATE = stringPreferencesKey("custom_widget_template")
        fun widgetOverride(id: Int) = stringPreferencesKey("widget_override_$id")
        fun widgetTasks(id: Int) = stringPreferencesKey("tasks_widget_$id")
        fun widgetNotes(id: Int) = stringPreferencesKey("notes_widget_$id")
        fun widgetNoteIndex(id: Int) = intPreferencesKey("note_index_widget_$id")
        fun widgetPomodoro(id: Int) = stringPreferencesKey("pomodoro_widget_$id")
        fun widgetSmartStack(id: Int) = stringPreferencesKey("smart_stack_widget_$id")
        fun widgetTypeDefault(typeId: String) = stringPreferencesKey("widget_type_default_$typeId")
        fun widgetWeatherCache(id: Int) = stringPreferencesKey("weather_cache_widget_$id")
        val CUSTOM_COLLECTIONS = stringPreferencesKey("custom_collections_v1")
        val CUSTOM_TEMPLATES_V2 = stringPreferencesKey("custom_templates_v2")
        val CUSTOM_MESH_SPECS = stringPreferencesKey("custom_mesh_specs_v1")
    }

    val glassConfigFlow: Flow<GlassStyleConfig> = context.glassDataStore.data.map { it[Keys.GLASS_CONFIG] }.distinctUntilChanged().map { raw ->
        decode(raw, GlassStyleConfig())
    }

    val unitsConfigFlow: Flow<UnitsConfig> = context.glassDataStore.data.map { it[Keys.UNITS_CONFIG] }.distinctUntilChanged().map { raw ->
        decode(raw, defaultUnitsForLocale())
    }

    val uiPrefsFlow: Flow<StudioUiPrefs> = context.glassDataStore.data.map { it[Keys.UI_PREFS] }.distinctUntilChanged().map { raw ->
        decode(raw, StudioUiPrefs())
    }

    val savedPresetsFlow: Flow<List<SavedGlassPreset>> = context.glassDataStore.data.map { it[Keys.SAVED_PRESETS] }.distinctUntilChanged().map { raw ->
        decode(raw, emptyList())
    }

    val previousSnapshotFlow: Flow<GlassPresetSnapshot?> = context.glassDataStore.data.map { it[Keys.PREVIOUS_GLASS_SNAPSHOT] }.distinctUntilChanged().map { raw ->
        if (raw.isNullOrBlank()) null else runCatching { json.decodeFromString<GlassPresetSnapshot>(raw) }.getOrNull()
    }

    val redoSnapshotFlow: Flow<GlassPresetSnapshot?> = context.glassDataStore.data.map { it[Keys.REDO_GLASS_SNAPSHOT] }.distinctUntilChanged().map { raw ->
        if (raw.isNullOrBlank()) null else runCatching { json.decodeFromString<GlassPresetSnapshot>(raw) }.getOrNull()
    }

    val appearancePreviousFlow: Flow<AppearanceSnapshot> = context.glassDataStore.data.map { it[Keys.APPEARANCE_PREVIOUS] }.distinctUntilChanged().map { raw ->
        decode(raw, AppearanceSnapshot())
    }

    suspend fun getGlassConfig(): GlassStyleConfig = glassConfigFlow.first()
    suspend fun saveGlassConfig(config: GlassStyleConfig) {
        context.glassDataStore.edit { it[Keys.GLASS_CONFIG] = json.encodeToString(config) }
    }

    suspend fun getUnitsConfig(): UnitsConfig = unitsConfigFlow.first()
    suspend fun saveUnitsConfig(config: UnitsConfig) {
        context.glassDataStore.edit { it[Keys.UNITS_CONFIG] = json.encodeToString(config) }
    }

    suspend fun getUiPrefs(): StudioUiPrefs = uiPrefsFlow.first()
    suspend fun saveUiPrefs(prefsValue: StudioUiPrefs) {
        context.glassDataStore.edit { it[Keys.UI_PREFS] = json.encodeToString(prefsValue) }
    }

    suspend fun updateAddedWidgets(ids: Set<String>) {
        context.glassDataStore.edit { prefs ->
            val current = decode(prefs[Keys.UI_PREFS], StudioUiPrefs())
            if (current.addedWidgetIds != ids) {
                prefs[Keys.UI_PREFS] = json.encodeToString(current.copy(addedWidgetIds = ids))
            }
        }
    }

    suspend fun markOnboardingDone() = saveOnboarding(OnboardingChoices(), finish = true)

    /** Pin needs the selected glass before Android can render the first widget. */
    suspend fun saveOnboarding(choices: OnboardingChoices, finish: Boolean) {
        context.glassDataStore.edit { prefs ->
            val current = decode(prefs[Keys.UI_PREFS], StudioUiPrefs())
            val glass = decode(prefs[Keys.GLASS_CONFIG], GlassStyleConfig())
            val nextGlass = choices.glass(glass)
            if (nextGlass != glass) prefs[Keys.GLASS_CONFIG] = json.encodeToString(nextGlass)
            prefs[Keys.UI_PREFS] = json.encodeToString(choices.ui(current, finish))
        }
    }

    suspend fun getSavedPresets(): List<SavedGlassPreset> = savedPresetsFlow.first()
    suspend fun saveSavedPresets(presets: List<SavedGlassPreset>) {
        context.glassDataStore.edit { it[Keys.SAVED_PRESETS] = json.encodeToString(presets) }
    }

    suspend fun savePreviousSnapshot(snapshot: GlassPresetSnapshot?) {
        context.glassDataStore.edit {
            if (snapshot == null) it.remove(Keys.PREVIOUS_GLASS_SNAPSHOT)
            else it[Keys.PREVIOUS_GLASS_SNAPSHOT] = json.encodeToString(snapshot)
        }
    }

    suspend fun saveAppearancePrevious(snapshot: AppearanceSnapshot) {
        context.glassDataStore.edit { it[Keys.APPEARANCE_PREVIOUS] = json.encodeToString(snapshot) }
    }

    suspend fun exportBackupJson(): String {
        val glass = getGlassConfig()
        val units = getUnitsConfig()
        val ui = getUiPrefs()
        val presets = getSavedPresets()
        val collections = getCustomCollections()
        val templatesV2 = getCustomTemplatesV2()
        val meshSpecs = getCustomMeshSpecs()
        val typeDefaults = getAllTypeDefaults()
        val pretty = Json { prettyPrint = true; encodeDefaults = true }
        val payload = LiquidGlassBackupPayload(
            version = BackupValidator.SUPPORTED_VERSION,
            snapshot = GlassPresetSnapshot.fromConfig(glass),
            appearance = ui.appearance,
            dynamicColor = ui.dynamicColor,
            widgetSize = ui.defaultWidgetSize,
            refreshMinutes = ui.refreshMinutes,
            batterySaver = ui.batterySaver,
            proPreview = false,
            city = units.cityName,
            useFahrenheit = units.useFahrenheit,
            use24HourClock = units.use24HourClock,
            dateFormat = ui.dateFormat,
            baseCurrency = units.baseCurrency,
            targetCurrency = units.targetCurrency,
            bedsideMode = ui.bedsideMode,
            bedsideEnabled = ui.bedsideEnabled,
            bedsideQuickTile = ui.bedsideQuickTile,
            presets = presets,
            customCollections = collections,
            customTemplatesV2 = templatesV2.map { it.copy(photoUri = null) },
            customMeshSpecs = meshSpecs,
            typeDefaults = typeDefaults.mapValues { (_, value) -> value.copy(photoUris = emptyList(), visualConfig = value.visualConfig?.copy(wallpaperUri = null, wallpaperBlurEnabled = false)) },
            activeCustomMeshSpecId = glass.customMeshSpecId
        )
        return pretty.encodeToString(LiquidGlassBackupPayload.serializer(), payload)
    }

    /**
     * Single atomic DataStore transaction — either every preference restores cleanly or none do.
     * Supports v1, v2, and v3 backups seamlessly.
     */
    suspend fun applyBackupPayload(payload: LiquidGlassBackupPayload, replacePresets: Boolean) {
        context.glassDataStore.edit { prefs ->
            val currentGlass = decode(prefs[Keys.GLASS_CONFIG], GlassStyleConfig())
            val currentUnits = decode(prefs[Keys.UNITS_CONFIG], defaultUnitsForLocale())
            val currentUi = decode(prefs[Keys.UI_PREFS], StudioUiPrefs())
            val currentPresets = decode(prefs[Keys.SAVED_PRESETS], emptyList<SavedGlassPreset>())
            val currentCollections = decode(prefs[Keys.CUSTOM_COLLECTIONS], emptyList<GlasoraCollection>())
            val currentTemplates = decode(prefs[Keys.CUSTOM_TEMPLATES_V2], emptyList<CustomCardTemplateV2>())
            val currentMeshes = decode(prefs[Keys.CUSTOM_MESH_SPECS], emptyList<com.liquidglass.widgets.core.glass.MeshWallpaperSpec>())

            val mergedMeshes = (if (replacePresets) payload.customMeshSpecs else
                currentMeshes + payload.customMeshSpecs).distinctBy { it.id }.take(BackupValidator.MAX_MESH_SPECS)
            val activeMeshSpec = mergedMeshes.firstOrNull { it.id == payload.activeCustomMeshSpecId }
            val nextGlass = payload.snapshot.applyTo(currentGlass).copy(
                customMeshSpecId = activeMeshSpec?.id,
                customMeshSignature = activeMeshSpec?.contentSignature()
            )
            val nextUnits = currentUnits.copy(
                // v1–v3 backups have a label but no verified coordinates. Keep current location.
                useFahrenheit = payload.useFahrenheit,
                use24HourClock = payload.use24HourClock,
                baseCurrency = payload.baseCurrency,
                targetCurrency = payload.targetCurrency
            )
            val nextUi = currentUi.copy(
                appearance = payload.appearance,
                dynamicColor = payload.dynamicColor,
                defaultWidgetSize = payload.widgetSize,
                refreshMinutes = if (payload.batterySaver && payload.refreshMinutes < 60) 60 else payload.refreshMinutes,
                batterySaver = payload.batterySaver,
                dateFormat = payload.dateFormat,
                bedsideMode = payload.bedsideMode,
                bedsideEnabled = payload.bedsideEnabled,
                bedsideQuickTile = payload.bedsideQuickTile,
                appliedThemeKey = payload.snapshot.theme
            )
            val mergedPresets = if (replacePresets) {
                payload.presets
            } else {
                val existingIds = currentPresets.map { it.id }.toSet()
                currentPresets + payload.presets.filterNot { it.id in existingIds }
            }.distinctBy { it.id }.take(BackupValidator.MAX_PRESETS)

            prefs[Keys.GLASS_CONFIG] = json.encodeToString(nextGlass)
            prefs[Keys.UNITS_CONFIG] = json.encodeToString(nextUnits)
            prefs[Keys.UI_PREFS] = json.encodeToString(nextUi)
            prefs[Keys.SAVED_PRESETS] = json.encodeToString(mergedPresets)

            if (payload.customCollections.isNotEmpty() || replacePresets) {
                val mergedCols = if (replacePresets) {
                    payload.customCollections
                } else {
                    val ids = currentCollections.map { it.id }.toSet()
                    currentCollections + payload.customCollections.filterNot { it.id in ids }
                }.take(CollectionValidator.MAX_CUSTOM_COLLECTIONS)
                prefs[Keys.CUSTOM_COLLECTIONS] = json.encodeToString(mergedCols)
            }

            if (payload.customTemplatesV2.isNotEmpty() || replacePresets) {
                val mergedTpls = if (replacePresets) {
                    payload.customTemplatesV2
                } else {
                    val ids = currentTemplates.map { it.id }.toSet()
                    currentTemplates + payload.customTemplatesV2.filterNot { it.id in ids }
                }.take(CustomBuilderValidator.MAX_TEMPLATES)
                prefs[Keys.CUSTOM_TEMPLATES_V2] = json.encodeToString(mergedTpls)
                if (mergedTpls.isEmpty()) prefs.remove(Keys.CUSTOM_WIDGET_TEMPLATE)
                else prefs[Keys.CUSTOM_WIDGET_TEMPLATE] = json.encodeToString(mergedTpls.first().toLegacyV1())
            }

            if (payload.customMeshSpecs.isNotEmpty() || replacePresets) {
                prefs[Keys.CUSTOM_MESH_SPECS] = json.encodeToString(mergedMeshes)
            }

            if (replacePresets) {
                prefs.asMap().keys.filter { it.name.startsWith("widget_type_default_") }
                    .forEach { prefs.remove(it) }
            }
            if (payload.typeDefaults.isNotEmpty()) {
                payload.typeDefaults.forEach { (typeId, ov) ->
                    prefs[Keys.widgetTypeDefault(typeId)] = json.encodeToString(ov)
                }
            }
        }
    }

    /** One immutable DataStore read per native sample. Keep this frame-local, never cache user state. */
    internal suspend fun widgetPreferencesSnapshot() = WidgetPreferencesSnapshot(context.glassDataStore.data.first())

    internal inner class WidgetPreferencesSnapshot(private val snapshot: Preferences) {
        fun getWidgetOverride(id: Int) = decode(snapshot[Keys.widgetOverride(id)], WidgetConfigOverride())

        fun getTypeDefault(typeId: String) =
            snapshot[Keys.widgetTypeDefault(typeId)]?.let { decode(it, WidgetConfigOverride()) }

        fun getUnitsConfig() = decode(snapshot[Keys.UNITS_CONFIG], defaultUnitsForLocale())

        fun getSmartStackConfig(id: Int? = null): SmartStackConfig {
            val global = decode(snapshot[Keys.SMART_STACK], SmartStackConfig())
            return if (id != null && WidgetOwnershipValidator.isValidId(id)) {
                decode(snapshot[Keys.widgetSmartStack(id)], global)
            } else global
        }

        fun getMeshSpecById(id: String?): com.liquidglass.widgets.core.glass.MeshWallpaperSpec? {
            if (id.isNullOrBlank()) return null
            return decode<List<com.liquidglass.widgets.core.glass.MeshWallpaperSpec>>(
                snapshot[Keys.CUSTOM_MESH_SPECS], emptyList()
            ).firstOrNull { it.id == id }
        }
    }

    suspend fun getWidgetOverride(appWidgetId: Int): WidgetConfigOverride =
        widgetPreferencesSnapshot().getWidgetOverride(appWidgetId)

    suspend fun saveWidgetOverride(appWidgetId: Int, override: WidgetConfigOverride) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return
        context.glassDataStore.edit {
            it[Keys.widgetOverride(appWidgetId)] = json.encodeToString(override)
        }
    }

    suspend fun remapWidgetIds(oldIds: IntArray, newIds: IntArray) {
        val mapping = oldIds.zip(newIds).filter { (old, new) ->
            WidgetOwnershipValidator.isValidId(old) && WidgetOwnershipValidator.isValidId(new)
        }.toMap()
        if (mapping.isEmpty()) return
        val prefixes = listOf("widget_override_", "tasks_widget_", "notes_widget_",
            "pomodoro_widget_", "smart_stack_widget_", "weather_cache_widget_")
        context.glassDataStore.edit { prefs ->
            val moved = prefixes.flatMap { prefix ->
                mapping.mapNotNull { (old, new) ->
                    prefs[stringPreferencesKey(prefix + old)]?.let { Triple(prefix, new, it) }
                }
            }
            val noteIndexes = mapping.mapNotNull { (old, new) -> prefs[Keys.widgetNoteIndex(old)]?.let { new to it } }
            mapping.keys.forEach { prefs.remove(Keys.widgetNoteIndex(it)) }
            noteIndexes.forEach { (new, value) -> prefs[Keys.widgetNoteIndex(new)] = value }
            prefixes.forEach { prefix -> mapping.keys.forEach { prefs.remove(stringPreferencesKey(prefix + it)) } }
            moved.forEach { (prefix, new, value) -> prefs[stringPreferencesKey(prefix + new)] = value }
        }
    }

    suspend fun updateWidgetOverride(appWidgetId: Int, transform: (WidgetConfigOverride) -> WidgetConfigOverride) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return
        context.glassDataStore.edit { prefs ->
            val key = Keys.widgetOverride(appWidgetId)
            val current = decode(prefs[key], WidgetConfigOverride())
            prefs[key] = json.encodeToString(transform(current))
        }
    }

    suspend fun deleteWidgetOverride(appWidgetId: Int) {
        context.glassDataStore.edit {
            it.remove(Keys.widgetOverride(appWidgetId))
            it.remove(Keys.widgetTasks(appWidgetId))
            it.remove(Keys.widgetNotes(appWidgetId))
            it.remove(Keys.widgetNoteIndex(appWidgetId))
            it.remove(Keys.widgetPomodoro(appWidgetId))
            it.remove(Keys.widgetSmartStack(appWidgetId))
            it.remove(Keys.widgetWeatherCache(appWidgetId))
        }
    }

    suspend fun pruneOrphanOverrides(ownedIds: Set<Int>): Int {
        var removed = 0
        val prefixes = listOf(
            "widget_override_", "tasks_widget_", "notes_widget_",
            "note_index_widget_", "pomodoro_widget_", "smart_stack_widget_",
            "weather_cache_widget_"
        )
        context.glassDataStore.edit { prefs ->
            val orphanKeys = prefs.asMap().keys.filter { key ->
                val matched = prefixes.firstOrNull { key.name.startsWith(it) } ?: return@filter false
                val id = key.name.removePrefix(matched).toIntOrNull() ?: return@filter false
                id !in ownedIds
            }
            orphanKeys.forEach { prefs.remove(it); removed++ }
        }
        return removed
    }

    suspend fun getEffectiveGlassConfig(appWidgetId: Int, widgetTypeId: String? = null): GlassStyleConfig =
        resolveEffectiveGlassConfig(appWidgetId, widgetTypeId).config

    suspend fun resolveEffectiveGlassConfig(appWidgetId: Int, widgetTypeId: String? = null): ResolvedGlassStyle {
        return resolveGlassStyle(context.glassDataStore.data.first(), appWidgetId, widgetTypeId)
    }

    private fun resolveGlassStyle(prefs: Preferences, appWidgetId: Int, widgetTypeId: String?): ResolvedGlassStyle {
        val global = decode(prefs[Keys.GLASS_CONFIG], GlassStyleConfig())
        val instanceOver = if (WidgetOwnershipValidator.isValidId(appWidgetId)) {
            decode(prefs[Keys.widgetOverride(appWidgetId)], WidgetConfigOverride())
        } else null
        val typeOver = if (!widgetTypeId.isNullOrBlank()) {
            prefs[Keys.widgetTypeDefault(widgetTypeId)]?.let { decode(it, WidgetConfigOverride()) }
        } else null
        return ConfigHierarchyResolver.resolve(
            instanceOverride = instanceOver,
            typeDefault = typeOver,
            globalTheme = global
        )
    }

    suspend fun getRenderStyle(appWidgetId: Int, widgetTypeId: String?): Pair<GlassStyleConfig, com.liquidglass.widgets.core.glass.MeshWallpaperSpec?> {
        val prefs = context.glassDataStore.data.first()
        val style = resolveGlassStyle(prefs, appWidgetId, widgetTypeId).config
        val mesh = WidgetPreferencesSnapshot(prefs).getMeshSpecById(style.customMeshSpecId)
        return style to mesh
    }

    private fun checkedType(id: Int, type: String) {
        val entry = WidgetRegistry.catalog.first { it.id == type }
        require(WidgetOwnershipValidator.isOwnedWidget(context, id, entry.providerClass)) {
            "Widget no longer matches the selected provider"
        }
    }

    // Decode strictly so an unreadable library can never be replaced by an empty list.
    private fun packTemplates(prefs: Preferences): List<CustomCardTemplateV2> {
        val cards = prefs[Keys.CUSTOM_TEMPLATES_V2]?.let {
            json.decodeFromString<List<CustomCardTemplateV2>>(it)
        }.orEmpty()
        if (cards.isNotEmpty()) return cards
        val legacy = prefs[Keys.CUSTOM_WIDGET_TEMPLATE]?.let {
            json.decodeFromString<CustomWidgetTemplate>(it)
        } ?: CustomWidgetTemplate()
        return listOf(legacy.toDeclarativeV2("tpl_default"))
    }

    internal suspend fun exportStylePack(sources: List<Pair<Int, String>>, withCards: Boolean): String {
        require(sources.size in 1..StylePackCodec.LIMIT && sources.map { it.first }.distinct().size == sources.size)
        val prefs = context.glassDataStore.data.first()
        val snapshot = WidgetPreferencesSnapshot(prefs)
        val cards by lazy { packTemplates(prefs) }
        return StylePackCodec.encode(sources.map { (id, type) ->
            checkedType(id, type)
            val local = snapshot.getWidgetOverride(id)
            val style = resolveGlassStyle(prefs, id, type).config
            val mesh = style.customMeshSpecId?.takeIf { it.isNotBlank() }?.let {
                StylePackCodec.mesh(requireNotNull(snapshot.getMeshSpecById(it)))
            }
            val card = if (withCards && type == "custom_builder") {
                val selected = local.customTemplateId
                StylePackCodec.template(if (selected == null) cards.first() else cards.first { it.id == selected })
            } else null
            val appearance = PortableGlassAppearance.fromStyle(style).let {
                if (mesh == null) it else it.copy(wallpaperBlur = style.wallpaperBlurEnabled)
            }
            StylePackItem(PortableWidgetProfile(PortableWidgetProfileCodec.SCHEMA,
                PortableWidgetProfileCodec.VERSION, type, appearance, local.textScalePct), mesh, card)
        })
    }

    /** One transaction for every override and referenced library item. Never evict local designs. */
    internal suspend fun importStylePack(pack: WidgetStylePack, targets: List<Int>, withCards: Boolean) {
        StylePackCodec.checkTargets(pack, targets)
        context.glassDataStore.edit { prefs ->
            val useCards = withCards && pack.items.any { it.template != null }
            val useMeshes = pack.items.any { it.mesh != null }
            val cards = if (useCards) packTemplates(prefs).toMutableList() else mutableListOf()
            val meshes = if (useMeshes) prefs[Keys.CUSTOM_MESH_SPECS]?.let {
                json.decodeFromString<List<com.liquidglass.widgets.core.glass.MeshWallpaperSpec>>(it)
            }.orEmpty().toMutableList() else mutableListOf()
            fun newId(prefix: String) = prefix + java.util.UUID.randomUUID().toString().replace("-", "").take(24)
            pack.items.forEachIndexed { index, item ->
                val id = targets[index]
                checkedType(id, item.profile.widgetTypeId)
                val key = Keys.widgetOverride(id)
                val local = prefs[key]?.let { json.decodeFromString<WidgetConfigOverride>(it) } ?: WidgetConfigOverride()
                var updated = item.profile.applyTo(local, includeContent = false)
                item.mesh?.let { spec ->
                    val resolved = meshes.firstOrNull { StylePackCodec.mesh(it) == spec }
                        ?: spec.copy(id = newId("mesh_"), name = "Imported mesh ${meshes.size + 1}").also {
                            require(meshes.size < 12)
                            meshes.add(it)
                        }
                    updated = updated.copy(visualConfig = requireNotNull(updated.visualConfig).copy(
                        customMeshSpecId = resolved.id, customMeshSignature = resolved.contentSignature()))
                }
                if (withCards) item.template?.let { card ->
                    val resolved = cards.firstOrNull {
                        it.copy(id = card.id, name = card.name) == card
                    } ?: card.copy(id = newId("card_"), name = "Imported card ${cards.size + 1}").also {
                        require(cards.size < CustomBuilderValidator.MAX_TEMPLATES)
                        cards.add(it)
                    }
                    updated = updated.copy(customTemplateId = resolved.id)
                }
                prefs[key] = json.encodeToString(updated)
            }
            if (useMeshes) prefs[Keys.CUSTOM_MESH_SPECS] = json.encodeToString(meshes)
            if (useCards) prefs[Keys.CUSTOM_TEMPLATES_V2] = json.encodeToString(cards)
        }
    }

    /** Read the appearance and optional personal content from one immutable snapshot. */
    suspend fun exportWidgetProfile(id: Int, typeId: String, includeContent: Boolean): PortableWidgetProfile {
        val entry = WidgetRegistry.catalog.first { it.id == typeId }
        require(WidgetOwnershipValidator.isOwnedWidget(context, id, entry.providerClass)) { "Widget is no longer available" }
        val prefs = context.glassDataStore.data.first()
        val current = decode(prefs[Keys.widgetOverride(id)], WidgetConfigOverride())
        val content = if (!includeContent) null else PortableWidgetContent(
            label = current.customLabel,
            tasks = if (typeId == "tasks") decode(prefs[Keys.widgetTasks(id)], decode(prefs[Keys.TASKS],
                listOf(TaskItem("Plan today's priorities"), TaskItem("Drink water"), TaskItem("Review quick notes")))) else null,
            notes = if (typeId == "notes") decode(prefs[Keys.widgetNotes(id)], decode(prefs[Keys.NOTES],
                listOf("Keep your home screen calm and focused.", "Tap Glascend Stack to cycle live cards.",
                    "Use Glascend Studio to tune blur & opacity."))) else null,
            stackSlides = if (typeId == "smart_stack") decode(prefs[Keys.widgetSmartStack(id)],
                decode(prefs[Keys.SMART_STACK], SmartStackConfig())).slides else null
        )
        return PortableWidgetProfileCodec.validate(PortableWidgetProfile(
            PortableWidgetProfileCodec.SCHEMA, PortableWidgetProfileCodec.VERSION, typeId,
            PortableGlassAppearance.fromStyle(resolveGlassStyle(prefs, id, typeId).config),
            current.textScalePct, content
        ))
    }

    /** No global writes and no restoration into an unmatched or unowned provider. */
    suspend fun importWidgetProfile(id: Int, profile: PortableWidgetProfile, includeContent: Boolean) {
        PortableWidgetProfileCodec.validate(profile)
        val entry = WidgetRegistry.catalog.first { it.id == profile.widgetTypeId }
        require(WidgetOwnershipValidator.isOwnedWidget(context, id, entry.providerClass)) { "Target widget does not match profile" }
        context.glassDataStore.edit { prefs ->
            require(WidgetOwnershipValidator.isOwnedWidget(context, id, entry.providerClass)) { "Target widget was removed" }
            val key = Keys.widgetOverride(id)
            val current = decode(prefs[key], WidgetConfigOverride())
            prefs[key] = json.encodeToString(profile.applyTo(current, includeContent))
            if (includeContent) profile.content?.let { content ->
                content.tasks?.let { prefs[Keys.widgetTasks(id)] = json.encodeToString(it) }
                content.notes?.let {
                    prefs[Keys.widgetNotes(id)] = json.encodeToString(it)
                    prefs[Keys.widgetNoteIndex(id)] = 0
                }
                content.stackSlides?.let {
                    prefs[Keys.widgetSmartStack(id)] = json.encodeToString(SmartStackConfig(slides = it))
                }
            }
        }
    }

    suspend fun getWeatherCache(): WeatherSnapshot {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.WEATHER_CACHE], WeatherSnapshot()).takeIf { it.measurementSchema == WeatherRepository.MEASUREMENT_SCHEMA } ?: WeatherSnapshot()
    }

    suspend fun saveWeatherCache(snapshot: WeatherSnapshot) {
        context.glassDataStore.edit { it[Keys.WEATHER_CACHE] = json.encodeToString(snapshot) }
    }

    suspend fun getCurrencyCache(): CurrencySnapshot {
        val prefs = context.glassDataStore.data.first()
        val units = getUnitsConfig()
        val fallback = CurrencySnapshot(base = units.baseCurrency, target = units.targetCurrency)
        return decode(prefs[Keys.CURRENCY_CACHE], fallback)
    }

    suspend fun saveCurrencyCache(snapshot: CurrencySnapshot) {
        context.glassDataStore.edit { it[Keys.CURRENCY_CACHE] = json.encodeToString(snapshot) }
    }

    suspend fun getHydrationState(): HydrationState {
        val today = LocalDate.now().toString()
        val prefs = context.glassDataStore.data.first()
        val current = decode(prefs[Keys.HYDRATION_STATE], HydrationState(dateKey = today))
        return if (current.dateKey == today) current
        else current.copy(dateKey = today, consumedMl = 0, habitDoneToday = false)
    }

    suspend fun updateHydrationState(transform: (HydrationState) -> HydrationState) {
        val today = LocalDate.now().toString()
        context.glassDataStore.edit { prefs ->
            val stored = decode(prefs[Keys.HYDRATION_STATE], HydrationState(dateKey = today))
            val current = if (stored.dateKey == today) stored else stored.copy(dateKey = today, consumedMl = 0, habitDoneToday = false)
            prefs[Keys.HYDRATION_STATE] = json.encodeToString(transform(current))
        }
    }

    suspend fun saveHydrationState(state: HydrationState) {
        context.glassDataStore.edit { it[Keys.HYDRATION_STATE] = json.encodeToString(state) }
    }

    suspend fun getQuotesDeck(): List<QuoteItem> {
        val prefs = context.glassDataStore.data.first()
        val custom = decode(prefs[Keys.CUSTOM_QUOTES], emptyList<QuoteItem>())
        return custom + DefaultQuotes.curated
    }

    suspend fun addCustomQuote(text: String, author: String) {
        if (text.isBlank()) return
        context.glassDataStore.edit { prefs ->
            val current = decode(prefs[Keys.CUSTOM_QUOTES], emptyList<QuoteItem>())
            val updated = listOf(QuoteItem(text.trim(), author.trim().ifBlank { "Personal" })) + current
            prefs[Keys.CUSTOM_QUOTES] = json.encodeToString(updated)
            prefs[Keys.QUOTE_INDEX] = 0
        }
    }

    suspend fun getCurrentQuote(): QuoteItem {
        val prefs = context.glassDataStore.data.first()
        val deck = getQuotesDeck()
        val idx = (prefs[Keys.QUOTE_INDEX] ?: 0).mod(deck.size.coerceAtLeast(1))
        return deck.getOrElse(idx) { DefaultQuotes.curated.first() }
    }

    suspend fun shuffleQuote(): QuoteItem {
        val deck = getQuotesDeck()
        var nextQuote = DefaultQuotes.curated.first()
        context.glassDataStore.edit { prefs ->
            val nextIdx = ((prefs[Keys.QUOTE_INDEX] ?: 0) + 1).mod(deck.size.coerceAtLeast(1))
            prefs[Keys.QUOTE_INDEX] = nextIdx
            nextQuote = deck[nextIdx]
        }
        return nextQuote
    }

    suspend fun getCountdowns(): List<CountdownEvent> {
        val prefs = context.glassDataStore.data.first()
        val stored = decode(prefs[Keys.COUNTDOWNS], emptyList<CountdownEvent>())
        if (stored.isNotEmpty()) return stored
        val now = System.currentTimeMillis()
        val newYearTarget = LocalDate.of(LocalDate.now().year + 1, 1, 1)
            .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        return listOf(
            CountdownEvent(
                id = "default_new_year",
                title = "New Year ${LocalDate.now().year + 1}",
                targetEpochMs = newYearTarget,
                startEpochMs = now - 86_400_000L * 30L
            )
        )
    }

    suspend fun saveCountdowns(events: List<CountdownEvent>) {
        context.glassDataStore.edit { it[Keys.COUNTDOWNS] = json.encodeToString(events) }
    }

    suspend fun getCalculatorState(): CalculatorState {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.CALC_STATE], CalculatorState())
    }

    suspend fun updateCalculatorState(transform: (CalculatorState) -> CalculatorState) {
        context.glassDataStore.edit { prefs ->
            prefs[Keys.CALC_STATE] = json.encodeToString(transform(decode(prefs[Keys.CALC_STATE], CalculatorState())))
        }
    }

    suspend fun saveCalculatorState(state: CalculatorState) {
        context.glassDataStore.edit { it[Keys.CALC_STATE] = json.encodeToString(state) }
    }

    suspend fun isTorchOn(): Boolean = context.glassDataStore.data.first()[Keys.TORCH_ON] ?: false
    suspend fun setTorchOn(enabled: Boolean) {
        context.glassDataStore.edit { it[Keys.TORCH_ON] = enabled }
    }

    suspend fun getStepCounterState(): StepCounterState {
        val prefs = context.glassDataStore.data.first()
        return StepCounterState(
            dateKey = prefs[Keys.STEP_DATE] ?: "",
            baseline = prefs[Keys.STEP_BASELINE] ?: -1L,
            todaySteps = prefs[Keys.STEP_TODAY] ?: 0L,
            carryOverSteps = prefs[Keys.STEP_CARRY_OVER] ?: 0L
        )
    }

    suspend fun saveStepCounterState(state: StepCounterState) {
        context.glassDataStore.edit {
            it[Keys.STEP_DATE] = state.dateKey
            it[Keys.STEP_BASELINE] = state.baseline
            it[Keys.STEP_TODAY] = state.todaySteps.coerceAtLeast(0L)
            it[Keys.STEP_CARRY_OVER] = state.carryOverSteps.coerceAtLeast(0L)
        }
    }

    suspend fun getStepSensorState(): Triple<String, Long, Long> {
        val s = getStepCounterState()
        return Triple(s.dateKey, s.baseline, s.todaySteps)
    }

    suspend fun saveStepSensorState(dateKey: String, baseline: Long, todaySteps: Long) {
        saveStepCounterState(StepCounterState(dateKey, baseline, todaySteps, carryOverSteps = 0L))
    }

    suspend fun updateBluetoothBattery(deviceName: String, levelPct: Int) {
        if (levelPct !in 0..100) return
        context.glassDataStore.edit { prefs ->
            val current = decode(prefs[Keys.BT_BATTERY_MAP], emptyMap<String, Int>()).toMutableMap()
            current[deviceName] = levelPct
            prefs[Keys.BT_BATTERY_MAP] = json.encodeToString(current)
        }
    }

    suspend fun getCachedBluetoothBatteries(): Map<String, Int> {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.BT_BATTERY_MAP], emptyMap())
    }

    val smartStackFlow: Flow<SmartStackConfig> = context.glassDataStore.data.map { it[Keys.SMART_STACK] }.distinctUntilChanged().map { raw ->
        decode(raw, SmartStackConfig())
    }

    suspend fun getSmartStackConfig(): SmartStackConfig = smartStackFlow.first()
    suspend fun getSmartStackConfig(appWidgetId: Int): SmartStackConfig =
        widgetPreferencesSnapshot().getSmartStackConfig(appWidgetId)

    suspend fun saveSmartStackConfig(config: SmartStackConfig) {
        val safeSlides = config.slides.ifEmpty { listOf("WEATHER", "CLOCK") }
        val safeIdx = Math.floorMod(config.activeIndex, safeSlides.size)
        context.glassDataStore.edit {
            it[Keys.SMART_STACK] = json.encodeToString(config.copy(slides = safeSlides, activeIndex = safeIdx))
        }
    }

    suspend fun saveSmartStackConfig(appWidgetId: Int, config: SmartStackConfig) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) {
            saveSmartStackConfig(config)
            return
        }
        val safeSlides = config.slides.ifEmpty { listOf("WEATHER", "CLOCK") }
        val safeIdx = Math.floorMod(config.activeIndex, safeSlides.size)
        context.glassDataStore.edit {
            it[Keys.widgetSmartStack(appWidgetId)] = json.encodeToString(config.copy(slides = safeSlides, activeIndex = safeIdx))
        }
    }

    suspend fun cycleSmartStackNext(appWidgetId: Int = -1) {
        context.glassDataStore.edit { prefs ->
            val key = if (WidgetOwnershipValidator.isValidId(appWidgetId)) Keys.widgetSmartStack(appWidgetId) else Keys.SMART_STACK
            val global = decode(prefs[Keys.SMART_STACK], SmartStackConfig())
            val cur = decode(prefs[key], global)
            val safeSlides = cur.slides.ifEmpty { listOf("WEATHER", "CLOCK") }
            val nextIdx = Math.floorMod(cur.activeIndex + 1, safeSlides.size)
            prefs[key] = json.encodeToString(cur.copy(slides = safeSlides, activeIndex = nextIdx))
        }
    }

    suspend fun getTasks(): List<TaskItem> {
        val prefs = context.glassDataStore.data.first()
        return decode(
            prefs[Keys.TASKS],
            listOf(
                TaskItem("Plan today's priorities"),
                TaskItem("Drink water"),
                TaskItem("Review quick notes")
            )
        )
    }

    suspend fun getTasksForWidget(appWidgetId: Int): List<TaskItem> {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return getTasks()
        val prefs = context.glassDataStore.data.first()
        val global = decode(
            prefs[Keys.TASKS],
            listOf(
                TaskItem("Plan today's priorities"),
                TaskItem("Drink water"),
                TaskItem("Review quick notes")
            )
        )
        return decode(prefs[Keys.widgetTasks(appWidgetId)], global)
    }

    suspend fun saveTasks(tasks: List<TaskItem>) {
        context.glassDataStore.edit { it[Keys.TASKS] = json.encodeToString(tasks) }
    }

    suspend fun saveTasksForWidget(appWidgetId: Int, tasks: List<TaskItem>) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) {
            saveTasks(tasks)
            return
        }
        context.glassDataStore.edit { it[Keys.widgetTasks(appWidgetId)] = json.encodeToString(tasks) }
    }

    suspend fun clearTasksForWidget(appWidgetId: Int) {
        saveTasksForWidget(appWidgetId, emptyList())
    }

    suspend fun getNotes(): List<String> {
        val prefs = context.glassDataStore.data.first()
        return decode(
            prefs[Keys.NOTES],
            listOf(
                "Keep your home screen calm and focused.",
                "Tap Glascend Stack to cycle live cards.",
                "Use Glascend Studio to tune blur & opacity."
            )
        )
    }

    suspend fun getNotesForWidget(appWidgetId: Int): List<String> {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return getNotes()
        val prefs = context.glassDataStore.data.first()
        val global = decode(
            prefs[Keys.NOTES],
            listOf(
                "Keep your home screen calm and focused.",
                "Tap Glascend Stack to cycle live cards.",
                "Use Glascend Studio to tune blur & opacity."
            )
        )
        return decode(prefs[Keys.widgetNotes(appWidgetId)], global)
    }

    suspend fun getNoteIndex(): Int = context.glassDataStore.data.first()[Keys.NOTE_INDEX] ?: 0
    suspend fun getNoteIndex(appWidgetId: Int): Int {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return getNoteIndex()
        val prefs = context.glassDataStore.data.first()
        return prefs[Keys.widgetNoteIndex(appWidgetId)] ?: prefs[Keys.NOTE_INDEX] ?: 0
    }

    suspend fun saveNotes(notes: List<String>) {
        val cleaned = notes.map { it.trim() }.filter { it.isNotEmpty() }
        context.glassDataStore.edit {
            it[Keys.NOTES] = json.encodeToString(cleaned)
            it[Keys.NOTE_INDEX] = 0
        }
    }

    suspend fun saveNotesForWidget(appWidgetId: Int, notes: List<String>) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) {
            saveNotes(notes)
            return
        }
        val cleaned = notes.map { it.trim() }.filter { it.isNotEmpty() }
        context.glassDataStore.edit {
            it[Keys.widgetNotes(appWidgetId)] = json.encodeToString(cleaned)
            it[Keys.widgetNoteIndex(appWidgetId)] = 0
        }
    }

    suspend fun clearNotesForWidget(appWidgetId: Int) {
        saveNotesForWidget(appWidgetId, emptyList())
    }

    suspend fun cycleNoteNext(appWidgetId: Int = -1) {
        context.glassDataStore.edit { prefs ->
            val notesKey = if (WidgetOwnershipValidator.isValidId(appWidgetId)) Keys.widgetNotes(appWidgetId) else Keys.NOTES
            val idxKey = if (WidgetOwnershipValidator.isValidId(appWidgetId)) Keys.widgetNoteIndex(appWidgetId) else Keys.NOTE_INDEX
            val globalNotes = decode(
                prefs[Keys.NOTES],
                listOf(
                    "Keep your home screen calm and focused.",
                    "Tap Glascend Stack to cycle live cards.",
                    "Use Glascend Studio to tune blur & opacity."
                )
            )
            val notes = decode(prefs[notesKey], globalNotes)
            if (notes.isEmpty()) {
                prefs[idxKey] = 0
                return@edit
            }
            val currentIdx = prefs[idxKey] ?: prefs[Keys.NOTE_INDEX] ?: 0
            prefs[idxKey] = Math.floorMod(currentIdx + 1, notes.size)
        }
    }

    suspend fun getPomodoroState(): PomodoroState {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.POMODORO], PomodoroState())
    }

    suspend fun getPomodoroState(appWidgetId: Int): PomodoroState {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return getPomodoroState()
        val prefs = context.glassDataStore.data.first()
        val global = decode(prefs[Keys.POMODORO], PomodoroState())
        return decode(prefs[Keys.widgetPomodoro(appWidgetId)], global)
    }

    suspend fun savePomodoroState(state: PomodoroState) {
        context.glassDataStore.edit { it[Keys.POMODORO] = json.encodeToString(state) }
    }

    suspend fun savePomodoroState(appWidgetId: Int, state: PomodoroState) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) {
            savePomodoroState(state)
            return
        }
        context.glassDataStore.edit { it[Keys.widgetPomodoro(appWidgetId)] = json.encodeToString(state) }
    }

    val composerSlotsFlow: Flow<List<ComposerSlot>> = context.glassDataStore.data.map { it[Keys.COMPOSER_SLOTS] }.distinctUntilChanged().map { raw ->
        decode(
            raw,
            listOf(
                ComposerSlot("slot_1", "digital_pill", 4, 1),
                ComposerSlot("slot_2", "current_weather", 2, 2),
                ComposerSlot("slot_3", "battery_rings", 2, 2)
            )
        )
    }

    suspend fun saveComposerSlots(slots: List<ComposerSlot>) {
        context.glassDataStore.edit { it[Keys.COMPOSER_SLOTS] = json.encodeToString(slots) }
    }

    suspend fun saveRedoSnapshot(snapshot: GlassPresetSnapshot?) {
        context.glassDataStore.edit {
            if (snapshot == null) it.remove(Keys.REDO_GLASS_SNAPSHOT)
            else it[Keys.REDO_GLASS_SNAPSHOT] = json.encodeToString(snapshot)
        }
    }

    suspend fun getSecondaryWeatherCache(): WeatherSnapshot {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.SECONDARY_WEATHER_CACHE], WeatherSnapshot()).takeIf { it.measurementSchema == WeatherRepository.MEASUREMENT_SCHEMA } ?: WeatherSnapshot()
    }

    suspend fun saveSecondaryWeatherCache(snapshot: WeatherSnapshot) {
        context.glassDataStore.edit { it[Keys.SECONDARY_WEATHER_CACHE] = json.encodeToString(snapshot) }
    }

    suspend fun getExpenseState(currencyCode: String): ExpenseState {
        val prefs = context.glassDataStore.data.first()
        val today = LocalDate.now().toString()
        val stored = decode(
            prefs[Keys.EXPENSE_STATE],
            ExpenseState(dateKey = today, spent = 0, budget = com.liquidglass.widgets.core.util.CurrencyFormatter.defaultDailyBudget(currencyCode))
        )
        return if (stored.dateKey == today) stored else stored.copy(dateKey = today, spent = 0)
    }

    suspend fun updateExpenseState(currencyCode: String, transform: (ExpenseState) -> ExpenseState) {
        val today = LocalDate.now().toString()
        context.glassDataStore.edit { prefs ->
            val stored = decode(prefs[Keys.EXPENSE_STATE], ExpenseState(dateKey = today,
                budget = com.liquidglass.widgets.core.util.CurrencyFormatter.defaultDailyBudget(currencyCode)))
            val current = if (stored.dateKey == today) stored else stored.copy(dateKey = today, spent = 0)
            prefs[Keys.EXPENSE_STATE] = json.encodeToString(transform(current).copy(dateKey = today))
        }
    }

    suspend fun saveExpenseState(state: ExpenseState) {
        val today = LocalDate.now().toString()
        context.glassDataStore.edit { it[Keys.EXPENSE_STATE] = json.encodeToString(state.copy(dateKey = today)) }
    }

    suspend fun getBreathingState(): BreathingState {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.BREATHING_STATE], BreathingState())
    }

    suspend fun saveBreathingState(state: BreathingState) {
        context.glassDataStore.edit {
            it[Keys.BREATHING_STATE] = json.encodeToString(state.copy(phase = Math.floorMod(state.phase, 3)))
        }
    }

    suspend fun getNetworkBaseline(): NetworkBaseline {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.NETWORK_BASELINE], NetworkBaseline())
    }

    suspend fun saveNetworkBaseline(baseline: NetworkBaseline) {
        context.glassDataStore.edit { it[Keys.NETWORK_BASELINE] = json.encodeToString(baseline) }
    }

    suspend fun getCustomWidgetTemplate(): CustomWidgetTemplate {
        val prefs = context.glassDataStore.data.first()
        return decode(prefs[Keys.CUSTOM_WIDGET_TEMPLATE], CustomWidgetTemplate())
    }

    suspend fun saveCustomWidgetTemplate(template: CustomWidgetTemplate) {
        context.glassDataStore.edit { it[Keys.CUSTOM_WIDGET_TEMPLATE] = json.encodeToString(template) }
    }

    // --- v1.3 Collections, Custom Builder 2.0, Wallpaper Studio & Multi-Instance APIs ---

    suspend fun getTypeDefault(widgetTypeId: String): WidgetConfigOverride? =
        widgetPreferencesSnapshot().getTypeDefault(widgetTypeId)

    suspend fun getAllTypeDefaults(): Map<String, WidgetConfigOverride> {
        val prefs = context.glassDataStore.data.first()
        val prefix = "widget_type_default_"
        return buildMap {
            prefs.asMap().forEach { (k, v) ->
                if (k.name.startsWith(prefix) && v is String) {
                    val typeId = k.name.removePrefix(prefix)
                    if (typeId.isNotBlank()) {
                        runCatching { json.decodeFromString<WidgetConfigOverride>(v) }
                            .getOrNull()?.let { put(typeId, it) }
                    }
                }
            }
        }
    }

    suspend fun clearTypeDefault(widgetTypeId: String) {
        context.glassDataStore.edit { it.remove(Keys.widgetTypeDefault(widgetTypeId)) }
    }

    suspend fun saveTypeDefault(widgetTypeId: String, override: WidgetConfigOverride) {
        context.glassDataStore.edit { it[Keys.widgetTypeDefault(widgetTypeId)] = json.encodeToString(override) }
    }

    suspend fun recordRefreshRequested(appWidgetId: Int, timestampMs: Long = System.currentTimeMillis()) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return
        context.glassDataStore.edit { prefs ->
            val cur = decode(prefs[Keys.widgetOverride(appWidgetId)], WidgetConfigOverride())
            prefs[Keys.widgetOverride(appWidgetId)] = json.encodeToString(cur.copy(lastRefreshRequestedMs = timestampMs))
        }
    }

    suspend fun recordFetchSuccess(appWidgetId: Int, timestampMs: Long = System.currentTimeMillis()) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return
        context.glassDataStore.edit { prefs ->
            val cur = decode(prefs[Keys.widgetOverride(appWidgetId)], WidgetConfigOverride())
            prefs[Keys.widgetOverride(appWidgetId)] = json.encodeToString(cur.copy(lastFetchSuccessMs = timestampMs))
        }
    }

    suspend fun recordRenderSuccess(appWidgetId: Int, timestampMs: Long = System.currentTimeMillis()) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return
        context.glassDataStore.edit { prefs ->
            val cur = decode(prefs[Keys.widgetOverride(appWidgetId)], WidgetConfigOverride())
            prefs[Keys.widgetOverride(appWidgetId)] = json.encodeToString(cur.copy(lastRenderSuccessMs = timestampMs))
        }
    }

    /**
     * Atomically clones an installed widget's configuration and instance-specific content
     * to a newly confirmed widget ID without fabricating refresh timestamps.
     */
    suspend fun duplicateWidgetConfig(sourceWidgetId: Int, targetWidgetId: Int) {
        if (!WidgetOwnershipValidator.isValidId(sourceWidgetId) || !WidgetOwnershipValidator.isValidId(targetWidgetId)) return
        if (sourceWidgetId == targetWidgetId) return
        context.glassDataStore.edit { prefs ->
            prefs[Keys.widgetOverride(sourceWidgetId)]?.let { raw ->
                val src = decode(raw, WidgetConfigOverride())
                val copied = src.copy(
                    lastRefreshedMs = 0L,
                    lastRefreshRequestedMs = 0L,
                    lastFetchSuccessMs = 0L,
                    lastRenderSuccessMs = 0L
                )
                prefs[Keys.widgetOverride(targetWidgetId)] = json.encodeToString(copied)
            }
            prefs[Keys.widgetTasks(sourceWidgetId)]?.let { prefs[Keys.widgetTasks(targetWidgetId)] = it }
            prefs[Keys.widgetNotes(sourceWidgetId)]?.let { prefs[Keys.widgetNotes(targetWidgetId)] = it }
            prefs[Keys.widgetNoteIndex(sourceWidgetId)]?.let { prefs[Keys.widgetNoteIndex(targetWidgetId)] = it }
            prefs[Keys.widgetSmartStack(sourceWidgetId)]?.let { prefs[Keys.widgetSmartStack(targetWidgetId)] = it }
            prefs[Keys.widgetWeatherCache(sourceWidgetId)]?.let { prefs[Keys.widgetWeatherCache(targetWidgetId)] = it }
            prefs[Keys.widgetPomodoro(sourceWidgetId)]?.let { raw ->
                val srcPomo = decode(raw, PomodoroState())
                val totalMs = if (srcPomo.isBreak) 5 * 60_000L else 25 * 60_000L
                prefs[Keys.widgetPomodoro(targetWidgetId)] = json.encodeToString(
                    PomodoroState(running = false, isBreak = srcPomo.isBreak, remainingMs = totalMs)
                )
            }
        }
    }

    suspend fun getInstanceWeatherCache(appWidgetId: Int): WeatherSnapshot? {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return null
        val raw = context.glassDataStore.data.first()[Keys.widgetWeatherCache(appWidgetId)] ?: return null
        return decode(raw, WeatherSnapshot()).takeIf { it.measurementSchema == WeatherRepository.MEASUREMENT_SCHEMA }
    }

    suspend fun saveInstanceWeatherCache(appWidgetId: Int, snapshot: WeatherSnapshot) {
        if (!WidgetOwnershipValidator.isValidId(appWidgetId)) return
        context.glassDataStore.edit { it[Keys.widgetWeatherCache(appWidgetId)] = json.encodeToString(snapshot) }
    }

    val customCollectionsFlow: Flow<List<GlasoraCollection>> = context.glassDataStore.data.map { it[Keys.CUSTOM_COLLECTIONS] }.distinctUntilChanged().map { raw ->
        decode(raw, emptyList())
    }

    suspend fun getCustomCollections(): List<GlasoraCollection> = customCollectionsFlow.first()

    suspend fun saveCustomCollections(collections: List<GlasoraCollection>) {
        val safe = collections.take(CollectionValidator.MAX_CUSTOM_COLLECTIONS).map { it.copy(isBuiltIn = false) }
        context.glassDataStore.edit { it[Keys.CUSTOM_COLLECTIONS] = json.encodeToString(safe) }
    }

    val customTemplatesV2Flow: Flow<List<CustomCardTemplateV2>> = context.glassDataStore.data.map { it[Keys.CUSTOM_TEMPLATES_V2] to it[Keys.CUSTOM_WIDGET_TEMPLATE] }
        .distinctUntilChanged().map { (templates, legacy) ->
        val list = decode<List<CustomCardTemplateV2>>(templates, emptyList())
        if (list.isNotEmpty()) list
        else listOf(decode(legacy, CustomWidgetTemplate()).toDeclarativeV2("tpl_default"))
    }

    suspend fun getCustomTemplatesV2(): List<CustomCardTemplateV2> = customTemplatesV2Flow.first()

    suspend fun saveCustomTemplatesV2(templates: List<CustomCardTemplateV2>) {
        val safe = templates.take(CustomBuilderValidator.MAX_TEMPLATES).map { CustomBuilderValidator.sanitize(it) }
        context.glassDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_TEMPLATES_V2] = json.encodeToString(safe)
            safe.firstOrNull()?.let { prefs[Keys.CUSTOM_WIDGET_TEMPLATE] = json.encodeToString(it.toLegacyV1()) }
        }
    }

    suspend fun getCustomTemplateForWidget(appWidgetId: Int): CustomCardTemplateV2 {
        val templates = getCustomTemplatesV2()
        val chosenId = if (WidgetOwnershipValidator.isValidId(appWidgetId)) {
            getWidgetOverride(appWidgetId).customTemplateId
        } else null
        if (chosenId != null) return templates.firstOrNull { it.id == chosenId }
            ?: CustomCardTemplateV2(name = "Missing template", blocks = listOf(
                CustomBlock(id = "missing", type = CustomBlockType.TEXT, text = "Template missing — configure widget")))
        return templates.firstOrNull() ?: CustomCardTemplateV2()
    }

    val customMeshSpecsFlow: Flow<List<com.liquidglass.widgets.core.glass.MeshWallpaperSpec>> =
        context.glassDataStore.data.map { it[Keys.CUSTOM_MESH_SPECS] }.distinctUntilChanged().map { raw ->
            decode(raw, emptyList())
        }

    suspend fun getCustomMeshSpecs(): List<com.liquidglass.widgets.core.glass.MeshWallpaperSpec> =
        customMeshSpecsFlow.first()

    suspend fun getMeshSpecById(specId: String?): com.liquidglass.widgets.core.glass.MeshWallpaperSpec? {
        if (specId.isNullOrBlank()) return null
        return getCustomMeshSpecs().firstOrNull { it.id == specId }
    }

    suspend fun saveCustomMeshSpecs(specs: List<com.liquidglass.widgets.core.glass.MeshWallpaperSpec>) {
        val safe = specs.take(12).map { it.sanitized() }
        context.glassDataStore.edit { it[Keys.CUSTOM_MESH_SPECS] = json.encodeToString(safe) }
    }

    private fun defaultUnitsForLocale(): UnitsConfig {
        val country = Locale.getDefault().country.uppercase(Locale.US)
        val imperial = country in setOf("US", "LR", "MM")
        return UnitsConfig(
            useFahrenheit = imperial,
            useMph = imperial,
            use24HourClock = false,
            cityName = if (imperial) "San Francisco" else "Bengaluru",
            latitude = if (imperial) 37.7749 else 12.9716,
            longitude = if (imperial) -122.4194 else 77.5946,
            baseCurrency = if (country == "IN" || !imperial) "INR" else "USD",
            targetCurrency = if (country == "IN" || !imperial) "USD" else "EUR"
        )
    }

    private inline fun <reified T> decode(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { json.decodeFromString<T>(raw) }.getOrDefault(fallback)
    }
}
