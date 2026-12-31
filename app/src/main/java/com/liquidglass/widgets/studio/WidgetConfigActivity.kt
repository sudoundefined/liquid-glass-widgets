package com.liquidglass.widgets.studio

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.CountdownEvent
import com.liquidglass.widgets.core.data.WidgetPickerPreview
import com.liquidglass.widgets.core.data.CustomCardTemplateV2
import com.liquidglass.widgets.core.data.GeoCity
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.TaskItem
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.data.WidgetConfigSchema
import com.liquidglass.widgets.core.data.WidgetConfigSection
import com.liquidglass.widgets.core.data.WidgetOwnershipValidator
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.SafeImageDecoder
import com.liquidglass.widgets.core.glass.SurfaceFinish
import com.liquidglass.widgets.core.util.UnitConversionMode
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Launched via APPWIDGET_CONFIGURE whenever a widget is placed or edited from My Widgets.
 * Uses the main Glasora Material 3 Expressive design system and renders only sections
 * applicable to the specific widget provider being configured.
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        if (!WidgetOwnershipValidator.isOwnedWidget(applicationContext, widgetId)) {
            finish()
            return
        }
        val prefs = GlassPreferencesRepository(applicationContext)

        setContent {
            val uiPrefs by prefs.uiPrefsFlow.collectAsStateWithLifecycle(initialValue = StudioUiPrefs())
            LiquidGlassStudioTheme(
                appearance = uiPrefs.appearance,
                dynamicColor = uiPrefs.dynamicColor
            ) {
                WidgetConfigScreen(
                    appWidgetId = widgetId,
                    prefs = prefs,
                    onCancel = { finish() },
                    onDone = {
                        val mgr = AppWidgetManager.getInstance(applicationContext)
                        val provider = mgr.getAppWidgetInfo(widgetId)?.provider
                        if (provider != null && provider.packageName == applicationContext.packageName) {
                            val refreshIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                                component = provider
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                            }
                            applicationContext.sendBroadcast(refreshIntent)
                        }
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    appWidgetId: Int,
    prefs: GlassPreferencesRepository,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val c = LocalStudioColors.current
    val globalGlass by prefs.glassConfigFlow.collectAsStateWithLifecycle(initialValue = GlassStyleConfig())

    val providerClassName = remember(context, appWidgetId) {
        AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider?.className
    }
    val widgetEntry = remember(providerClassName) {
        WidgetConfigSchema.entryForProviderClassName(providerClassName)
    }
    val sections = remember(widgetEntry) {
        WidgetConfigSchema.sectionsFor(widgetEntry).toSet()
    }
    val activeWall = remember(globalGlass.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(globalGlass.proceduralWallpaperId)
    }

    var override by remember { mutableStateOf(WidgetConfigOverride()) }
    var previousAppearance by remember(appWidgetId) { mutableStateOf<WidgetConfigOverride?>(null) }
    val gallerySelected = remember(override) {
        override.visualConfig != null && override == override.withGalleryStyle()
    }
    var quoteText by remember { mutableStateOf("") }
    var quoteAuthor by remember { mutableStateOf("") }
    var eventTitle by remember { mutableStateOf("") }
    var eventDaysAhead by remember { mutableStateOf("30") }
    var photoCaption by remember { mutableStateOf("Captured Moment") }
    var task1 by remember { mutableStateOf("") }
    var task2 by remember { mutableStateOf("") }
    var task3 by remember { mutableStateOf("") }
    var note1 by remember { mutableStateOf("") }
    var note2 by remember { mutableStateOf("") }
    var note3 by remember { mutableStateOf("") }
    var customLabel by remember { mutableStateOf("") }
    var instanceCity by remember { mutableStateOf("") }
    var instanceLat by remember { mutableStateOf<Double?>(null) }
    var instanceLon by remember { mutableStateOf<Double?>(null) }
    var cityResults by remember { mutableStateOf<List<GeoCity>>(emptyList()) }
    var citySearching by remember { mutableStateOf(false) }
    var citySearchStatus by remember { mutableStateOf("") }
    var tasksCleared by remember { mutableStateOf(false) }
    var notesCleared by remember { mutableStateOf(false) }
    var templatesV2 by remember { mutableStateOf<List<CustomCardTemplateV2>>(emptyList()) }

    LaunchedEffect(appWidgetId, sections) {
        if (WidgetOwnershipValidator.isValidId(appWidgetId)) {
            override = prefs.getWidgetOverride(appWidgetId)
            photoCaption = override.photoCaption
            customLabel = override.customLabel.orEmpty()
            instanceCity = override.instanceCityName.orEmpty()
            instanceLat = override.instanceLat
            instanceLon = override.instanceLon
            if (WidgetConfigSection.CUSTOM_TEMPLATE in sections) {
                templatesV2 = prefs.getCustomTemplatesV2()
            }
            if (WidgetConfigSection.TASKS_LIST in sections) {
                val curTasks = prefs.getTasksForWidget(appWidgetId)
                task1 = curTasks.getOrNull(0)?.title.orEmpty()
                task2 = curTasks.getOrNull(1)?.title.orEmpty()
                task3 = curTasks.getOrNull(2)?.title.orEmpty()
            }
            if (WidgetConfigSection.NOTES_DECK in sections) {
                val curNotes = prefs.getNotesForWidget(appWidgetId)
                note1 = curNotes.getOrNull(0).orEmpty()
                note2 = curNotes.getOrNull(1).orEmpty()
                note3 = curNotes.getOrNull(2).orEmpty()
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val safeUris = uris.filter { it.scheme.equals("content", ignoreCase = true) }
            safeUris.forEach { uri ->
                SafeImageDecoder.tryPersistReadPermission(context, uri)
            }
            override = override.copy(photoUris = safeUris.map { it.toString() }, activePhotoIndex = 0)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = c.surfaceElevated,
        unfocusedContainerColor = c.surfaceElevated,
        focusedBorderColor = c.mint,
        unfocusedBorderColor = c.edge,
        focusedTextColor = c.ink,
        unfocusedTextColor = c.ink,
        focusedLabelColor = c.mint,
        unfocusedLabelColor = c.sub,
        cursorColor = c.mint
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        StudioHeader(
            title = widgetEntry?.title ?: "Customize Widget",
            subtitle = if (widgetEntry != null) {
                "${widgetEntry.category.label} · ${widgetEntry.sizeLabel} · Instance #$appWidgetId"
            } else {
                "Instance #$appWidgetId"
            },
            showBack = true,
            onBack = onCancel
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = PrismaticSpace.lg, end = PrismaticSpace.lg, bottom = PrismaticSpace.xl),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            // Live widget preview card matching main app style
            if (widgetEntry != null) {
                item(key = "preview") {
                    val previewLight = when (override.preset) {
                        GlassPreset.LIQUID_CLEAR -> true
                        GlassPreset.SMOKED_DARK -> false
                        else -> activeWall.isLight
                    }
                    StudioCard {
                        MeshWallpaperSurface(
                            wallpaperKey = activeWall.collectionKey,
                            cornerRadius = PrismaticRadius.control,
                            contentPadding = PaddingValues(PrismaticSpace.md),
                            previewWidth = 512,
                            previewHeight = 256,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                val art = WidgetPickerPreview.layout(widgetEntry.providerClass)
                                if (gallerySelected && art != 0) {
                                    AndroidView(
                                        factory = { ctx -> android.view.LayoutInflater.from(ctx).inflate(art, null, false) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    WidgetLibraryMiniPreview(
                                        widgetId = widgetEntry.id,
                                        lightBackdrop = previewLight
                                    )
                                }
                            }
                        }
                        StudioChip(
                            label = stringResource(R.string.match_gallery),
                            selected = gallerySelected,
                            onClick = {
                                if (gallerySelected) {
                                    val previous = previousAppearance
                                    override = if (previous == null) override.withoutVisualOverrides() else override.copy(
                                        visualConfig = previous.visualConfig, preset = previous.preset, finish = previous.finish,
                                        opacityPct = previous.opacityPct, blurDp = previous.blurDp, cornerRadiusDp = previous.cornerRadiusDp,
                                        smartContrastOverride = previous.smartContrastOverride, highContrastOverride = previous.highContrastOverride
                                    )
                                    previousAppearance = null
                                } else {
                                    previousAppearance = override
                                    override = override.withGalleryStyle()
                                }
                            }
                        )
                        Text(
                            stringResource(if (gallerySelected) R.string.gallery_style_sample else R.string.gallery_style_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.sub
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = widgetEntry.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.sub
                                )
                                Text(
                                    text = "${widgetEntry.dataSourceNote} · ${widgetEntry.permissionNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.sub
                                )
                            }
                        }
                    }
                }
            }

            // Custom Builder template picker (custom_builder only)
            if (WidgetConfigSection.CUSTOM_TEMPLATE in sections) {
                item(key = "customTemplate") {
                    StudioCard {
                        Text("Card Template", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                        if (templatesV2.isEmpty()) {
                            Text(
                                "No saved Builder 2.0 templates yet. Create one in Custom Builder.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.sub
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item(key = "tpl_default") {
                                    StudioChip("Default", override.customTemplateId == null, { override = override.copy(customTemplateId = null) })
                                }
                                items(templatesV2, key = { it.id }) { tpl ->
                                    StudioChip(tpl.name, override.customTemplateId == tpl.id, { override = override.copy(customTemplateId = tpl.id) })
                                }
                            }
                        }
                    }
                }
            }

            // Tasks Checklist (tasks only)
            if (WidgetConfigSection.TASKS_LIST in sections) {
                item(key = "tasks") {
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tasks Checklist", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                            StudioChip("Clear all", tasksCleared, {
                                task1 = ""; task2 = ""; task3 = ""; tasksCleared = true
                            })
                        }
                        OutlinedTextField(value = task1, onValueChange = { task1 = it; tasksCleared = false }, label = { Text("Task 1") }, singleLine = true, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = task2, onValueChange = { task2 = it; tasksCleared = false }, label = { Text("Task 2") }, singleLine = true, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = task3, onValueChange = { task3 = it; tasksCleared = false }, label = { Text("Task 3") }, singleLine = true, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Glass Notes Deck (notes only)
            if (WidgetConfigSection.NOTES_DECK in sections) {
                item(key = "notes") {
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Glass Notes Deck", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                            StudioChip("Clear all", notesCleared, {
                                note1 = ""; note2 = ""; note3 = ""; notesCleared = true
                            })
                        }
                        OutlinedTextField(value = note1, onValueChange = { note1 = it; notesCleared = false }, label = { Text("Note 1") }, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note2, onValueChange = { note2 = it; notesCleared = false }, label = { Text("Note 2") }, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note3, onValueChange = { note3 = it; notesCleared = false }, label = { Text("Note 3") }, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Weather city override (weather widgets, smart_stack, custom_builder)
            if (WidgetConfigSection.WEATHER_CITY in sections) {
                item(key = "weatherCity") {
                    StudioCard {
                        Text("Weather Location (This Widget)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                        OutlinedTextField(
                            value = instanceCity,
                            onValueChange = {
                                instanceCity = it.take(40)
                                instanceLat = null
                                instanceLon = null
                                citySearchStatus = ""
                            },
                            label = { Text("Search city override") },
                            singleLine = true,
                            shape = RoundedCornerShape(PrismaticRadius.control),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioChip(
                                label = if (citySearching) "Searching…" else "Search city",
                                selected = instanceLat != null && instanceLon != null,
                                onClick = {
                                    if (!citySearching && instanceCity.trim().length >= 2) {
                                        citySearching = true
                                        scope.launch {
                                            val found = WeatherRepository(context, prefs).searchCities(instanceCity.trim())
                                            cityResults = found
                                            citySearching = false
                                            citySearchStatus = if (found.isEmpty()) "No matching cities found (check network)" else "Tap a result below to verify"
                                        }
                                    }
                                }
                            )
                            if (instanceCity.isNotBlank() || instanceLat != null) {
                                StudioChip("Use global city", false, {
                                    instanceCity = ""
                                    instanceLat = null
                                    instanceLon = null
                                    cityResults = emptyList()
                                    citySearchStatus = "Cleared — widget will follow global weather location"
                                })
                            }
                        }
                        if (instanceLat != null && instanceLon != null) {
                            Text(
                                text = "Verified: $instanceCity (${String.format(Locale.US, "%.2f, %.2f", instanceLat, instanceLon)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.mint
                            )
                        } else if (citySearchStatus.isNotBlank()) {
                            Text(citySearchStatus, style = MaterialTheme.typography.bodySmall, color = c.sub)
                        }
                        if (cityResults.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(cityResults, key = { "${it.name}_${it.latitude}_${it.longitude}" }) { geo ->
                                    StudioChip(
                                        label = geo.displayLabel,
                                        selected = instanceLat == geo.latitude && instanceLon == geo.longitude,
                                        onClick = {
                                            instanceCity = geo.name
                                            instanceLat = geo.latitude
                                            instanceLon = geo.longitude
                                            cityResults = emptyList()
                                            citySearchStatus = ""
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Flip Clock / Minimal Date override (flip_date only)
            if (WidgetConfigSection.FLIP_MODE in sections) {
                item(key = "flipMode") {
                    StudioCard {
                        Text("Clock / Date Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("AUTO", "FLIP", "DATE").forEach { mode ->
                                StudioChip(
                                    label = mode,
                                    selected = (override.flipModeOverride ?: "AUTO") == mode,
                                    onClick = { override = override.copy(flipModeOverride = mode) }
                                )
                            }
                        }
                    }
                }
            }

            // Converter Mode (currency_unit only)
            if (WidgetConfigSection.CONVERTER_MODE in sections) {
                item(key = "converterMode") {
                    StudioCard {
                        Text("Converter Default Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(UnitConversionMode.entries, key = { it.name }) { m ->
                                StudioChip(
                                    label = m.label,
                                    selected = override.converterMode == m,
                                    onClick = { override = override.copy(converterMode = m) }
                                )
                            }
                        }
                    }
                }
            }

            // Photo Frame picker (photo_frame only)
            if (WidgetConfigSection.PHOTO_ALBUM in sections) {
                item(key = "photoAlbum") {
                    StudioCard {
                        Text(
                            "Photo Frame Album (${override.photoUris.size} selected)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink
                        )
                        OutlinedTextField(
                            value = photoCaption,
                            onValueChange = { photoCaption = it },
                            label = { Text("Caption pill") },
                            singleLine = true,
                            shape = RoundedCornerShape(PrismaticRadius.control),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        StudioGhostButton(
                            text = "Pick Photos",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                }
            }

            // Custom Quote (daily_quotes and smart_stack)
            if (WidgetConfigSection.CUSTOM_QUOTE in sections) {
                item(key = "customQuote") {
                    StudioCard {
                        Text("Add Custom Quote", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                        OutlinedTextField(value = quoteText, onValueChange = { quoteText = it }, label = { Text("Quote") }, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = quoteAuthor, onValueChange = { quoteAuthor = it }, label = { Text("Author") }, singleLine = true, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Countdown Event (countdown only)
            if (WidgetConfigSection.COUNTDOWN_EVENT in sections) {
                item(key = "countdownEvent") {
                    StudioCard {
                        Text("Add Countdown Event", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                        OutlinedTextField(value = eventTitle, onValueChange = { eventTitle = it }, label = { Text("Event title") }, singleLine = true, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = eventDaysAhead, onValueChange = { eventDaysAhead = it }, label = { Text("Days from today") }, singleLine = true, shape = RoundedCornerShape(PrismaticRadius.control), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Common Widget Label
            item(key = "widgetLabel") {
                StudioCard {
                    Text("Label", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it.take(32) },
                        label = { Text("Custom name in My Widgets") },
                        singleLine = true,
                        shape = RoundedCornerShape(PrismaticRadius.control),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Common Appearance Overrides (all widgets)
            item(key = "appearance") {
                StudioCard {
                    Text("Appearance Overrides", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = c.ink)

                    Text("Glass Preset", style = MaterialTheme.typography.bodySmall, color = c.sub)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "preset_global") {
                            StudioChip("Global", override.preset == null && !gallerySelected, {
                                override = if (gallerySelected) override.withoutVisualOverrides() else override.copy(preset = null)
                            })
                        }
                        items(GlassPreset.entries, key = { it.name }) { p ->
                            StudioChip(p.label, override.preset == p, {
                                override = if (gallerySelected) override.withoutVisualOverrides().copy(preset = p)
                                else override.copy(preset = p)
                            })
                        }
                    }

                    Text("Surface Finish", style = MaterialTheme.typography.bodySmall, color = c.sub)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "finish_global") {
                            StudioChip("Global", override.finish == null && !gallerySelected, {
                                override = if (gallerySelected) override.withoutVisualOverrides() else override.copy(finish = null)
                            })
                        }
                        items(SurfaceFinish.entries, key = { it.name }) { f ->
                            StudioChip(f.label, override.finish == f, {
                                override = if (gallerySelected) override.withoutVisualOverrides().copy(finish = f)
                                else override.copy(finish = f)
                            })
                        }
                    }

                    Text("Text Scale", style = MaterialTheme.typography.bodySmall, color = c.sub)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(90, 100, 110).forEach { pct ->
                            StudioChip(
                                label = "$pct%",
                                selected = override.textScalePct == pct,
                                onClick = { override = override.copy(textScalePct = pct) }
                            )
                        }
                    }

                    Text("Smart Contrast", style = MaterialTheme.typography.bodySmall, color = c.sub)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioChip("Global", override.smartContrastOverride == null, { override = override.copy(smartContrastOverride = null) })
                        StudioChip("On", override.smartContrastOverride == true, { override = override.copy(smartContrastOverride = true) })
                        StudioChip("Off", override.smartContrastOverride == false, { override = override.copy(smartContrastOverride = false) })
                    }
                }
            }

            item(key = "bottomSpacer") {
                Spacer(Modifier.height(4.dp))
            }
        }

        // Pinned action bar matching main Glasora styling
        Surface(
            color = c.surface,
            border = BorderStroke(1.dp, c.edge),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.md),
                horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioGhostButton(
                    text = "Reset style",
                    minHeight = PrismaticSize.touchMinimum,
                    onClick = { override = override.withoutVisualOverrides() },
                    modifier = Modifier.weight(0.9f)
                )
                StudioPrimaryButton(
                    text = "Save & Apply",
                    minHeight = PrismaticSize.touchMinimum,
                    onClick = {
                        scope.launch {
                            if (!WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId)) {
                                Toast.makeText(context, "Widget no longer available", Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            val hasWeather = WidgetConfigSection.WEATHER_CITY in sections
                            if (hasWeather && instanceCity.isNotBlank() && (instanceLat == null || instanceLon == null)) {
                                Toast.makeText(context, "Select a verified city or clear the field", Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            val verifiedCity = if (hasWeather && instanceCity.trim().isNotEmpty() && instanceLat != null && instanceLon != null) {
                                instanceCity.trim()
                            } else null
                            var updated = override.copy(
                                photoCaption = if (WidgetConfigSection.PHOTO_ALBUM in sections) photoCaption else override.photoCaption,
                                customLabel = customLabel.trim().ifEmpty { null },
                                instanceCityName = if (hasWeather) verifiedCity else override.instanceCityName,
                                instanceLat = if (hasWeather) (if (verifiedCity != null) instanceLat else null) else override.instanceLat,
                                instanceLon = if (hasWeather) (if (verifiedCity != null) instanceLon else null) else override.instanceLon
                            )
                            if (WidgetConfigSection.COUNTDOWN_EVENT in sections && eventTitle.isNotBlank()) {
                                val days = eventDaysAhead.toLongOrNull()?.coerceIn(1L, 36500L) ?: 30L
                                val now = System.currentTimeMillis()
                                val id = "ev_$now"
                                val newEv = CountdownEvent(id, eventTitle.trim(), now + days * 86_400_000L, now)
                                val all = listOf(newEv) + prefs.getCountdowns()
                                prefs.saveCountdowns(all)
                                updated = updated.copy(countdownId = id)
                            }
                            prefs.updateWidgetOverride(appWidgetId) { current ->
                                updated.copy(
                                    lastRefreshRequestedMs = current.lastRefreshRequestedMs,
                                    lastFetchSuccessMs = current.lastFetchSuccessMs,
                                    lastRenderSuccessMs = current.lastRenderSuccessMs
                                )
                            }
                            if (WidgetConfigSection.TASKS_LIST in sections) {
                                val existingTasks = prefs.getTasksForWidget(appWidgetId)
                                val editedTasks = listOf(task1, task2, task3)
                                    .mapIndexedNotNull { idx, title ->
                                        val clean = title.trim()
                                        if (clean.isEmpty()) null
                                        else TaskItem(
                                            title = clean,
                                            done = existingTasks.getOrNull(idx)?.done ?: false
                                        )
                                    }
                                if (tasksCleared || editedTasks.isEmpty()) {
                                    prefs.clearTasksForWidget(appWidgetId)
                                } else {
                                    prefs.saveTasksForWidget(appWidgetId, editedTasks)
                                }
                            }
                            if (WidgetConfigSection.NOTES_DECK in sections) {
                                val editedNotes = listOf(note1, note2, note3).map { it.trim() }.filter { it.isNotEmpty() }
                                if (notesCleared || editedNotes.isEmpty()) {
                                    prefs.clearNotesForWidget(appWidgetId)
                                } else {
                                    prefs.saveNotesForWidget(appWidgetId, editedNotes)
                                }
                            }
                            if (hasWeather && (verifiedCity != null || override.instanceCityName != null)) {
                                prefs.recordRefreshRequested(appWidgetId, System.currentTimeMillis())
                                SyncWorkers.enqueueOneTimeWeatherSync(context)
                            }
                            if (WidgetConfigSection.CUSTOM_QUOTE in sections && quoteText.isNotBlank()) {
                                prefs.addCustomQuote(quoteText, quoteAuthor)
                            }
                            onDone()
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}
