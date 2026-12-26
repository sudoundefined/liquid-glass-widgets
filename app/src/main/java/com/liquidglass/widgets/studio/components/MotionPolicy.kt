package com.liquidglass.widgets.studio.components

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp

/**
 * Shared motion, reactive reduced-motion, and keyboard stepping utilities informed by
 * 21ar/open-ui patterns:
 * - 1649654424 (Pool Widgets Size Swipe Interaction)
 * - 1463945321 (Cosmos Theme Switcher Interaction)
 *
 * Pure JVM helpers are exposed for unit verification.
 */
object MotionPolicy {
    const val STANDARD_CROSSFADE_MS: Int = 220
    const val PILL_SPRING_STIFFNESS: Float = 420f

    fun isReducedMotion(animatorDurationScale: Float): Boolean =
        animatorDurationScale <= 0f

    fun motionDurationMs(baseMs: Int, reducedMotion: Boolean): Int =
        if (reducedMotion) 0 else baseMs.coerceAtLeast(0)

    fun nextCarouselIndex(current: Int, count: Int): Int {
        if (count <= 0) return 0
        return (current + 1).coerceAtMost(count - 1)
    }

    fun prevCarouselIndex(current: Int, count: Int): Int {
        if (count <= 0) return 0
        return (current - 1).coerceAtLeast(0)
    }

    fun segmentedIndicatorOffsetDp(
        index: Int,
        count: Int,
        trackInnerWidthDp: Float,
        gapDp: Float
    ): Float {
        if (count <= 1 || trackInnerWidthDp <= 0f) return 0f
        val safeIdx = index.coerceIn(0, count - 1)
        val totalGaps = gapDp * (count - 1)
        val itemWidth = ((trackInnerWidthDp - totalGaps) / count).coerceAtLeast(0f)
        return safeIdx * (itemWidth + gapDp)
    }

    fun segmentedItemWidthDp(
        count: Int,
        trackInnerWidthDp: Float,
        gapDp: Float
    ): Float {
        if (count <= 0 || trackInnerWidthDp <= 0f) return 0f
        val totalGaps = gapDp * (count - 1)
        return ((trackInnerWidthDp - totalGaps) / count).coerceAtLeast(0f)
    }

    fun dpSettleSpec(reducedMotion: Boolean): AnimationSpec<Dp> =
        if (reducedMotion) snap()
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = PILL_SPRING_STIFFNESS)

    fun colorCrossfadeSpec(
        reducedMotion: Boolean,
        durationMs: Int = STANDARD_CROSSFADE_MS
    ): AnimationSpec<Color> =
        if (reducedMotion) snap()
        else tween(durationMillis = durationMs)
}

/**
 * Shared reduced-motion state provided once by [com.liquidglass.widgets.studio.LiquidGlassStudioTheme]
 * so scrolling lists and repeated controls do not register per-item ContentObservers or run binder IPC.
 */
val LocalReducedMotion = staticCompositionLocalOf<Boolean?> { null }

/**
 * Reactively observes Settings.Global.ANIMATOR_DURATION_SCALE so toggling reduced motion
 * in Developer Options or Accessibility updates animations immediately without restarting.
 */
@Composable
fun rememberObservedReducedMotion(): Boolean {
    val context = LocalContext.current
    fun readScale(): Float = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)

    var reduced by remember(context) { mutableStateOf(MotionPolicy.isReducedMotion(readScale())) }

    DisposableEffect(context) {
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = MotionPolicy.isReducedMotion(readScale())
            }
        }
        runCatching {
            if (uri != null) context.contentResolver.registerContentObserver(uri, false, observer)
        }
        reduced = MotionPolicy.isReducedMotion(readScale())
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }
    return reduced
}

@Composable
fun rememberReducedMotion(): Boolean {
    return LocalReducedMotion.current ?: rememberObservedReducedMotion()
}
