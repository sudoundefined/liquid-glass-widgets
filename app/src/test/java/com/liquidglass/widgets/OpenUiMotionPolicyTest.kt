package com.liquidglass.widgets

import com.liquidglass.widgets.studio.components.MotionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenUiMotionPolicyTest {

    @Test
    fun reducedMotionHonorsAnimatorDurationScale() {
        assertTrue(MotionPolicy.isReducedMotion(0f))
        assertTrue(MotionPolicy.isReducedMotion(-1f))
        assertFalse(MotionPolicy.isReducedMotion(0.5f))
        assertFalse(MotionPolicy.isReducedMotion(1f))

        assertEquals(0, MotionPolicy.motionDurationMs(220, reducedMotion = true))
        assertEquals(220, MotionPolicy.motionDurationMs(220, reducedMotion = false))
    }

    @Test
    fun carouselKeyboardSteppingClampsSafely() {
        assertEquals(0, MotionPolicy.prevCarouselIndex(0, 3))
        assertEquals(0, MotionPolicy.prevCarouselIndex(1, 3))
        assertEquals(1, MotionPolicy.nextCarouselIndex(0, 3))
        assertEquals(2, MotionPolicy.nextCarouselIndex(2, 3))
        assertEquals(0, MotionPolicy.nextCarouselIndex(0, 0))
    }

    @Test
    fun segmentedIndicatorGeometryMatchesEqualWidthTrack() {
        // 3 items in 308dp inner track with 4dp gap => totalGaps = 8dp => itemWidth = 100dp
        val w = MotionPolicy.segmentedItemWidthDp(count = 3, trackInnerWidthDp = 308f, gapDp = 4f)
        assertEquals(100f, w, 0.001f)
        assertEquals(0f, MotionPolicy.segmentedIndicatorOffsetDp(0, 3, 308f, 4f), 0.001f)
        assertEquals(104f, MotionPolicy.segmentedIndicatorOffsetDp(1, 3, 308f, 4f), 0.001f)
        assertEquals(208f, MotionPolicy.segmentedIndicatorOffsetDp(2, 3, 308f, 4f), 0.001f)
        // Out-of-bounds indices clamp cleanly
        assertEquals(208f, MotionPolicy.segmentedIndicatorOffsetDp(9, 3, 308f, 4f), 0.001f)
    }
}
