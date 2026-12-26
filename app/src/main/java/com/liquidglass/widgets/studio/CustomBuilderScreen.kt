package com.liquidglass.widgets.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.BlockAlignment
import com.liquidglass.widgets.core.data.BlockLayoutOrientation
import com.liquidglass.widgets.core.data.CustomBlock
import com.liquidglass.widgets.core.data.CustomBlockType
import com.liquidglass.widgets.core.data.CustomBuilderValidator
import com.liquidglass.widgets.core.data.CustomCardTemplateV2
import com.liquidglass.widgets.core.data.CustomWidgetTapAction
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSegmentedControl
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Custom Builder 2.0 (Phase 5): strictly validated declarative block editor
 * with multiple saved templates, H/V layout, alignment, spacing, typography,
 * material override, local Photo Picker images, and safe tap actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomBuilderScreen(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onBack: () -> Unit,
    onPinBuilderWidget: (String) -> Unit,
    onRefreshBuilder: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val c = LocalStudioColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var templates by remember { mutableStateOf(listOf(CustomCardTemplateV2())) }
    var activeIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        templates = prefs.getCustomTemplatesV2().ifEmpty { listOf(CustomCardTemplateV2()) }
    }

    val safeIdx = activeIdx.coerceIn(0, templates.lastIndex)
    val template = templates[safeIdx]

    fun updateActive(next: CustomCardTemplateV2) {
        val list = templates.toMutableList()
        list[safeIdx] = next
        templates = list
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && uri.scheme.equals("content", ignoreCase = true)) {
            com.liquidglass.widgets.core.glass.SafeImageDecoder.tryPersistReadPermission(context, uri)
            updateActive(template.copy(photoUri = uri.toString()))
            onToast("Attached local photo to template")
        }
    }

    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }
    val previewMaterial = template.materialOverride ?: glassConfig.glassMaterial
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

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Custom Builder 2.0",
            subtitle = "Declarative multi-template card editor.",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live optical preview
            item {
                MeshWallpaperSurface(
                    wallpaperKey = activeWall.collectionKey,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    previewWidth = 520,
                    previewHeight = 230
                ) {
                    LiquidGlassSurface(
                        cornerRadius = glassConfig.cornerRadiusDp.dp,
                        opacityPercent = opacityPct,
                        blurDp = blurDp,
                        material = previewMaterial,
                        lightBackdrop = activeWall.isLight,
                        contentPadding = PaddingValues(template.paddingDp.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { ink, subInk ->
                        val hAlign = when (template.alignment) {
                            BlockAlignment.START -> Alignment.Start
                            BlockAlignment.CENTER -> Alignment.CenterHorizontally
                            BlockAlignment.END -> Alignment.End
                        }
                        val renderBlock: @Composable (CustomBlock) -> Unit = { blk ->
                            when (blk.type) {
                                CustomBlockType.TEXT -> Text(
                                    text = blk.text.ifBlank { "Text block" },
                                    fontSize = blk.sizeSp.sp,
                                    fontWeight = if (blk.bold) FontWeight.Bold else FontWeight.Normal,
                                    color = if (blk.sizeSp <= 11) c.mint else ink
                                )
                                CustomBlockType.TIME -> Text("09:41", fontSize = blk.sizeSp.sp, fontWeight = FontWeight.Bold, color = ink)
                                CustomBlockType.DATE -> Text(
                                    LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())),
                                    fontSize = blk.sizeSp.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ink
                                )
                                CustomBlockType.BATTERY -> Text("Battery %", fontSize = blk.sizeSp.sp, color = ink)
                                CustomBlockType.WEATHER -> Text("Cached °", fontSize = blk.sizeSp.sp, color = ink)
                                CustomBlockType.COUNTDOWN -> Text("Days left", fontSize = blk.sizeSp.sp, color = ink)
                                CustomBlockType.ICON -> Text("✦ ${blk.iconKey}", fontSize = blk.sizeSp.sp, color = c.mint)
                                CustomBlockType.IMAGE -> Text(
                                    if (template.photoUri != null) "▣ Photo attached" else "▣ Pick a photo",
                                    fontSize = 12.sp,
                                    color = subInk
                                )
                                CustomBlockType.PROGRESS -> LinearProgressIndicator(
                                    progress = { blk.progressPct / 100f },
                                    color = c.mint,
                                    trackColor = subInk.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (template.orientation == BlockLayoutOrientation.VERTICAL) {
                            Column(
                                horizontalAlignment = hAlign,
                                verticalArrangement = Arrangement.spacedBy(template.spacingDp.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                template.blocks.forEach { renderBlock(it) }
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(template.spacingDp.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                template.blocks.forEach { renderBlock(it) }
                            }
                        }
                    }
                }
            }

            // Saved templates switcher
            item {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Templates (${templates.size})", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        TextButton(
                            enabled = templates.size < CustomBuilderValidator.MAX_TEMPLATES,
                            onClick = {
                                val next = CustomCardTemplateV2(
                                    id = "tpl_${System.currentTimeMillis()}",
                                    name = "Card ${templates.size + 1}"
                                )
                                templates = templates + next
                                activeIdx = templates.lastIndex
                            }
                        ) { Text("+ New") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        templates.forEachIndexed { idx, tpl ->
                            StudioChip(label = tpl.name, selected = idx == safeIdx, onClick = { activeIdx = idx })
                        }
                    }
                    OutlinedTextField(
                        value = template.name,
                        onValueChange = { updateActive(template.copy(name = it.take(32))) },
                        label = { Text("Template name") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(PrismaticRadius.control),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Layout, alignment, spacing, material & tap action
            item {
                StudioCard {
                    Text("Layout & style", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    StudioSegmentedControl(
                        options = BlockLayoutOrientation.entries.map { it.label },
                        selected = template.orientation.label,
                        onSelect = { label ->
                            BlockLayoutOrientation.entries.firstOrNull { it.label == label }?.let {
                                updateActive(template.copy(orientation = it))
                            }
                        }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BlockAlignment.entries.forEach { al ->
                            StudioChip(label = al.label, selected = template.alignment == al, onClick = { updateActive(template.copy(alignment = al)) })
                        }
                    }
                    Text("Padding ${template.paddingDp}dp · Spacing ${template.spacingDp}dp", style = MaterialTheme.typography.labelMedium, color = c.sub)
                    Slider(
                        value = template.paddingDp.toFloat(),
                        onValueChange = { updateActive(template.copy(paddingDp = it.toInt())) },
                        valueRange = 8f..28f,
                        colors = SliderDefaults.colors(thumbColor = c.mint, activeTrackColor = c.mint)
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioChip("Global glass", template.materialOverride == null, { updateActive(template.copy(materialOverride = null)) })
                        GlassMaterial.entries.take(4).forEach { mat ->
                            StudioChip(mat.label, template.materialOverride == mat, { updateActive(template.copy(materialOverride = mat)) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomWidgetTapAction.entries.forEach { act ->
                            StudioChip(act.label, template.tapAction == act, { updateActive(template.copy(tapAction = act)) })
                        }
                    }
                }
            }

            // Declarative blocks list
            item {
                StudioCard {
                    Text("Add block (${template.blocks.size}/${CustomBuilderValidator.MAX_BLOCKS})", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomBlockType.entries.forEach { bt ->
                            StudioChip(
                                label = "+ ${bt.label}",
                                selected = false,
                                onClick = {
                                    if (template.blocks.size >= CustomBuilderValidator.MAX_BLOCKS) {
                                        onToast("Max ${CustomBuilderValidator.MAX_BLOCKS} blocks per card")
                                    } else {
                                        val next = CustomBlock(
                                            id = "b_${System.currentTimeMillis() % 10000}",
                                            type = bt,
                                            text = if (bt == CustomBlockType.TEXT) "Label" else "",
                                            sizeSp = if (bt == CustomBlockType.TIME) 26 else 14
                                        )
                                        updateActive(template.copy(blocks = template.blocks + next))
                                    }
                                }
                            )
                        }
                    }
                    StudioGhostButton(
                        text = if (template.photoUri != null) "Change attached photo" else "Attach photo (Photo Picker)",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            itemsIndexed(template.blocks, key = { _, b -> b.id }) { idx, blk ->
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${idx + 1}. ${blk.type.label}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        if (template.blocks.size > 1) {
                            TextButton(onClick = {
                                updateActive(template.copy(blocks = template.blocks.filterIndexed { i, _ -> i != idx }))
                            }) { Text("Remove") }
                        }
                    }
                    if (blk.type == CustomBlockType.TEXT) {
                        OutlinedTextField(
                            value = blk.text,
                            onValueChange = { txt ->
                                val next = template.blocks.toMutableList()
                                next[idx] = blk.copy(text = txt.take(CustomBuilderValidator.MAX_TEXT_LEN))
                                updateActive(template.copy(blocks = next))
                            },
                            label = { Text("Block text") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(PrismaticRadius.control),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 14, 20, 28).forEach { sp ->
                            StudioChip("${sp}sp", blk.sizeSp == sp, {
                                val next = template.blocks.toMutableList()
                                next[idx] = blk.copy(sizeSp = sp)
                                updateActive(template.copy(blocks = next))
                            })
                        }
                        StudioChip(if (blk.bold) "Bold" else "Regular", blk.bold, {
                            val next = template.blocks.toMutableList()
                            next[idx] = blk.copy(bold = !blk.bold)
                            updateActive(template.copy(blocks = next))
                        })
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StudioPrimaryButton(
                        text = "Save & Refresh",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = {
                            scope.launch {
                                prefs.saveCustomTemplatesV2(templates)
                                onRefreshBuilder()
                                onToast("Saved ${templates.size} Custom Builder 2.0 templates")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioGhostButton(
                        text = "Pin Card",
                        minHeight = PrismaticSize.touchMinimum,
                        onClick = { scope.launch { prefs.saveCustomTemplatesV2(templates); onPinBuilderWidget(template.id) } }
                    )
                }
            }
        }
    }
}
