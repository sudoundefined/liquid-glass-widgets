package com.liquidglass.widgets.studio

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.MeshNode
import com.liquidglass.widgets.core.glass.MeshWallpaperSpec
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Interactive Mesh Wallpaper Studio (Phase 7): draggable mesh gradient anchor nodes,
 * intensity/softness sliders, zero-permission Photo Picker color extraction,
 * bounded off-main-thread rendering, SAF PNG export, and explicit wallpaper application.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallpaperStudioScreen(
    prefs: GlassPreferencesRepository,
    glassConfig: GlassStyleConfig,
    onApplyCoordinatedTheme: (GlassStyleConfig) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val c = LocalStudioColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedSpecs by prefs.customMeshSpecsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var spec by remember {
        mutableStateOf(MeshWallpaperSpec.fromPreset(ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)))
    }
    var selectedNodeIdx by remember { mutableIntStateOf(0) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val colorSwatches = remember {
        listOf(0xFFB8F3DFL, 0xFF72C8FFL, 0xFF2A71C8L, 0xFF7863E4L, 0xFFD5B8F4L, 0xFFD68E78L, 0xFFE4A35CL, 0xFF42BD91L)
    }

    // Debounced off-main-thread preview render
    LaunchedEffect(spec) {
        delay(45)
        previewBmp = withContext(Dispatchers.Default) {
            ProceduralWallpaperGenerator.generateMesh(spec, 360, 620)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val extracted = withContext(Dispatchers.IO) {
                    runCatching {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        val bmp = ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val scale = maxOf(info.size.width, info.size.height) / 320f
                            if (scale > 1f) {
                                decoder.setTargetSize((info.size.width / scale).toInt(), (info.size.height / scale).toInt())
                            }
                        }
                        val colors = MeshWallpaperSpec.extractDominantColors(bmp)
                        bmp.recycle()
                        colors
                    }.getOrNull()
                }
                if (extracted != null && extracted.size >= 3) {
                    spec = spec.copy(
                        nodes = listOf(
                            MeshNode("n1", 0.22f, 0.20f, extracted[0].toLong() and 0xFFFFFFFFL, 0.65f),
                            MeshNode("n2", 0.78f, 0.48f, extracted[1].toLong() and 0xFFFFFFFFL, 0.62f),
                            MeshNode("n3", 0.38f, 0.80f, extracted[2].toLong() and 0xFFFFFFFFL, 0.70f)
                        )
                    ).sanitized()
                    onToast("Extracted 3 colors locally from selected image")
                } else {
                    onToast("Could not decode image")
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val full = ProceduralWallpaperGenerator.generateMesh(spec, 1080, 2400)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            full.compress(Bitmap.CompressFormat.PNG, 95, out)
                        }
                        full.recycle()
                        true
                    }.getOrDefault(false)
                }
                onToast(if (ok) "Exported wallpaper PNG" else "Export failed")
            }
        }
    }

    val safeNodeIdx = selectedNodeIdx.coerceIn(0, spec.nodes.lastIndex)

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = "Wallpaper Studio",
            subtitle = "Drag mesh nodes to craft your backdrop.",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Interactive draggable mesh canvas
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(PrismaticRadius.hero))
                        .border(1.dp, c.edge, RoundedCornerShape(PrismaticRadius.hero))
                        .onSizeChanged { canvasSize = it }
                ) {
                    previewBmp?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Mesh wallpaper preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    spec.nodes.forEachIndexed { idx, node ->
                        val isSel = idx == safeNodeIdx
                        val pxX = (node.xFrac * canvasSize.width).roundToInt() - 36
                        val pxY = (node.yFrac * canvasSize.height).roundToInt() - 36
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(pxX.coerceAtLeast(0), pxY.coerceAtLeast(0)) }
                                .size(PrismaticSize.touchMinimum)
                                .clip(CircleShape)
                                .clickable { selectedNodeIdx = idx }
                                .pointerInput(idx, canvasSize) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        if (canvasSize.width > 1 && canvasSize.height > 1) {
                                            val updated = spec.nodes.toMutableList()
                                            val cur = updated[idx]
                                            updated[idx] = cur.copy(
                                                xFrac = (cur.xFrac + drag.x / canvasSize.width).coerceIn(0.05f, 0.95f),
                                                yFrac = (cur.yFrac + drag.y / canvasSize.height).coerceIn(0.05f, 0.95f)
                                            )
                                            selectedNodeIdx = idx
                                            spec = spec.copy(nodes = updated)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSel) 26.dp else 20.dp)
                                    .clip(CircleShape)
                                    .background(Color(node.colorArgb.toInt()))
                                    .border(if (isSel) 3.dp else 2.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }

            // Node color picker & add/remove
            item {
                StudioCard {
                    Text("Anchor node ${safeNodeIdx + 1} color", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        colorSwatches.forEach { argb ->
                            val isSel = spec.nodes[safeNodeIdx].colorArgb == argb
                            Surface(
                                shape = CircleShape,
                                color = Color(argb.toInt()),
                                border = BorderStroke(if (isSel) 3.dp else 1.dp, if (isSel) c.ink else c.edge),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable {
                                        val updated = spec.nodes.toMutableList()
                                        updated[safeNodeIdx] = updated[safeNodeIdx].copy(colorArgb = argb)
                                        spec = spec.copy(nodes = updated).sanitized()
                                    }
                            ) {}
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StudioGhostButton(
                            text = "+ Add node (${spec.nodes.size}/${MeshWallpaperSpec.MAX_NODES})",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                if (spec.nodes.size >= MeshWallpaperSpec.MAX_NODES) {
                                    onToast("Max ${MeshWallpaperSpec.MAX_NODES} mesh anchor nodes")
                                } else {
                                    val next = MeshNode("n${spec.nodes.size + 1}", 0.50f, 0.50f, 0xFFD5B8F4L, 0.55f)
                                    spec = spec.copy(nodes = spec.nodes + next)
                                    selectedNodeIdx = spec.nodes.lastIndex
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Extract from photo",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Intensity & Softness sliders
            item {
                StudioCard {
                    Text("Intensity ${(spec.intensity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = c.ink)
                    Slider(
                        value = spec.intensity,
                        onValueChange = { spec = spec.copy(intensity = it) },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(thumbColor = c.mint, activeTrackColor = c.mint)
                    )
                    Text("Softness ${(spec.softness * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = c.ink)
                    Slider(
                        value = spec.softness,
                        onValueChange = { spec = spec.copy(softness = it) },
                        valueRange = 0.3f..1f,
                        colors = SliderDefaults.colors(thumbColor = c.mint, activeTrackColor = c.mint)
                    )
                }
            }

            // Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StudioPrimaryButton(
                            text = "Set wallpaper",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val full = ProceduralWallpaperGenerator.generateMesh(spec, 1080, 2400)
                                            WallpaperManager.getInstance(context).setBitmap(full)
                                            full.recycle()
                                            true
                                        }.getOrDefault(false)
                                    }
                                    onToast(if (ok) "Applied custom mesh wallpaper" else "Wallpaper apply failed")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Export PNG",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = { exportLauncher.launch("${spec.id}.png") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StudioGhostButton(
                            text = "Save mesh",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                scope.launch {
                                    val saved = spec.copy(id = "mesh_${System.currentTimeMillis()}").sanitized()
                                    prefs.saveCustomMeshSpecs((listOf(saved) + savedSpecs).take(12))
                                    spec = saved
                                    onToast("Saved custom mesh wallpaper")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StudioGhostButton(
                            text = "Match glass theme",
                            minHeight = PrismaticSize.touchMinimum,
                            onClick = {
                                scope.launch {
                                    val saved = spec.sanitized()
                                    val updatedList = (listOf(saved) + savedSpecs.filterNot { it.id == saved.id }).take(12)
                                    prefs.saveCustomMeshSpecs(updatedList)
                                    spec = saved
                                    val mat = if (saved.isLight) GlassMaterial.PEARL else GlassMaterial.SMOKED
                                    onApplyCoordinatedTheme(
                                        glassConfig.copy(
                                            glassMaterial = mat,
                                            preset = mat.toLegacyPreset(),
                                            accentKey = "Wallpaper auto",
                                            proceduralWallpaperId = null,
                                            wallpaperUri = null,
                                            wallpaperBlurEnabled = true,
                                            customMeshSpecId = saved.id,
                                            customMeshSignature = saved.contentSignature(),
                                            smartContrastEnabled = true
                                        )
                                    )
                                    onToast("Coordinated ${mat.label} theme with mesh")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (savedSpecs.isNotEmpty()) {
                item {
                    StudioCard {
                        Text("Saved meshes (${savedSpecs.size})", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            savedSpecs.forEach { s ->
                                StudioChip(label = s.name, selected = spec.id == s.id, onClick = { spec = s })
                            }
                        }
                    }
                }
            }
        }
    }
}
