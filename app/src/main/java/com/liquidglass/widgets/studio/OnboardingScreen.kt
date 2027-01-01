package com.liquidglass.widgets.studio

import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.OnboardingChoices
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.MotionPolicy
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSliderRow
import com.liquidglass.widgets.studio.components.WidgetLibraryMiniPreview
import com.liquidglass.widgets.studio.components.glassFillBrush
import com.liquidglass.widgets.studio.components.glassRimBrush
import com.liquidglass.widgets.studio.components.rememberReducedMotion
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    glassConfig: GlassStyleConfig,
    uiPrefs: StudioUiPrefs,
    prefs: GlassPreferencesRepository,
    onChoices: (OnboardingChoices) -> Unit,
    onFinish: () -> Unit,
    onPinFirstWidget: (Class<*>, String) -> Unit,
    modifier: Modifier = Modifier,
    onMessage: (String) -> Unit = {},
    feedback: @Composable () -> Unit = {}
) {
    val c = LocalStudioColors.current
    val totalSteps = 4
    var step by rememberSaveable { mutableIntStateOf(0) }
    // Permission rows announce their own state. Keep transient feedback off the navigation controls.
    val access = rememberAccessControls(prefs, onMessage, showDenialMessage = false)
    val largeType = LocalDensity.current.fontScale >= 1.3f
    fun back() { if (step > 0) step-- }
    BackHandler(enabled = step > 0) { back() }
    val activeWall = remember(glassConfig.proceduralWallpaperId) {
        ProceduralWallpaperGenerator.findByKey(glassConfig.proceduralWallpaperId)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Step header aligned to 20dp grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PrismaticSize.screenPadding, vertical = PrismaticSpace.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quick setup · ${step + 1} of $totalSteps",
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    },
                style = MaterialTheme.typography.labelMedium,
                color = c.sub
            )
            if (step < totalSteps - 1) Box(
                modifier = Modifier
                    .heightIn(min = PrismaticSize.touchMinimum)
                    .clip(RoundedCornerShape(PrismaticRadius.pill))
                    .clickable(role = Role.Button, onClick = onFinish)
                    .padding(horizontal = PrismaticSpace.md),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip setup",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.mint
                )
            }
        }

        // Segmented glass progress indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PrismaticSize.screenPadding, vertical = PrismaticSpace.xs),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0 until totalSteps) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(PrismaticRadius.pill))
                        .background(if (i <= step) c.mint else c.glassRimTop.copy(alpha = 0.25f))
                )
            }
        }

        Spacer(Modifier.height(PrismaticSpace.sm))

        // Main onboarding content
        val reducedMotion = rememberReducedMotion()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reducedMotion || uiPrefs.batterySaver) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        fadeIn(tween(MotionPolicy.STANDARD_CROSSFADE_MS)) togetherWith fadeOut(tween(140))
                    }
                },
                label = "onboardingStep"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = PrismaticSize.screenPadding, vertical = PrismaticSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(PrismaticSpace.lg)
                ) {
                    when (currentStep) {
                        0 -> GlassMaterialsStep(
                            wallKey = activeWall.collectionKey,
                            glassConfig = glassConfig,
                            onUpdateGlass = onChoices
                        )
                        1 -> PermissionsStep(controls = access)
                        2 -> QuickFirstWidgetStep(glassConfig, activeWall.collectionKey, onPinFirstWidget)
                        3 -> ReadyStep(glassConfig, activeWall.collectionKey, uiPrefs)
                    }
                    Spacer(Modifier.height(PrismaticSpace.md))
                }
            }
        }

        feedback()

        // Translucent glass footer bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassFillBrush(c, elevated = true))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(c.glassDivider)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PrismaticSize.screenPadding, vertical = PrismaticSpace.md),
                horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    StudioGhostButton(
                        text = "Back",
                        minHeight = PrismaticSize.buttonHeight,
                        cornerRadius = PrismaticRadius.pill,
                        leadingIcon = if (largeType) null else Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = { back() },
                        contentPadding = PaddingValues(horizontal = if (largeType) PrismaticSpace.sm else PrismaticSpace.lg),
                        modifier = Modifier.widthIn(min = if (largeType) 64.dp else 96.dp)
                    )
                }
                StudioPrimaryButton(
                    text = when (step) {
                        0 -> "Set up permissions"
                        totalSteps - 1 -> "Open dashboard"
                        else -> "Continue"
                    },
                    minHeight = PrismaticSize.buttonHeight,
                    cornerRadius = PrismaticRadius.pill,
                    contentPadding = PaddingValues(
                        horizontal = if (largeType) PrismaticSpace.sm else PrismaticSpace.lg,
                        vertical = PrismaticSpace.md
                    ),
                    trailingIcon = if (!largeType && step < totalSteps - 1) Icons.AutoMirrored.Rounded.ArrowForward else null,
                    onClick = {
                        if (step < totalSteps - 1) step += 1 else onFinish()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PermissionsStep(
    controls: AccessControls
) {
    val c = LocalStudioColors.current
    val pm = LocalContext.current.packageManager
    val stepSensor = remember(pm) { pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER) }
    val bluetooth = remember(pm) { pm.hasBluetoothHardware() }
    val runtimeList = remember(stepSensor, bluetooth) { runtimeAccessList(stepSensor, bluetooth) }
    val missingRuntime = missingCoreRuntimeAccess(controls.granted, stepSensor)
    val askable = requestableAccess(missingRuntime, controls.granted, controls.settingsOnly)
    var showSpecial by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(PrismaticRadius.control))
                .background(c.iconBadgeBg)
                .border(1.dp, c.mint.copy(alpha = 0.34f), RoundedCornerShape(PrismaticRadius.control)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = c.mint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(PrismaticSpace.xs))
        Text("Enable smart widgets", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        Text(
            "All access is optional. Choose the features you use or continue without granting access.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.sub
        )
    }

    if (missingRuntime.isNotEmpty()) {
        if (Access.LOCATION in missingRuntime) {
            Text(
                "Weather sends approximate coordinates to Open-Meteo for forecasts. You can choose a city instead.",
                style = MaterialTheme.typography.bodyMedium, color = c.sub
            )
        }
        if (Access.ACTIVITY in askable) {
            Text(
                "Physical activity lets the Steps widget read your phone’s step counter.",
                style = MaterialTheme.typography.bodyMedium, color = c.sub
            )
        }
        StudioPrimaryButton(
            text = when {
                askable.isEmpty() -> "Review in Settings"
                askable.size > 1 -> "Allow recommended"
                Access.ACTIVITY in askable -> "Allow physical activity"
                else -> "Allow approximate location"
            },
            minHeight = PrismaticSize.buttonHeight,
            cornerRadius = PrismaticRadius.control,
            onClick = { controls.requestAllRuntime(missingRuntime) },
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PrismaticRadius.control))
                .background(c.primaryContainer.copy(alpha = 0.55f))
                .border(1.dp, c.success.copy(alpha = 0.35f), RoundedCornerShape(PrismaticRadius.control))
                .padding(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(20.dp))
            Text(
                text = "Recommended permissions are enabled",
                style = MaterialTheme.typography.labelLarge,
                color = c.onPrimaryContainer
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
        runtimeList.forEach { access ->
            val granted = access in controls.granted
            val settingsOnly = access.permission?.let { it in controls.settingsOnly } ?: true
            PermissionRowCard(
                access = access,
                granted = granted,
                missingSensor = false,
                settingsOnly = settingsOnly,
                onClick = { controls.request(access) }
            )
        }
        if (!stepSensor) {
            PermissionRowCard(
                access = Access.ACTIVITY,
                granted = Access.ACTIVITY in controls.granted,
                missingSensor = true,
                settingsOnly = false,
                onClick = { controls.request(Access.ACTIVITY) }
            )
        }
    }

    // Collapsible special access section
    StudioCard(contentPadding = PaddingValues(PrismaticSpace.md)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PrismaticSize.touchMinimum)
                .clip(RoundedCornerShape(PrismaticRadius.chip))
                .clickable(role = Role.Button) { showSpecial = !showSpecial }
                .padding(horizontal = PrismaticSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("More access in Android Settings", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text("Usage access, Do Not Disturb & system toggles", style = MaterialTheme.typography.bodySmall, color = c.sub)
            }
            Icon(
                imageVector = if (showSpecial) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = c.sub,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(visible = showSpecial) {
            Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                specialAccessList().forEach { access ->
                    PermissionRowCard(
                        access = access,
                        granted = access in controls.granted,
                        missingSensor = false,
                        settingsOnly = true,
                        onClick = { controls.request(access) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFirstWidgetStep(
    glassConfig: GlassStyleConfig,
    wallKey: String,
    onPinWidget: (Class<*>, String) -> Unit
) {
    val c = LocalStudioColors.current
    val starters = remember {
        listOf("digital_pill", "analog_clock", "current_weather")
            .mapNotNull { WidgetRegistry.resolveByIdOrAlias(it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
        Text(
            text = "Place your first widget",
            style = MaterialTheme.typography.headlineMedium,
            color = c.ink
        )
        Text(
            text = "Choose Add to place a widget, or Continue to decide later. Previews use sample data.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.sub
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)) {
        starters.forEach { entry ->
            StudioCard(contentPadding = PaddingValues(PrismaticSpace.md)) {
                MeshWallpaperSurface(
                    wallpaperKey = wallKey,
                    cornerRadius = PrismaticRadius.control,
                    contentPadding = PaddingValues(PrismaticSpace.md),
                    modifier = Modifier.fillMaxWidth().height(132.dp)
                ) {
                    WidgetLibraryMiniPreview(entry.id, glassConfig, testMaterial = true)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = PrismaticSpace.md)) {
                        Text(
                            entry.title,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleSmall,
                            color = c.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            entry.sizeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.sub,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StudioPrimaryButton(
                        text = "Add",
                        modifier = Modifier.semantics { contentDescription = "Add ${entry.title} to home screen" },
                        minHeight = PrismaticSize.touchMinimum,
                        cornerRadius = PrismaticRadius.pill,
                        contentPadding = PaddingValues(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.sm),
                        onClick = { onPinWidget(entry.providerClass, entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroWidgetCluster(wallKey: String, glassConfig: GlassStyleConfig) {
    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = "Sample widget preview" }
            .border(1.dp, glassRimBrush(LocalStudioColors.current), RoundedCornerShape(PrismaticRadius.widgetPreview)),
        cornerRadius = PrismaticRadius.widgetPreview,
        contentPadding = PaddingValues(PrismaticSpace.lg),
        previewWidth = 540,
        previewHeight = 420
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.md)) {
            WidgetLibraryMiniPreview("digital_pill", glassConfig, Modifier.fillMaxWidth().height(88.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                WidgetLibraryMiniPreview("current_weather", glassConfig, Modifier.weight(1f).height(124.dp))
                WidgetLibraryMiniPreview("battery_rings", glassConfig, Modifier.weight(1f).height(124.dp))
            }
        }
    }
}

@Composable
private fun GlassMaterialsStep(
    wallKey: String,
    glassConfig: GlassStyleConfig,
    onUpdateGlass: (OnboardingChoices) -> Unit
) {
    val c = LocalStudioColors.current
    val opacityPct = (glassConfig.opacity * 100f).roundToInt().coerceIn(10, 85)

    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
        Text("Choose your glass", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        Text(
            "Pick a material and adjust opacity to preview your first widget.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.sub
        )
    }
    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = "Sample widget preview" }
            .border(1.dp, glassRimBrush(c), RoundedCornerShape(PrismaticRadius.widgetPreview)),
        cornerRadius = PrismaticRadius.widgetPreview,
        contentPadding = PaddingValues(PrismaticSpace.lg),
        previewWidth = 540,
        previewHeight = 240
    ) {
        WidgetLibraryMiniPreview(
            "digital_pill", glassConfig, Modifier.fillMaxWidth().height(96.dp), testMaterial = true
        )
    }
    StudioCard {
        Text("Glass material", style = MaterialTheme.typography.titleSmall, color = c.ink)
        BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
            val materials = listOf(GlassMaterial.ADAPTIVE, GlassMaterial.CLEAR, GlassMaterial.FROSTED, GlassMaterial.SMOKED)
            val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val columns = when {
                maxWidth >= 424.dp * scale -> 4
                maxWidth >= 208.dp * scale -> 2
                else -> 1
            }
            Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                materials.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)) {
                        row.forEach { mat ->
                            StudioChip(
                                label = mat.label,
                                modifier = Modifier.weight(1f),
                                radio = true,
                                selected = glassConfig.glassMaterial == mat,
                                onClick = { onUpdateGlass(OnboardingChoices(mat, glassConfig.opacity)) }
                            )
                        }
                    }
                }
            }
        }
        StudioSliderRow(
            label = "Opacity",
            valueText = "$opacityPct%",
            value = (glassConfig.opacity * 100f).coerceIn(10f, 85f),
            valueRange = 10f..85f,
            onValueChange = { onUpdateGlass(OnboardingChoices(glassConfig.glassMaterial, it / 100f)) }
        )
    }
}

@Composable
private fun ReadyStep(
    glassConfig: GlassStyleConfig,
    wallKey: String,
    uiPrefs: StudioUiPrefs
) {
    val c = LocalStudioColors.current
    HeroWidgetCluster(wallKey, glassConfig)
    Column(verticalArrangement = Arrangement.spacedBy(PrismaticSpace.xs)) {
        Text("You’re ready", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        Text(
            "Explore your widgets, tune your glass in Studio, and personalize your home screen.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.sub
        )
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(PrismaticRadius.pill))
            .background(glassFillBrush(c, elevated = true))
            .border(1.dp, glassRimBrush(c), RoundedCornerShape(PrismaticRadius.pill))
            .padding(horizontal = PrismaticSpace.lg, vertical = PrismaticSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
    ) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.mint, modifier = Modifier.size(16.dp))
        Text(
            text = "${uiPrefs.appearance.label} · ${glassConfig.glassMaterial.label}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
