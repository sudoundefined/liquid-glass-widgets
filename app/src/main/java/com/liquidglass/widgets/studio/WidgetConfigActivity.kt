package com.liquidglass.widgets.studio

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.CountdownEvent
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.glass.GlassPreset
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.util.UnitConversionMode
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch

/**
 * Launched via APPWIDGET_CONFIGURE whenever a widget is placed or edited.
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
        if (!com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isOwnedWidget(applicationContext, widgetId)) {
            finish()
            return
        }
        val prefs = GlassPreferencesRepository(applicationContext)

        setContent {
            val uiPrefs by prefs.uiPrefsFlow.collectAsState(initial = StudioUiPrefs())
            LiquidGlassStudioTheme(
                appearance = uiPrefs.appearance,
                dynamicColor = uiPrefs.dynamicColor
            ) {
                WidgetConfigScreen(
                    appWidgetId = widgetId,
                    prefs = prefs,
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
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var override by remember { mutableStateOf(WidgetConfigOverride()) }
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
    var cityResults by remember { mutableStateOf<List<com.liquidglass.widgets.core.data.GeoCity>>(emptyList()) }
    var citySearching by remember { mutableStateOf(false) }
    var citySearchStatus by remember { mutableStateOf("") }
    var tasksCleared by remember { mutableStateOf(false) }
    var notesCleared by remember { mutableStateOf(false) }
    var templatesV2 by remember { mutableStateOf<List<com.liquidglass.widgets.core.data.CustomCardTemplateV2>>(emptyList()) }

    LaunchedEffect(appWidgetId) {
        if (com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isValidId(appWidgetId)) {
            override = prefs.getWidgetOverride(appWidgetId)
            photoCaption = override.photoCaption
            customLabel = override.customLabel.orEmpty()
            instanceCity = override.instanceCityName.orEmpty()
            instanceLat = override.instanceLat
            instanceLon = override.instanceLon
            templatesV2 = prefs.getCustomTemplatesV2()
            val curTasks = prefs.getTasksForWidget(appWidgetId)
            task1 = curTasks.getOrNull(0)?.title.orEmpty()
            task2 = curTasks.getOrNull(1)?.title.orEmpty()
            task3 = curTasks.getOrNull(2)?.title.orEmpty()
            val curNotes = prefs.getNotesForWidget(appWidgetId)
            note1 = curNotes.getOrNull(0).orEmpty()
            note2 = curNotes.getOrNull(1).orEmpty()
            note3 = curNotes.getOrNull(2).orEmpty()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val safeUris = uris.filter { it.scheme.equals("content", ignoreCase = true) }
            safeUris.forEach { uri ->
                com.liquidglass.widgets.core.glass.SafeImageDecoder.tryPersistReadPermission(context, uri)
            }
            override = override.copy(photoUris = safeUris.map { it.toString() }, activePhotoIndex = 0)
        }
    }

    val bg = remember { ProceduralWallpaperGenerator.generate("midnight_glass", 640, 1400) }
    Box(modifier = Modifier.fillMaxSize()) {
        Image(bitmap = bg.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Customize Widget", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Per-widget glass style, photos, quotes & modes", fontSize = 13.sp, color = GlassColors.InkSecondary)
            }

            // Glass style override
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Glass Preset Override", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                GlassPillChip("Global", override.preset == null, { override = override.copy(preset = null) })
                            }
                            items(GlassPreset.entries) { p ->
                                GlassPillChip(p.label, override.preset == p, { override = override.copy(preset = p) })
                            }
                        }
                    }
                }
            }

            // Per-widget Text Scale override (LG-020)
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Text Scale", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(90, 100, 110).forEach { pct ->
                                GlassPillChip(
                                    label = "$pct%",
                                    selected = override.textScalePct == pct,
                                    onClick = { override = override.copy(textScalePct = pct) }
                                )
                            }
                        }
                    }
                }
            }

            // Flip vs Date override
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Flip Clock / Minimal Date Mode", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("AUTO", "FLIP", "DATE").forEach { mode ->
                                GlassPillChip(
                                    label = mode,
                                    selected = (override.flipModeOverride ?: "AUTO") == mode,
                                    onClick = { override = override.copy(flipModeOverride = mode) }
                                )
                            }
                        }
                    }
                }
            }

            // Converter Mode
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Converter Default Mode", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(UnitConversionMode.entries) { m ->
                                GlassPillChip(
                                    label = m.label,
                                    selected = override.converterMode == m,
                                    onClick = { override = override.copy(converterMode = m) }
                                )
                            }
                        }
                    }
                }
            }

            // Photo Frame picker
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Photo Frame Album (${override.photoUris.size} selected)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        OutlinedTextField(
                            value = photoCaption,
                            onValueChange = { photoCaption = it },
                            label = { Text("Caption pill") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        GlassPillChip(
                            label = "Pick Photos",
                            selected = true,
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                }
            }

            // Add custom quote
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Custom Quote", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        OutlinedTextField(value = quoteText, onValueChange = { quoteText = it }, label = { Text("Quote") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = quoteAuthor, onValueChange = { quoteAuthor = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Add countdown event
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Countdown Event", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        OutlinedTextField(value = eventTitle, onValueChange = { eventTitle = it }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = eventDaysAhead, onValueChange = { eventDaysAhead = it }, label = { Text("Days from today") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Per-widget Surface Finish override
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Surface Finish Override", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                GlassPillChip("Global", override.finish == null, { override = override.copy(finish = null) })
                            }
                            items(com.liquidglass.widgets.core.glass.SurfaceFinish.entries) { f ->
                                GlassPillChip(f.label, override.finish == f, { override = override.copy(finish = f) })
                            }
                        }
                    }
                }
            }

            // Editable Tasks Checklist (per-instance)
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tasks Checklist (This Widget)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            GlassPillChip("Clear all", tasksCleared, {
                                task1 = ""; task2 = ""; task3 = ""; tasksCleared = true
                            })
                        }
                        OutlinedTextField(value = task1, onValueChange = { task1 = it; tasksCleared = false }, label = { Text("Task 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = task2, onValueChange = { task2 = it; tasksCleared = false }, label = { Text("Task 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = task3, onValueChange = { task3 = it; tasksCleared = false }, label = { Text("Task 3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Editable Glass Notes (per-instance)
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Glass Notes Deck (This Widget)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            GlassPillChip("Clear all", notesCleared, {
                                note1 = ""; note2 = ""; note3 = ""; notesCleared = true
                            })
                        }
                        OutlinedTextField(value = note1, onValueChange = { note1 = it; notesCleared = false }, label = { Text("Note 1") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note2, onValueChange = { note2 = it; notesCleared = false }, label = { Text("Note 2") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note3, onValueChange = { note3 = it; notesCleared = false }, label = { Text("Note 3") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Editable Custom Name & Per-Instance Options (v1.3.1 verified multi-city geocoding)
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Widget Name & Instance Options", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        OutlinedTextField(
                            value = customLabel,
                            onValueChange = { customLabel = it.take(32) },
                            label = { Text("Custom widget name (My Widgets)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = instanceCity,
                            onValueChange = {
                                instanceCity = it.take(40)
                                // Editing text invalidates previous coordinates until user picks a verified result
                                instanceLat = null
                                instanceLon = null
                                citySearchStatus = ""
                            },
                            label = { Text("Weather city override (search & verify)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassPillChip(
                                label = if (citySearching) "Searching…" else "Search city",
                                selected = instanceLat != null && instanceLon != null,
                                onClick = {
                                    if (!citySearching && instanceCity.trim().length >= 2) {
                                        citySearching = true
                                        scope.launch {
                                            val found = com.liquidglass.widgets.core.data.WeatherRepository(context, prefs)
                                                .searchCities(instanceCity.trim())
                                            cityResults = found
                                            citySearching = false
                                            citySearchStatus = if (found.isEmpty()) "No matching cities found (check network)" else "Tap a result below to verify"
                                        }
                                    }
                                }
                            )
                            if (instanceCity.isNotBlank() || instanceLat != null) {
                                GlassPillChip("Use global city", false, {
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
                                text = "Verified: $instanceCity (${String.format(java.util.Locale.US, "%.2f, %.2f", instanceLat, instanceLon)})",
                                fontSize = 11.sp,
                                color = Color(0xFFB8F3DF)
                            )
                        } else if (citySearchStatus.isNotBlank()) {
                            Text(citySearchStatus, fontSize = 11.sp, color = GlassColors.InkSecondary)
                        }
                        if (cityResults.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(cityResults) { geo ->
                                    GlassPillChip(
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
                        Text("Smart Contrast Override", fontSize = 12.sp, color = GlassColors.InkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassPillChip("Global", override.smartContrastOverride == null, { override = override.copy(smartContrastOverride = null) })
                            GlassPillChip("On", override.smartContrastOverride == true, { override = override.copy(smartContrastOverride = true) })
                            GlassPillChip("Off", override.smartContrastOverride == false, { override = override.copy(smartContrastOverride = false) })
                        }
                        if (templatesV2.isNotEmpty()) {
                            Text("Custom Card Template", fontSize = 12.sp, color = GlassColors.InkSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    GlassPillChip("Default", override.customTemplateId == null, { override = override.copy(customTemplateId = null) })
                                }
                                items(templatesV2) { tpl ->
                                    GlassPillChip(tpl.name, override.customTemplateId == tpl.id, { override = override.copy(customTemplateId = tpl.id) })
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    opacity = 0.34f,
                    onClick = {
                        scope.launch {
                            if (!com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isOwnedWidget(context, appWidgetId)) {
                                android.widget.Toast.makeText(context, "Widget no longer available", android.widget.Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            run {
                                if (instanceCity.isNotBlank() && (instanceLat == null || instanceLon == null)) {
                                    android.widget.Toast.makeText(context, "Select a verified city or clear the field", android.widget.Toast.LENGTH_SHORT).show()
                                    return@launch
                                }
                                val verifiedCity = if (instanceCity.trim().isNotEmpty() && instanceLat != null && instanceLon != null) {
                                    instanceCity.trim()
                                } else null
                                var updated = override.copy(
                                    photoCaption = photoCaption,
                                    customLabel = customLabel.trim().ifEmpty { null },
                                    instanceCityName = verifiedCity,
                                    instanceLat = if (verifiedCity != null) instanceLat else null,
                                    instanceLon = if (verifiedCity != null) instanceLon else null
                                )
                                if (eventTitle.isNotBlank()) {
                                    val days = eventDaysAhead.toLongOrNull()?.coerceIn(1L, 36500L) ?: 30L
                                    val now = System.currentTimeMillis()
                                    val id = "ev_$now"
                                    val newEv = CountdownEvent(id, eventTitle.trim(), now + days * 86_400_000L, now)
                                    val all = listOf(newEv) + prefs.getCountdowns()
                                    prefs.saveCountdowns(all)
                                    updated = updated.copy(countdownId = id)
                                }
                                prefs.updateWidgetOverride(appWidgetId) { current -> updated.copy(lastRefreshRequestedMs = current.lastRefreshRequestedMs, lastFetchSuccessMs = current.lastFetchSuccessMs, lastRenderSuccessMs = current.lastRenderSuccessMs) }
                                val provider = android.appwidget.AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider?.className
                                if (provider == com.liquidglass.widgets.widgets.productivity.TasksWidget::class.java.name) {
                                val existingTasks = prefs.getTasksForWidget(appWidgetId)
                                val editedTasks = listOf(task1, task2, task3)
                                    .mapIndexedNotNull { idx, title ->
                                        val clean = title.trim()
                                        if (clean.isEmpty()) null
                                        else com.liquidglass.widgets.core.data.TaskItem(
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
                                if (provider == com.liquidglass.widgets.widgets.productivity.NotesWidget::class.java.name) {
                                val editedNotes = listOf(note1, note2, note3).map { it.trim() }.filter { it.isNotEmpty() }
                                if (notesCleared || editedNotes.isEmpty()) {
                                    prefs.clearNotesForWidget(appWidgetId)
                                } else {
                                    prefs.saveNotesForWidget(appWidgetId, editedNotes)
                                }
                                }
                                if (verifiedCity != null || override.instanceCityName != null) {
                                    prefs.recordRefreshRequested(appWidgetId, System.currentTimeMillis())
                                    SyncWorkers.enqueueOneTimeWeatherSync(context)
                                }
                            }
                            if (quoteText.isNotBlank()) {
                                prefs.addCustomQuote(quoteText, quoteAuthor)
                            }
                            onDone()
                        }
                    }
                ) {
                    Text(
                        text = "Save & Apply Widget",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
