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
                        val provider = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            mgr.getAppWidgetInfo(widgetId)?.provider
                        } else null
                        if (provider != null) {
                            val refreshIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                                component = provider
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                            }
                            applicationContext.sendBroadcast(refreshIntent)
                        } else {
                            SyncWorkers.refreshAllWidgets(applicationContext)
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

    LaunchedEffect(appWidgetId) {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            override = prefs.getWidgetOverride(appWidgetId)
            photoCaption = override.photoCaption
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            override = override.copy(photoUris = uris.map { it.toString() }, activePhotoIndex = 0)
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

            item {
                Spacer(Modifier.height(6.dp))
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    opacity = 0.34f,
                    onClick = {
                        scope.launch {
                            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                var updated = override.copy(photoCaption = photoCaption)
                                if (eventTitle.isNotBlank()) {
                                    val days = eventDaysAhead.toLongOrNull()?.coerceAtLeast(1L) ?: 30L
                                    val now = System.currentTimeMillis()
                                    val id = "ev_$now"
                                    val newEv = CountdownEvent(id, eventTitle.trim(), now + days * 86_400_000L, now)
                                    val all = listOf(newEv) + prefs.getCountdowns()
                                    prefs.saveCountdowns(all)
                                    updated = updated.copy(countdownId = id)
                                }
                                prefs.saveWidgetOverride(appWidgetId, updated)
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
