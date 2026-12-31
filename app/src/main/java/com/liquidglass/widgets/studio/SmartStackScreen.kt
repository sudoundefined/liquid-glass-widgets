package com.liquidglass.widgets.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.SmartStackConfig
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.widgets.smart.SmartStackWidget
import kotlinx.coroutines.launch

@Composable
fun SmartStackScreen(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onBack: () -> Unit,
    onPinStack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = LocalStudioColors.current
    val stack by prefs.smartStackFlow.collectAsStateWithLifecycle(initialValue = SmartStackConfig())
    val activeWall = ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    val enabledSlides = stack.slides.ifEmpty { listOf("WEATHER", "CLOCK") }
    val activeIdx = Math.floorMod(stack.activeIndex, enabledSlides.size)
    val activeSlide = enabledSlides[activeIdx]

    fun persist(next: SmartStackConfig) {
        scope.launch {
            prefs.saveSmartStackConfig(next)
            SyncWorkers.refreshProviders(context, listOf(SmartStackWidget::class.java))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = com.liquidglass.widgets.core.GlasoraBrand.STACK_NAME,
            subtitle = "Order & cycle rotating glass slides.",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = PrismaticSize.screenPadding, end = PrismaticSize.screenPadding, bottom = PrismaticSpace.xxl),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            // Live stack preview
            item {
                StudioCard {
                    MeshWallpaperSurface(
                        wallpaperKey = activeWall.collectionKey,
                        cornerRadius = PrismaticRadius.widgetPreview,
                        contentPadding = PaddingValues(PrismaticSpace.lg),
                        previewWidth = 480,
                        previewHeight = 220,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LiquidGlassSurface(
                            cornerRadius = glassConfig.cornerRadiusDp.dp,
                            opacityPercent = (glassConfig.opacity * 100f).toInt().coerceIn(10, 85),
                            blurDp = glassConfig.blurRadiusPx.toInt().coerceIn(0, 40),
                            material = glassConfig.glassMaterial,
                            lightBackdrop = activeWall.isLight,
                            contentPadding = PaddingValues(PrismaticSpace.lg),
                            modifier = Modifier.fillMaxWidth()
                        ) { primaryInk, secondaryInk ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("GLASCEND STACK · ${activeIdx + 1}/${enabledSlides.size}", style = MaterialTheme.typography.labelLarge, color = secondaryInk)
                                Text(activeSlide.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.headlineSmall, color = primaryInk)
                                Text(enabledSlides.indices.joinToString(" ") { if (it == activeIdx) "●" else "○" }, style = MaterialTheme.typography.bodySmall, color = secondaryInk)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                    ) {
                        StudioGhostButton(
                            text = "‹ Prev",
                            onClick = { persist(stack.copy(activeIndex = activeIdx - 1)) },
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Next ›",
                            onClick = { persist(stack.copy(activeIndex = activeIdx + 1)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Reorder enabled slides
            item {
                Text("Slide order", style = MaterialTheme.typography.titleMedium, color = c.ink)
            }
            itemsIndexed(enabledSlides) { index, slide ->
                Surface(
                    shape = RoundedCornerShape(PrismaticRadius.control),
                    color = c.glassFillTop,
                    border = BorderStroke(1.dp, c.glassRimTop.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PrismaticSpace.md, vertical = PrismaticSpace.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}. ${slide.lowercase().replaceFirstChar { it.uppercase() }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.ink,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                val next = enabledSlides.toMutableList()
                                val tmp = next[index - 1]
                                next[index - 1] = next[index]
                                next[index] = tmp
                                persist(stack.copy(slides = next))
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $slide up", tint = if (index > 0) c.ink else c.sub)
                        }
                        IconButton(
                            enabled = index < enabledSlides.lastIndex,
                            onClick = {
                                val next = enabledSlides.toMutableList()
                                val tmp = next[index + 1]
                                next[index + 1] = next[index]
                                next[index] = tmp
                                persist(stack.copy(slides = next))
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $slide down", tint = if (index < enabledSlides.lastIndex) c.ink else c.sub)
                        }
                    }
                }
            }

            // Enable/disable slides
            item {
                Spacer(Modifier.height(PrismaticSpace.xs))
                StudioCard {
                    Text("Included slides", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    SmartStackConfig.ALL_SLIDES.forEach { slide ->
                        val checked = slide in enabledSlides
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(slide.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                            Switch(
                                checked = checked,
                                onCheckedChange = { enable ->
                                    val next = if (enable) {
                                        if (slide in enabledSlides) enabledSlides else enabledSlides + slide
                                    } else {
                                        if (enabledSlides.size <= 1) {
                                            onToast("Keep at least 1 slide enabled")
                                            enabledSlides
                                        } else {
                                            enabledSlides - slide
                                        }
                                    }
                                    persist(stack.copy(slides = next))
                                }
                            )
                        }
                    }
                }
            }

            item {
                StudioPrimaryButton(
                    text = "Pin Glascend Stack to home screen",
                    onClick = onPinStack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
