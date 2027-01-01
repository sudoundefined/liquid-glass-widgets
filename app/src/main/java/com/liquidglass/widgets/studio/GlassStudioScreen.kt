package com.liquidglass.widgets.studio

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.SavedGlassPreset
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.glass.GlassAccent
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.SurfaceFinish
import com.liquidglass.widgets.studio.components.GlassWeatherWidgetPreview
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.MotionCarouselControls
import com.liquidglass.widgets.studio.components.MotionPolicy
import com.liquidglass.widgets.studio.components.SectionHeaderRow
import com.liquidglass.widgets.studio.components.StudioBannerCard
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioEmptyState
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioIconButton
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSliderRow
import com.liquidglass.widgets.studio.components.StudioSwitchRow
import com.liquidglass.widgets.studio.components.glassFillBrush
import com.liquidglass.widgets.studio.components.glassRimBrush
import com.liquidglass.widgets.studio.components.rememberReducedMotion
import kotlinx.coroutines.launch

enum class StudioEditorTab(val label: String) {
    MATERIAL("Material"),
    OPTICS("Optics"),
    LAYOUT("Layout"),
    BLUR("Blur"),
    PRESETS("Presets")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GlassStudioScreen(
    glassConfig: GlassStyleConfig,
    uiPrefs: StudioUiPrefs,
    savedPresets: List<SavedGlassPreset>,
    activeTab: StudioEditorTab,
    isDirty: Boolean = false,
    onDiscard: () -> Unit = {},
    onSelectTab: (StudioEditorTab) -> Unit,
    onUpdateGlass: (GlassStyleConfig, Boolean) -> Unit,
    onRecordUndo: () -> Unit,
    onUndo: () -> Unit,
    hasRedo: Boolean = false,
    onRedo: () -> Unit = {},
    previousSnapshot: com.liquidglass.widgets.core.data.GlassPresetSnapshot? = null,
    onReset: () -> Unit,
    onApplyAll: () -> Unit,
    onApplyToWidget: () -> Unit,
    onOpenSaveModal: () -> Unit,
    onOpenImportModal: () -> Unit,
    onOpenThemeManager: () -> Unit,
    onApplyPreset: (SavedGlassPreset) -> Unit,
    onRenamePreset: (SavedGlassPreset) -> Unit,
    onDuplicatePreset: (SavedGlassPreset) -> Unit,
    onSharePreset: (SavedGlassPreset) -> Unit,
    onDeletePreset: (SavedGlassPreset) -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = LocalStudioColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion() || uiPrefs.batterySaver
    var showBeforeCompare by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val materials = remember { GlassMaterial.entries }
    val initialMatIdx = remember { materials.indexOf(glassConfig.glassMaterial).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialMatIdx, pageCount = { materials.size })

    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }
    val previewSnap = if (showBeforeCompare && previousSnapshot != null) previousSnapshot else null
    val previewWall = remember(previewSnap?.theme, activeWall.collectionKey) {
        if (previewSnap != null) ProceduralWallpaperGenerator.findByKey(previewSnap.theme) else activeWall
    }
    val opacityPct = (glassConfig.opacity * 100f).toInt().coerceIn(10, 85)
    val blurDp = glassConfig.blurRadiusPx.toInt().coerceIn(0, 40)
    val roundingDp = glassConfig.cornerRadiusDp.toInt().coerceIn(8, 40)
    val latestGlass = androidx.compose.runtime.rememberUpdatedState(glassConfig)
    var programmaticScrollTarget by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(-1) }

    LaunchedEffect(glassConfig.glassMaterial) {
        val targetIdx = materials.indexOf(glassConfig.glassMaterial).coerceAtLeast(0)
        if (pagerState.currentPage != targetIdx) {
            programmaticScrollTarget = targetIdx
            try {
                if (reducedMotion) pagerState.scrollToPage(targetIdx)
                else pagerState.animateScrollToPage(targetIdx)
            } finally {
                if (programmaticScrollTarget == targetIdx) programmaticScrollTarget = -1
            }
        }
    }

    LaunchedEffect(pagerState.settledPage, showBeforeCompare) {
        if (!showBeforeCompare && programmaticScrollTarget == -1) {
            val mat = materials.getOrElse(pagerState.settledPage) { latestGlass.value.glassMaterial }
            if (mat != latestGlass.value.glassMaterial) {
                onRecordUndo()
                onUpdateGlass(
                    latestGlass.value.copy(
                        glassMaterial = mat,
                        preset = mat.toLegacyPreset(),
                        opacity = mat.defaultOpacity(),
                        blurRadiusPx = mat.defaultBlurDp().toFloat()
                    ),
                    false
                )
            }
        }
    }

    fun goToMaterial(index: Int) {
        val safe = index.coerceIn(0, materials.lastIndex)
        scope.launch {
            if (reducedMotion) pagerState.scrollToPage(safe)
            else pagerState.animateScrollToPage(safe)
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && uri.scheme.equals("content", ignoreCase = true)) {
            com.liquidglass.widgets.core.glass.SafeImageDecoder.tryPersistReadPermission(context, uri)
            onRecordUndo()
            onUpdateGlass(
                glassConfig.copy(
                    wallpaperUri = uri.toString(),
                    proceduralWallpaperId = null,
                    customMeshSpecId = null,
                    customMeshSignature = null,
                    wallpaperBlurEnabled = true
                ),
                true
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = com.liquidglass.widgets.core.GlasoraBrand.STUDIO_NAME,
            subtitle = "Fine-tune how your widgets feel.",
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PrismaticSize.screenPadding,
                end = PrismaticSize.screenPadding,
                bottom = PrismaticSpace.md
            ),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)
        ) {
            // Live preview status row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(c.mint)
                        )
                        Text(
                            text = if (previewSnap != null) {
                                "Before · ${previewSnap.material}"
                            } else {
                                "Swipe materials · ${glassConfig.glassMaterial.label}"
                            },
                            fontSize = 12.sp,
                            color = c.sub
                        )
                    }
                    Text("${pagerState.currentPage + 1} / ${materials.size}", fontSize = 12.sp, color = c.sub)
                }
            }

            // Live Glass Hero Preview Carousel (Pool 1649654424) + Before/After compare
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && previewSnap == null) {
                            when (ev.key) {
                                Key.DirectionLeft -> {
                                    goToMaterial(MotionPolicy.prevCarouselIndex(pagerState.currentPage, materials.size))
                                    true
                                }
                                Key.DirectionRight -> {
                                    goToMaterial(MotionPolicy.nextCarouselIndex(pagerState.currentPage, materials.size))
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                ) {
                    MeshWallpaperSurface(
                        wallpaperKey = previewWall.collectionKey,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 14.dp),
                        previewWidth = 540,
                        previewHeight = 250,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                    ) {
                        if (previewSnap != null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                GlassWeatherWidgetPreview(
                                    opacityPercent = previewSnap.opacity,
                                    blurDp = previewSnap.blur,
                                    cornerRadius = previewSnap.rounding.dp,
                                    material = GlassMaterial.fromLabel(previewSnap.material),
                                    lightBackdrop = previewWall.isLight
                                )
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                pageSpacing = 14.dp,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val mat = materials[page]
                                val pageOpacity = if (mat == glassConfig.glassMaterial) opacityPct else (mat.defaultOpacity() * 100f).toInt().coerceIn(10, 85)
                                val pageBlur = if (mat == glassConfig.glassMaterial) blurDp else mat.defaultBlurDp().coerceIn(0, 40)
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    GlassWeatherWidgetPreview(
                                        opacityPercent = pageOpacity,
                                        blurDp = pageBlur,
                                        cornerRadius = roundingDp.dp,
                                        material = mat,
                                        lightBackdrop = previewWall.isLight ||
                                            mat == GlassMaterial.CLEAR ||
                                            mat == GlassMaterial.PEARL
                                    )
                                }
                            }
                        }
                    }

                    if (previewSnap == null) {
                        MotionCarouselControls(
                            currentIndex = pagerState.currentPage,
                            count = materials.size,
                            labels = materials.map { it.label },
                            onSelect = ::goToMaterial,
                            prevContentDescription = "Previous glass material",
                            nextContentDescription = "Next glass material"
                        )
                    }
                }
            }

            // Backdrop preview chips
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Active", "Midnight", "Arctic", "Aurora").forEach { label ->
                        val targetKey = if (label == "Active") uiPrefs.appliedThemeKey else label.lowercase()
                        val selected = if (label == "Active") {
                            activeWall.collectionKey == uiPrefs.appliedThemeKey
                        } else {
                            activeWall.collectionKey == label.lowercase()
                        }
                        StudioChip(
                            label = label,
                            selected = selected,
                            onClick = {
                                onRecordUndo()
                                val wall = ProceduralWallpaperGenerator.findByKey(targetKey)
                                onUpdateGlass(
                                    glassConfig.copy(
                                        proceduralWallpaperId = wall.id,
                                        wallpaperUri = null,
                                        customMeshSpecId = null,
                                        customMeshSignature = null
                                    ),
                                    false
                                )
                            }
                        )
                    }
                    if (previousSnapshot != null) {
                        StudioChip(
                            label = if (showBeforeCompare) "Showing Before" else "Compare",
                            selected = showBeforeCompare,
                            onClick = { showBeforeCompare = !showBeforeCompare }
                        )
                    }
                }
            }

            // Studio action toolbar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                    if (isDirty) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Unsaved draft · live widgets unchanged",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.mint
                            )
                            StudioGhostButton(
                                text = "Discard",
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.control,
                                onClick = onDiscard
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioPrimaryButton(
                            text = if (isDirty) "Apply draft to all" else "Apply to all widgets",
                            minHeight = PrismaticSize.touchMinimum,
                            cornerRadius = PrismaticRadius.control,
                            contentPadding = PaddingValues(horizontal = PrismaticSpace.md, vertical = 10.dp),
                            onClick = onApplyAll,
                            modifier = Modifier.weight(1f)
                        )
                        StudioIconButton(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo",
                            onClick = onUndo
                        )
                        StudioIconButton(
                            icon = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo",
                            enabled = hasRedo,
                            onClick = onRedo
                        )
                        StudioIconButton(
                            icon = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset draft",
                            onClick = onReset
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                    ) {
                        StudioGhostButton(
                            text = "Save preset",
                            leadingIcon = Icons.Rounded.BookmarkAdd,
                            minHeight = PrismaticSize.touchMinimum,
                            cornerRadius = PrismaticRadius.control,
                            onClick = onOpenSaveModal,
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Per widget",
                            leadingIcon = Icons.Rounded.Tune,
                            minHeight = PrismaticSize.touchMinimum,
                            cornerRadius = PrismaticRadius.control,
                            onClick = onApplyToWidget,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Translucent glass 5-tab bar
            item {
                val tabShape = RoundedCornerShape(PrismaticRadius.control)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tabShape)
                        .background(glassFillBrush(c))
                        .border(1.dp, glassRimBrush(c), tabShape)
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = activeTab.ordinal,
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentColor = c.mint,
                        divider = {}
                    ) {
                        StudioEditorTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            Tab(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                text = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) c.mint else c.sub,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Tab content
            when (activeTab) {
                StudioEditorTab.MATERIAL -> {
                    item {
                        StudioCard {
                            Text("Glass material", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GlassMaterial.entries.forEach { mat ->
                                    StudioChip(
                                        label = mat.label,
                                        selected = glassConfig.glassMaterial == mat,
                                        onClick = {
                                            onRecordUndo()
                                            onUpdateGlass(
                                                glassConfig.copy(
                                                    glassMaterial = mat,
                                                    preset = mat.toLegacyPreset(),
                                                    opacity = mat.defaultOpacity(),
                                                    blurRadiusPx = mat.defaultBlurDp().toFloat()
                                                ),
                                                false
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        StudioCard {
                            Text("Surface finish", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SurfaceFinish.entries.forEach { fin ->
                                    StudioChip(
                                        label = fin.label,
                                        selected = glassConfig.finish == fin,
                                        onClick = {
                                            onRecordUndo()
                                            onUpdateGlass(
                                                glassConfig.copy(
                                                    finish = fin,
                                                    specularIntensity = fin.defaultSpecular()
                                                ),
                                                false
                                            )
                                        }
                                    )
                                }
                            }
                            StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                label = "Opacity",
                                valueText = "$opacityPct%",
                                value = opacityPct.toFloat(),
                                valueRange = 10f..85f,
                                onValueChange = { onUpdateGlass(glassConfig.copy(opacity = it / 100f), false) }
                            )
                        }
                    }
                    item {
                        StudioCard {
                            Text("Accent color", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GlassAccent.entries.forEach { acc ->
                                    StudioChip(
                                        label = acc.label,
                                        selected = glassConfig.accentKey == acc.label,
                                        onClick = {
                                            onRecordUndo()
                                            onUpdateGlass(glassConfig.copy(accentKey = acc.label), false)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        val uiMode = androidx.compose.ui.platform.LocalConfiguration.current.uiMode
                        val previewPalette = remember(glassConfig, context, uiMode) {
                            com.liquidglass.widgets.core.glass.GlassPaletteResolver.resolve(context, glassConfig)
                        }
                        val pRatio = previewPalette.contrastRatioPrimary
                        val sRatio = previewPalette.contrastRatioSecondary
                        val aRatio = previewPalette.contrastRatioAccent
                        val ratioStr = if (pRatio != null) {
                            String.format(java.util.Locale.US, "%.1f:1", pRatio)
                        } else {
                            "Unmeasured"
                        }
                        val wcagTag = when {
                            pRatio == null -> "Off"
                            pRatio >= 7.0 -> "Primary est. AAA"
                            pRatio >= 4.5 -> "Primary est. AA"
                            else -> "Low contrast"
                        }
                        StudioCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Smart Contrast", style = MaterialTheme.typography.titleMedium, color = c.ink)
                                Text(
                                    text = "$ratioStr · $wcagTag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pRatio != null && pRatio >= 4.5) c.mint else c.sub
                                )
                            }
                            if (sRatio != null || aRatio != null) {
                                val secTxt = sRatio?.let { String.format(java.util.Locale.US, "Secondary %.1f:1", it) } ?: "Secondary —"
                                val accTxt = aRatio?.let { String.format(java.util.Locale.US, "Accent %.1f:1", it) } ?: "Accent —"
                                Text(
                                    text = "$secTxt · $accTxt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.sub
                                )
                            }
                            if (pRatio != null) {
                                Text(
                                    text = "Estimated from theme colors. Photos, custom meshes and rendered pixels may differ.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.sub
                                )
                            }
                            StudioSwitchRow(
                                title = "Readability protection",
                                subtitle = "Adds adaptive scrim & ink selection for legibility.",
                                checked = glassConfig.smartContrastEnabled,
                                onCheckedChange = {
                                    onRecordUndo()
                                    onUpdateGlass(glassConfig.copy(smartContrastEnabled = it), false)
                                }
                            )
                            StudioSwitchRow(
                                title = "High-contrast glass",
                                subtitle = "Targets WCAG AAA (7:1) scrim strength.",
                                checked = glassConfig.highContrastGlass,
                                onCheckedChange = {
                                    onRecordUndo()
                                    onUpdateGlass(glassConfig.copy(highContrastGlass = it, smartContrastEnabled = it || glassConfig.smartContrastEnabled), false)
                                }
                            )
                            StudioSwitchRow(
                                title = "Auto day / night",
                                subtitle = "Clear during the day, smoked at night.",
                                checked = glassConfig.autoDayNight,
                                onCheckedChange = {
                                    onRecordUndo()
                                    onUpdateGlass(glassConfig.copy(autoDayNight = it), false)
                                }
                            )
                            Text("Curated optical presets", style = MaterialTheme.typography.labelLarge, color = c.sub)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "Airy Clear" to glassConfig.copy(glassMaterial = GlassMaterial.CLEAR, preset = GlassMaterial.CLEAR.toLegacyPreset(), opacity = 0.18f, blurRadiusPx = 10f, highContrastGlass = false),
                                    "Balanced Frost" to glassConfig.copy(glassMaterial = GlassMaterial.FROSTED, preset = GlassMaterial.FROSTED.toLegacyPreset(), opacity = 0.44f, blurRadiusPx = 28f, highContrastGlass = false),
                                    "Deep Obsidian" to glassConfig.copy(glassMaterial = GlassMaterial.OBSIDIAN, preset = GlassMaterial.OBSIDIAN.toLegacyPreset(), opacity = 0.80f, blurRadiusPx = 16f, highContrastGlass = false),
                                    "High Contrast" to glassConfig.copy(glassMaterial = GlassMaterial.SMOKED, preset = GlassMaterial.SMOKED.toLegacyPreset(), opacity = 0.72f, blurRadiusPx = 22f, smartContrastEnabled = true, highContrastGlass = true)
                                ).forEach { (label, presetCfg) ->
                                    StudioChip(
                                        label = label,
                                        selected = false,
                                        onClick = {
                                            onRecordUndo()
                                            onUpdateGlass(presetCfg, false)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                StudioEditorTab.OPTICS -> {
                    item {
                        StudioCard {
                            Text("Optics", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                label = "Opacity",
                                valueText = "$opacityPct%",
                                value = opacityPct.toFloat(),
                                valueRange = 10f..85f,
                                onValueChange = { onUpdateGlass(glassConfig.copy(opacity = it / 100f), false) }
                            )
                            StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                label = "Specular rim",
                                valueText = "${(glassConfig.specularIntensity * 100).toInt()}%",
                                value = glassConfig.specularIntensity,
                                valueRange = 0f..1f,
                                onValueChange = { onUpdateGlass(glassConfig.copy(specularIntensity = it), false) }
                            )
                            StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                label = "Tint strength",
                                valueText = "${(glassConfig.tintStrength * 100).toInt()}%",
                                value = glassConfig.tintStrength,
                                valueRange = 0f..0.55f,
                                onValueChange = { onUpdateGlass(glassConfig.copy(tintStrength = it), false) }
                            )
                            StudioSwitchRow(
                                title = "Micro-grain texture",
                                subtitle = "Subtle frosted noise for tactile depth.",
                                checked = glassConfig.grainEnabled,
                                onCheckedChange = { onRecordUndo(); onUpdateGlass(glassConfig.copy(grainEnabled = it), false) }
                            )
                        }
                    }
                }

                StudioEditorTab.LAYOUT -> {
                    item {
                        StudioCard {
                            Text("Corner shape", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                label = "Corner radius",
                                valueText = "${roundingDp}dp",
                                value = roundingDp.toFloat(),
                                valueRange = 8f..40f,
                                onValueChange = { onUpdateGlass(glassConfig.copy(cornerRadiusDp = it), false) }
                            )
                        }
                    }
                }

                StudioEditorTab.BLUR -> {
                    item {
                        StudioCard {
                            Text("Wallpaper diffusion", style = MaterialTheme.typography.titleMedium, color = c.ink)
                            StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                label = "Blur radius",
                                valueText = "${blurDp}dp",
                                value = blurDp.toFloat(),
                                valueRange = 0f..40f,
                                onValueChange = { onUpdateGlass(glassConfig.copy(blurRadiusPx = it), false) }
                            )
                            StudioSwitchRow(
                                title = "Enable wallpaper blur",
                                subtitle = "Uses the Photo Picker — zero storage permission needed.",
                                checked = glassConfig.wallpaperBlurEnabled,
                                onCheckedChange = { onRecordUndo(); onUpdateGlass(glassConfig.copy(wallpaperBlurEnabled = it), false) }
                            )
                            StudioGhostButton(
                                text = "Pick wallpaper via Photo Picker",
                                onClick = {
                                    wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (glassConfig.wallpaperBlurEnabled) {
                                val rect = glassConfig.cropRect
                                StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                    label = "Slot vertical position",
                                    valueText = "${(rect.top * 100).toInt()}%",
                                    value = rect.top,
                                    valueRange = 0f..0.78f,
                                    onValueChange = {
                                        onUpdateGlass(glassConfig.copy(cropRect = rect.copy(top = it).clamped()), false)
                                    }
                                )
                                StudioSliderRow(
                                onChangeStarted = onRecordUndo,
                                    label = "Slot horizontal position",
                                    valueText = "${(rect.left * 100).toInt()}%",
                                    value = rect.left,
                                    valueRange = 0f..0.50f,
                                    onValueChange = {
                                        onUpdateGlass(glassConfig.copy(cropRect = rect.copy(left = it).clamped()), false)
                                    }
                                )
                            }
                        }
                    }
                }

                StudioEditorTab.PRESETS -> {
                    item {
                        StudioBannerCard(
                            icon = Icons.Rounded.Layers,
                            title = com.liquidglass.widgets.core.GlasoraBrand.THEMES_NAME,
                            subtitle = "Save, import and organize your glass looks.",
                            buttonLabel = "All themes",
                            onButtonClick = onOpenThemeManager
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioPrimaryButton(
                                text = "Save current",
                                leadingIcon = Icons.Rounded.BookmarkAdd,
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.control,
                                onClick = onOpenSaveModal,
                                modifier = Modifier.weight(1f)
                            )
                            StudioGhostButton(
                                text = "Import code",
                                minHeight = PrismaticSize.touchMinimum,
                                cornerRadius = PrismaticRadius.control,
                                onClick = onOpenImportModal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        SectionHeaderRow(
                            title = "My presets",
                            trailing = "${savedPresets.size} saved"
                        )
                    }
                    if (savedPresets.isEmpty()) {
                        item {
                            StudioEmptyState(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "No saved presets yet",
                                subtitle = "Save the current glass settings to revisit your favorite look in one tap.",
                                buttonLabel = "+ Save current",
                                onButtonClick = onOpenSaveModal
                            )
                        }
                    } else {
                        items(savedPresets, key = { it.id }) { preset ->
                            PresetCard(
                                preset = preset,
                                onApply = { onApplyPreset(preset) },
                                onRename = { onRenamePreset(preset) },
                                onDuplicate = { onDuplicatePreset(preset) },
                                onShare = { onSharePreset(preset) },
                                onDelete = { onDeletePreset(preset) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PresetCard(
    preset: SavedGlassPreset,
    onApply: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val wall = remember(preset.state.theme) { ProceduralWallpaperGenerator.findByKey(preset.state.theme) }

    Surface(
        shape = RoundedCornerShape(PrismaticRadius.card),
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PrismaticRadius.card))
            .background(glassFillBrush(c))
            .border(1.dp, glassRimBrush(c), RoundedCornerShape(PrismaticRadius.card))
    ) {
        Column(
            modifier = Modifier.padding(PrismaticSpace.md),
            verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
        ) {
            MeshWallpaperSurface(
                wallpaperKey = wall.collectionKey,
                cornerRadius = PrismaticRadius.control,
                contentPadding = PaddingValues(PrismaticSpace.sm),
                previewWidth = 420,
                previewHeight = 140,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LiquidGlassSurface(
                        cornerRadius = 10.dp,
                        opacityPercent = preset.state.opacity,
                        blurDp = preset.state.blur,
                        lightBackdrop = wall.isLight,
                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 7.dp)
                    ) { ink, _ ->
                        Text("09:41", fontSize = 20.sp, fontWeight = FontWeight.Normal, color = ink)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(preset.name, style = MaterialTheme.typography.titleMedium, color = c.ink, fontSize = 14.sp)
                    Text(
                        "${preset.state.material} · ${preset.state.opacity}% opacity",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.sub
                    )
                }
                StudioChip(label = "Apply", selected = false, onClick = onApply)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PresetActionLink("Rename", onRename)
                PresetActionLink("Duplicate", onDuplicate)
                PresetActionLink("Share code", onShare)
                PresetActionLink("Delete", onDelete)
            }
        }
    }
}

@Composable
private fun PresetActionLink(label: String, onClick: () -> Unit) {
    val c = LocalStudioColors.current
    Text(
        text = label,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = c.sub,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    )
}
