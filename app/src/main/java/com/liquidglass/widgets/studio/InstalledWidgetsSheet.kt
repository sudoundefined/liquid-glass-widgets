package com.liquidglass.widgets.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.WidgetCatalogEntry
import com.liquidglass.widgets.core.data.WidgetConfigOverride
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.studio.components.StudioEmptyState
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import kotlinx.coroutines.launch

private data class InstalledInstanceItem(
    val appWidgetId: Int,
    val entry: WidgetCatalogEntry,
    val override: WidgetConfigOverride
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstalledWidgetsSheet(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = LocalStudioColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var instances by remember { mutableStateOf<List<InstalledInstanceItem>>(emptyList()) }
    var reloadTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }

    LaunchedEffect(reloadTick) {
        val mgr = AppWidgetManager.getInstance(context)
        val found = mutableListOf<InstalledInstanceItem>()
        WidgetRegistry.catalog.forEach { entry ->
            val ids = runCatching {
                mgr.getAppWidgetIds(ComponentName(context, entry.providerClass))
            }.getOrDefault(IntArray(0))
            ids.forEach { id ->
                found.add(InstalledInstanceItem(id, entry, prefs.getWidgetOverride(id)))
            }
        }
        instances = found
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.bg,
        contentColor = c.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PrismaticSize.screenPadding)
                .padding(bottom = PrismaticSpace.xxl),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            Column {
                Text("Installed Widgets", style = MaterialTheme.typography.headlineSmall, color = c.ink)
                Text(
                    if (instances.isEmpty()) "No active instances detected on your launcher."
                    else "${instances.size} active ${if (instances.size == 1) "instance" else "instances"} on your home screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.sub
                )
            }

            if (instances.isEmpty()) {
                StudioEmptyState(
                    icon = Icons.Rounded.Widgets,
                    title = "No widgets placed yet",
                    subtitle = "Open any widget in the Library to preview and pin it to your home screen.",
                    buttonLabel = "Close",
                    onButtonClick = onDismiss
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                ) {
                    items(instances, key = { it.appWidgetId }) { item ->
                        val overridePreset = item.override.preset
                        val styleLabel = if (overridePreset != null) {
                            "Override: ${overridePreset.toGlassMaterial().label}"
                        } else {
                            "Global style (${glassConfig.glassMaterial.label})"
                        }
                        Surface(
                            shape = RoundedCornerShape(PrismaticRadius.control),
                            color = c.glassFillTop,
                            border = BorderStroke(1.dp, c.glassRimTop.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(PrismaticSpace.md),
                                verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.entry.title} (#${item.appWidgetId})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = c.ink
                                        )
                                        Text(
                                            text = "${item.entry.sizeLabel} · $styleLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.sub
                                        )
                                    }
                                    StudioPrimaryButton(
                                        text = "Edit",
                                        minHeight = PrismaticSize.touchMinimum,
                                        cornerRadius = PrismaticRadius.chip,
                                        contentPadding = PaddingValues(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.xs),
                                        onClick = {
                                            val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.appWidgetId)
                                            }
                                            context.startActivity(intent)
                                        }
                                    )
                                }
                                if (overridePreset != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                                        StudioGhostButton(
                                            text = "Reset to global",
                                            minHeight = PrismaticSize.touchMinimum,
                                            cornerRadius = PrismaticRadius.chip,
                                            contentPadding = PaddingValues(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.xs),
                                            onClick = {
                                                scope.launch {
                                                    prefs.deleteWidgetOverride(item.appWidgetId)
                                                    SyncWorkers.refreshProviders(context, listOf(item.entry.providerClass))
                                                    reloadTick++
                                                    onToast("${item.entry.title} reset to global style")
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        StudioGhostButton(
                                            text = "Use as global",
                                            minHeight = PrismaticSize.touchMinimum,
                                            cornerRadius = PrismaticRadius.chip,
                                            contentPadding = PaddingValues(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.xs),
                                            onClick = {
                                                scope.launch {
                                                    val mat = overridePreset.toGlassMaterial()
                                                    prefs.saveGlassConfig(
                                                        glassConfig.copy(
                                                            preset = overridePreset,
                                                            glassMaterial = mat,
                                                            opacity = mat.defaultOpacity(),
                                                            blurRadiusPx = mat.defaultBlurDp().toFloat()
                                                        )
                                                    )
                                                    SyncWorkers.refreshAllWidgets(context)
                                                    reloadTick++
                                                    onToast("Applied ${mat.label} globally")
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(PrismaticSpace.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                ) {
                    StudioGhostButton(
                        text = "Refresh all",
                        onClick = {
                            SyncWorkers.refreshAllWidgets(context)
                            onToast("Refreshed ${instances.size} placed widgets")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioPrimaryButton(
                        text = "Done",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
