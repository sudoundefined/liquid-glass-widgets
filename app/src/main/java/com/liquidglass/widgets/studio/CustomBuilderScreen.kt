package com.liquidglass.widgets.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.CustomWidgetMetric
import com.liquidglass.widgets.core.data.CustomWidgetTapAction
import com.liquidglass.widgets.core.data.CustomWidgetTemplate
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSwitchRow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Custom Widget Builder studio screen (LG-022): configures the native
 * CustomBuilderWidget template with live optical glass preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomBuilderScreen(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onBack: () -> Unit,
    onPinBuilderWidget: () -> Unit,
    onRefreshBuilder: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val c = LocalStudioColors.current
    val scope = rememberCoroutineScope()
    var template by remember { mutableStateOf(CustomWidgetTemplate()) }

    LaunchedEffect(Unit) {
        template = prefs.getCustomWidgetTemplate()
    }

    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }
    val opacityPct = (glassConfig.opacity * 100f).toInt().coerceIn(10, 85)
    val blurDp = glassConfig.blurRadiusPx.toInt().coerceIn(0, 40)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = c.bg,
        unfocusedContainerColor = c.bg,
        focusedBorderColor = c.mint,
        unfocusedBorderColor = c.edge,
        focusedTextColor = c.ink,
        unfocusedTextColor = c.ink
    )

    val previewValue = when (template.metric) {
        CustomWidgetMetric.CLOCK -> "09:41"
        CustomWidgetMetric.DATE -> LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
        CustomWidgetMetric.BATTERY -> "Battery %"
        CustomWidgetMetric.WEATHER -> "Cached °"
        CustomWidgetMetric.NOTE -> "Saved note"
        CustomWidgetMetric.CUSTOM_TEXT -> template.customValue.ifBlank { "Glasora" }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Custom Builder",
            subtitle = "Build your own glass widget card",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MeshWallpaperSurface(
                    wallpaperKey = activeWall.collectionKey,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    previewWidth = 520,
                    previewHeight = 220
                ) {
                    LiquidGlassSurface(
                        cornerRadius = glassConfig.cornerRadiusDp.dp,
                        opacityPercent = opacityPct,
                        blurDp = blurDp,
                        material = glassConfig.glassMaterial,
                        lightBackdrop = activeWall.isLight,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { ink, subInk ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (template.showKicker) {
                                Text(
                                    text = template.title.ifBlank { "CUSTOM CARD" }.uppercase(Locale.US),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = c.mint
                                )
                            }
                            Text(
                                text = previewValue,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ink
                            )
                            Text(
                                text = template.subtitle,
                                fontSize = 12.sp,
                                color = subInk
                            )
                        }
                    }
                }
            }

            item {
                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Content mode", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CustomWidgetMetric.entries.forEach { m ->
                                StudioChip(
                                    label = m.label,
                                    selected = template.metric == m,
                                    onClick = { template = template.copy(metric = m) }
                                )
                            }
                        }

                        StudioSwitchRow(
                            title = "Show header kicker",
                            subtitle = "Display uppercase label above primary value.",
                            checked = template.showKicker,
                            onCheckedChange = { template = template.copy(showKicker = it) }
                        )

                        OutlinedTextField(
                            value = template.title,
                            onValueChange = { template = template.copy(title = it.take(32)) },
                            label = { Text("Header kicker", color = c.sub) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (template.metric == CustomWidgetMetric.CUSTOM_TEXT) {
                            OutlinedTextField(
                                value = template.customValue,
                                onValueChange = { template = template.copy(customValue = it.take(40)) },
                                label = { Text("Primary text", color = c.sub) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = template.subtitle,
                            onValueChange = { template = template.copy(subtitle = it.take(64)) },
                            label = { Text("Subtitle (optional)", color = c.sub) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tap action", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CustomWidgetTapAction.entries.forEach { action ->
                                StudioChip(
                                    label = action.label,
                                    selected = template.tapAction == action,
                                    onClick = { template = template.copy(tapAction = action) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioPrimaryButton(
                        text = "Save & Refresh",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                prefs.saveCustomWidgetTemplate(template)
                                onRefreshBuilder()
                                onToast("Custom widget updated")
                            }
                        }
                    )
                    StudioGhostButton(
                        text = "Pin Widget",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                prefs.saveCustomWidgetTemplate(template)
                                onPinBuilderWidget()
                            }
                        }
                    )
                }
            }

            item {
                StudioGhostButton(
                    text = "Reset template",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val def = CustomWidgetTemplate()
                        template = def
                        scope.launch {
                            prefs.saveCustomWidgetTemplate(def)
                            onRefreshBuilder()
                            onToast("Builder template reset")
                        }
                    }
                )
            }
        }
    }
}
