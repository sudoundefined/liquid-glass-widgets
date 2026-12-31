package com.liquidglass.widgets.studio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.OnboardingChoices
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.studio.components.GlassBatteryRingPreview
import com.liquidglass.widgets.studio.components.GlassClockWidgetPreview
import com.liquidglass.widgets.studio.components.GlassWeatherWidgetPreview
import com.liquidglass.widgets.studio.components.MeshWallpaperSurface
import com.liquidglass.widgets.studio.components.MotionPolicy
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioChip
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioPrimaryButton
import com.liquidglass.widgets.studio.components.StudioSliderRow
import com.liquidglass.widgets.studio.components.rememberReducedMotion
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    glassConfig: GlassStyleConfig,
    uiPrefs: StudioUiPrefs,
    onChoices: (OnboardingChoices) -> Unit,
    onFinish: () -> Unit,
    onPinFirstWidget: (Class<*>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStudioColors.current
    val totalSteps = 3
    var step by rememberSaveable { mutableIntStateOf(0) }
    fun back() { if (step > 0) step-- }
    BackHandler(enabled = step > 0) { back() }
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
                text = "Quick setup · ${step + 1} of $totalSteps",
                modifier = Modifier.weight(1f).semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
                style = MaterialTheme.typography.bodySmall,
                color = c.sub
            )
            Text(
                text = if (step == totalSteps - 1) "Finish" else "Skip setup",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.mint,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onFinish)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp, vertical = 14.dp)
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
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    when (currentStep) {
                        0 -> GlassMaterialsStep(
                            wallKey = activeWall.collectionKey,
                            lightBackdrop = activeWall.isLight,
                            glassConfig = glassConfig,
                            onUpdateGlass = onChoices
                        )
                        1 -> QuickFirstWidgetStep(onPinWidget = onPinFirstWidget)
                        2 -> ReadyStep(glassConfig, activeWall.collectionKey, activeWall.isLight, uiPrefs)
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
            if (step > 0) {
                StudioGhostButton(
                    text = "Back",
                    minHeight = 48.dp,
                    cornerRadius = 20.dp,
                    onClick = { back() },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.widthIn(min = 76.dp)
                )
            }
            StudioPrimaryButton(
                text = when {
                    step == totalSteps - 1 -> "Open dashboard"
                    step == 0 -> "Choose a widget"
                    else -> "Continue"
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
    onPinWidget: (Class<*>, String) -> Unit
) {
    val c = LocalStudioColors.current
    val starters = remember {
        listOf(
            "digital_pill" to R.drawable.picker_digital_pill_clock,
            "analog_clock" to R.drawable.picker_analog_clock,
            "current_weather" to R.drawable.picker_current_weather
        ).mapNotNull { (id, art) -> WidgetRegistry.resolveByIdOrAlias(id)?.let { it to art } }
    }
    Text(
        text = "Place your first widget",
        style = MaterialTheme.typography.headlineSmall,
        color = c.ink
    )
    Text(
        text = "Choose Add to confirm placement on your home screen, or Continue to decide later.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        starters.forEach { (entry, artwork) ->
            StudioCard {
                Image(
                    painter = painterResource(artwork),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(80.dp)
                )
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
                        text = "Add",
                        modifier = Modifier.semantics { contentDescription = "Add ${entry.title} to home screen" },
                        minHeight = 48.dp,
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
    opacityPercent: Int = 28,
    blurDp: Int = 26,
    material: GlassMaterial = GlassMaterial.ADAPTIVE
) {
    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        modifier = Modifier.clearAndSetSemantics { contentDescription = "Sample widget preview" },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassMaterialsStep(
    wallKey: String,
    lightBackdrop: Boolean,
    glassConfig: GlassStyleConfig,
    onUpdateGlass: (OnboardingChoices) -> Unit
) {
    val c = LocalStudioColors.current
    val opacityPct = (glassConfig.opacity * 100f).roundToInt().coerceIn(10, 85)

    Text("Choose your glass", style = MaterialTheme.typography.headlineMedium, color = c.ink)
    Text(
        "Pick a material and adjust the opacity to preview your first widget.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    MeshWallpaperSurface(
        wallpaperKey = wallKey,
        modifier = Modifier.clearAndSetSemantics { contentDescription = "Sample widget preview" },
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
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(GlassMaterial.ADAPTIVE, GlassMaterial.CLEAR, GlassMaterial.FROSTED, GlassMaterial.SMOKED).forEach { mat ->
                StudioChip(
                    label = mat.label,
                    radio = true,
                    selected = glassConfig.glassMaterial == mat,
                    onClick = { onUpdateGlass(OnboardingChoices(mat, glassConfig.opacity)) }
                )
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
private fun ReadyStep(glassConfig: GlassStyleConfig, wallKey: String, lightBackdrop: Boolean, uiPrefs: StudioUiPrefs) {
    val c = LocalStudioColors.current
    HeroWidgetCluster(
        wallKey, lightBackdrop, opacityPercent = (glassConfig.opacity * 100).toInt(),
        blurDp = glassConfig.blurRadiusPx.toInt(), material = glassConfig.glassMaterial
    )
    Text("You’re ready", style = MaterialTheme.typography.headlineMedium, color = c.ink)
    Text(
        "Explore your widgets, design your glass in Studio, and personalize your home screen.",
        style = MaterialTheme.typography.bodyMedium,
        color = c.sub
    )
    Text(
        text = "${uiPrefs.appearance.label} appearance · Dynamic color ${if (uiPrefs.dynamicColor) "on" else "off"}",
        fontSize = 12.sp,
        color = c.sub
    )
}
