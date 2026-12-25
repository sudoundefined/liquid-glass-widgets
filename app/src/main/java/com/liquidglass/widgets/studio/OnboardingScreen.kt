package com.liquidglass.widgets.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.data.AppAppearance
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.GlassBatteryRingPreview
import com.liquidglass.widgets.studio.components.GlassClockWidgetPreview
import com.liquidglass.widgets.studio.components.GlassMediaWidgetPreview
import com.liquidglass.widgets.studio.components.GlassWeatherWidgetPreview
import com.liquidglass.widgets.studio.components.LiquidGlassSurface
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.MotionPolicy
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSegmentedControl
import com.liquidglass.widgets.studio.components.StudioSliderRow
import com.liquidglass.widgets.studio.components.StudioSwitchRow
import com.liquidglass.widgets.studio.components.rememberReducedMotion

import com.liquidglass.widgets.core.data.WidgetRegistry

@Composable
fun OnboardingScreen(
    glassConfig: GlassStyleConfig,
    uiPrefs: StudioUiPrefs,
    onUpdateGlass: (GlassStyleConfig) -> Unit,
    onUpdatePrefs: (StudioUiPrefs) -> Unit,
    onFinish: () -> Unit,
    onPinFirstWidget: (Class<*>, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    var fullTour by remember { mutableIntStateOf(0) } // 0 = 3-step quick start, 1 = optional 7-step tour
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = if (fullTour == 1) 7 else 3
    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        // Step header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (fullTour == 1) "Tour · ${step + 1} of 7" else "Quick setup · ${step + 1} of 3",
                style = MaterialTheme.typography.bodySmall,
                color = c.sub
            )
            Text(
                text = if (step == totalSteps - 1) "Complete" else "Skip setup",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.mint,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onFinish)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            )
        }

        // Segmented progress indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (i in 0 until totalSteps) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (i <= step) c.mint else c.edge)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Main onboarding content
        val reducedMotion = rememberReducedMotion()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = fullTour * 10 + step,
                transitionSpec = {
                    if (reducedMotion || uiPrefs.batterySaver) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        fadeIn(tween(MotionPolicy.STANDARD_CROSSFADE_MS)) togetherWith fadeOut(tween(140))
                    }
                },
                label = "onboardingStep"
            ) { stateKey ->
                val isTour = stateKey >= 10
                val currentStep = stateKey % 10
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    if (!isTour) {
                        when (currentStep) {
                            0 -> {
                                GlassMaterialsStep(
                                    wallKey = activeWall.collectionKey,
                                    lightBackdrop = activeWall.isLight,
                                    glassConfig = glassConfig,
                                    onUpdateGlass = onUpdateGlass
                                )
                                StudioGhostButton(
                                    text = "Explore Glasora (7-step tour)",
                                    onClick = {
                                        fullTour = 1
                                        step = 0
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            1 -> QuickFirstWidgetStep(
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                onPinWidget = onPinFirstWidget
                            )
                            2 -> ReadyStep(
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                uiPrefs = uiPrefs
                            )
                        }
                    } else {
                        when (currentStep) {
                            0 -> WelcomeStep(
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                glassConfig = glassConfig
                            )
                            1 -> WidgetCollectionStep(
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight
                            )
                            2 -> GlassMaterialsStep(
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                glassConfig = glassConfig,
                                onUpdateGlass = onUpdateGlass
                            )
                            3 -> ThemesPaletteStep(
                                selectedKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                onSelectTheme = { key ->
                                    val preset = ProceduralWallpaperGenerator.findByKey(key)
                                    onUpdateGlass(glassConfig.copy(proceduralWallpaperId = preset.id, wallpaperUri = null))
                                    onUpdatePrefs(uiPrefs.copy(appliedThemeKey = preset.collectionKey))
                                }
                            )
                            4 -> AppearanceStep(
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                uiPrefs = uiPrefs,
                                onUpdatePrefs = onUpdatePrefs
                            )
                            5 -> PrivacyStep()
                            6 -> ReadyStep(
                                wallKey = activeWall.collectionKey,
                                lightBackdrop = activeWall.isLight,
                                uiPrefs = uiPrefs
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }

        // Bottom footer CTA bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0 || fullTour == 1) {
                StudioGhostButton(
                    text = "←",
                    minHeight = 48.dp,
                    cornerRadius = 20.dp,
                    onClick = {
                        if (step > 0) step -= 1
                        else fullTour = 0
                    },
                    modifier = Modifier.width(56.dp)
                )
            }
            StudioPrimaryButton(
                text = when {
                    step == totalSteps - 1 -> "Open dashboard →"
                    step == 0 && fullTour == 0 -> "Pick first widget →"
                    else -> "Continue →"
                },
                minHeight = 48.dp,
                cornerRadius = 20.dp,
                onClick = {
                    if (step < totalSteps - 1) step += 1 else onFinish()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickFirstWidgetStep(
    wallKey: String,
    lightBackdrop: Boolean,
    onPinWidget: (Class<*>, String) -> Unit
) {
    val c = LocalStudioColors.current
    val starterIds = listOf("digital_pill", "analog_clock", "current_weather")
    val starters = remember { starterIds.mapNotNull { WidgetRegistry.resolveByIdOrAlias(it) } }
    Text(
        text = "Place your first widget",
        style = MaterialTheme.typography.headlineSmall,
        color = c.ink
    )
    Text(
        text = "Tap Add to open the launcher placement prompt, or long-press your home screen anytime. No permissions required for clocks.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        previewWidth = 520,
        previewHeight = 200
    ) {
        GlassClockWidgetPreview(lightBackdrop = lightBackdrop)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        starters.forEach { entry ->
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text("${entry.sizeLabel} · ${entry.permissionNote}", style = MaterialTheme.typography.bodySmall, color = c.sub)
                    }
                    StudioPrimaryButton(
                        text = "+ Add",
                        minHeight = 36.dp,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        onClick = { onPinWidget(entry.providerClass, entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroWidgetCluster(
    wallKey: String,
    lightBackdrop: Boolean,
    includeMedia: Boolean = false,
    opacityPercent: Int = 28,
    blurDp: Int = 26,
    material: GlassMaterial = GlassMaterial.ADAPTIVE
) {
    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
        previewWidth = 540,
        previewHeight = 420
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassWeatherWidgetPreview(
                opacityPercent = opacityPercent,
                blurDp = blurDp,
                material = material,
                lightBackdrop = lightBackdrop
            )
            if (includeMedia) {
                GlassMediaWidgetPreview(lightBackdrop = lightBackdrop)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassClockWidgetPreview(
                    opacityPercent = opacityPercent,
                    blurDp = blurDp,
                    material = material,
                    lightBackdrop = lightBackdrop,
                    modifier = Modifier.weight(1f)
                )
                GlassBatteryRingPreview(
                    opacityPercent = opacityPercent,
                    blurDp = blurDp,
                    material = material,
                    lightBackdrop = lightBackdrop,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(wallKey: String, lightBackdrop: Boolean, glassConfig: GlassStyleConfig) {
    val c = LocalStudioColors.current
    HeroWidgetCluster(
        wallKey = wallKey,
        lightBackdrop = lightBackdrop,
        opacityPercent = (glassConfig.opacity * 100f).toInt(),
        blurDp = glassConfig.blurRadiusPx.toInt(),
        material = glassConfig.glassMaterial
    )
    Text("Your home screen,\nin a new light.", style = MaterialTheme.typography.displayLarge, color = c.ink)
    Text(
        "Meet Glasora. Your screen, in a new light — privacy-first glass widgets for Android.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.mint, modifier = Modifier.size(16.dp))
        Text("Made for your wallpaper, your style, your day.", fontSize = 12.sp, color = c.sub)
    }
}

@Composable
private fun WidgetCollectionStep(wallKey: String, lightBackdrop: Boolean) {
    val c = LocalStudioColors.current
    Text("Everything at\na glance.", style = MaterialTheme.typography.displayLarge, color = c.ink)
    Text("Useful widgets that look as good as they feel.", style = MaterialTheme.typography.bodyMedium, color = c.sub)
    HeroWidgetCluster(wallKey = wallKey, lightBackdrop = lightBackdrop, includeMedia = true)
    Text(
        "Clocks, weather, air quality, media, battery, calculator and more.",
        fontSize = 12.sp,
        color = c.sub
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassMaterialsStep(
    wallKey: String,
    lightBackdrop: Boolean,
    glassConfig: GlassStyleConfig,
    onUpdateGlass: (GlassStyleConfig) -> Unit
) {
    val c = LocalStudioColors.current
    val opacityPct = (glassConfig.opacity * 100f).toInt().coerceIn(10, 85)

    Text("Make the glass\nyour own.", style = MaterialTheme.typography.displayLarge, color = c.ink)
    Text(
        "Shape the way light, color and depth interact with your wallpaper.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
        previewWidth = 540,
        previewHeight = 240
    ) {
        GlassClockWidgetPreview(
            opacityPercent = opacityPct,
            blurDp = glassConfig.blurRadiusPx.toInt(),
            cornerRadius = glassConfig.cornerRadiusDp.dp,
            material = glassConfig.glassMaterial,
            lightBackdrop = lightBackdrop
        )
    }
    StudioCard {
        Text("Glass material", style = MaterialTheme.typography.titleMedium, color = c.ink)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(GlassMaterial.ADAPTIVE, GlassMaterial.CLEAR, GlassMaterial.FROSTED, GlassMaterial.SMOKED).forEach { mat ->
                StudioChip(
                    label = mat.label,
                    selected = glassConfig.glassMaterial == mat,
                    onClick = { onUpdateGlass(glassConfig.copy(glassMaterial = mat, preset = mat.toLegacyPreset())) }
                )
            }
        }
        StudioSliderRow(
            label = "Opacity",
            valueText = "$opacityPct%",
            value = opacityPct.toFloat(),
            valueRange = 10f..85f,
            onValueChange = { onUpdateGlass(glassConfig.copy(opacity = it / 100f)) }
        )
    }
}

@Composable
private fun ThemesPaletteStep(
    selectedKey: String,
    lightBackdrop: Boolean,
    onSelectTheme: (String) -> Unit
) {
    val c = LocalStudioColors.current
    Text("Find your\nperfect palette.", style = MaterialTheme.typography.displayLarge, color = c.ink)
    Text(
        "Choose a curated look or let your wallpaper inspire your widgets.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    HeroWidgetCluster(wallKey = selectedKey, lightBackdrop = lightBackdrop)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("midnight" to "Midnight", "aurora" to "Aurora", "sunset" to "Dusk").forEach { (key, label) ->
            val isActive = selectedKey == key || (key == "sunset" && selectedKey == "dusk")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectTheme(key) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .border(
                            width = if (isActive) 2.dp else 0.dp,
                            color = if (isActive) c.mint else Color.Transparent,
                            shape = RoundedCornerShape(15.dp)
                        )
                ) {
                    MeshWallpaperSurface(
                        wallpaperKey = key,
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(10.dp),
                        previewWidth = 220,
                        previewHeight = 200,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LiquidGlassSurface(
                                cornerRadius = 13.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { ink, _ ->
                                Text("09:41", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ink)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            }
        }
    }
    Text("Material You adapts your accent colors.", fontSize = 12.sp, color = c.sub)
}

@Composable
private fun AppearanceStep(
    wallKey: String,
    lightBackdrop: Boolean,
    uiPrefs: StudioUiPrefs,
    onUpdatePrefs: (StudioUiPrefs) -> Unit
) {
    val c = LocalStudioColors.current
    Text("Looks good.\nFeels like you.", style = MaterialTheme.typography.displayLarge, color = c.ink)
    Text("Choose how Glasora looks on your device.", style = MaterialTheme.typography.bodyMedium, color = c.sub)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AppAppearance.entries.forEach { mode ->
            val selected = uiPrefs.appearance == mode
            Surface(
                onClick = { onUpdatePrefs(uiPrefs.copy(appearance = mode)) },
                shape = RoundedCornerShape(13.dp),
                color = c.surface,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c.mint else c.edge),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when (mode) {
                                    AppAppearance.DARK -> Brush.linearGradient(listOf(Color(0xFF202635), Color(0xFF202635)))
                                    AppAppearance.LIGHT -> Brush.linearGradient(listOf(Color(0xFFE4E9F0), Color(0xFFE4E9F0)))
                                    AppAppearance.SYSTEM -> Brush.horizontalGradient(
                                        0f to Color(0xFFE4E9F0),
                                        0.5f to Color(0xFFE4E9F0),
                                        0.501f to Color(0xFF202635),
                                        1f to Color(0xFF202635)
                                    )
                                }
                            )
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x8C8EC6B8))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x8C8EC6B8))
                            )
                        }
                    }
                    Text(
                        text = if (selected) "${mode.label} ✓" else mode.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = c.ink
                    )
                }
            }
        }
    }

    StudioSegmentedControl(
        options = AppAppearance.entries.map { it.label },
        selected = uiPrefs.appearance.label,
        onSelect = { label ->
            val picked = AppAppearance.entries.firstOrNull { it.label == label } ?: AppAppearance.SYSTEM
            onUpdatePrefs(uiPrefs.copy(appearance = picked))
        }
    )

    StudioCard {
        StudioSwitchRow(
            title = "Dynamic color",
            subtitle = "Match your wallpaper colors.",
            checked = uiPrefs.dynamicColor,
            onCheckedChange = { onUpdatePrefs(uiPrefs.copy(dynamicColor = it)) }
        )
    }

    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
        previewWidth = 540,
        previewHeight = 200
    ) {
        GlassClockWidgetPreview(lightBackdrop = lightBackdrop)
    }
}

@Composable
private fun PrivacyStep() {
    val c = LocalStudioColors.current
    Text("Private\nby design.", style = MaterialTheme.typography.displayLarge, color = c.ink)
    Text(
        "Start without granting any permissions. Optional access is requested only when needed.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(138.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0x3D67C6B4), c.surface),
                    radius = 380f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = c.mint, modifier = Modifier.size(64.dp))
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.mint, modifier = Modifier.size(30.dp))
        }
    }

    Column {
        PrivacyPointRow(Icons.Rounded.VisibilityOff, "No ads or trackers", "No analytics or advertising tracking.")
        PrivacyPointRow(Icons.Rounded.Lock, "Secure sync", "Weather and currency use HTTPS.")
        PrivacyPointRow(Icons.Rounded.Tune, "You stay in control", "Location, Bluetooth and steps are optional.")
    }
}

@Composable
private fun PrivacyPointRow(icon: ImageVector, title: String, subtitle: String) {
    val c = LocalStudioColors.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = c.mint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.sub)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.edge))
    }
}

@Composable
private fun ReadyStep(wallKey: String, lightBackdrop: Boolean, uiPrefs: StudioUiPrefs) {
    val c = LocalStudioColors.current
    HeroWidgetCluster(wallKey = wallKey, lightBackdrop = lightBackdrop)
    Text("You’re ready\nto make it yours.", style = MaterialTheme.typography.displayLarge, color = c.ink)
    Text(
        "Explore your widgets, design your glass in Studio, and personalize your home screen.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    Text(
        text = "✓ ${uiPrefs.appearance.label} appearance · Dynamic color ${if (uiPrefs.dynamicColor) "on" else "off"}",
        fontSize = 12.sp,
        color = c.sub
    )
}
