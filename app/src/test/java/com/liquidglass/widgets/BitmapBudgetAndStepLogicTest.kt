package com.liquidglass.widgets

import com.liquidglass.widgets.core.data.StepRepository
import com.liquidglass.widgets.core.glass.BitmapBudget
import com.liquidglass.widgets.core.glass.FastStackBlur
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BitmapBudgetAndStepLogicTest {

    @Test
    fun bitmapBudgetEnforcesSafeIpcLimits() {
        val dims = BitmapBudget.computeSafeSize(420f, 360f, density = 3.5f)
        assertTrue(dims.width <= BitmapBudget.MAX_WIDGET_DIMENSION_PX)
        assertTrue(dims.height <= BitmapBudget.MAX_WIDGET_DIMENSION_PX)
        assertTrue(dims.width.toLong() * dims.height.toLong() <= BitmapBudget.MAX_WIDGET_PIXELS)
    }

    @Test
    fun stepDeltaHandlesRolloverAndReboot() {
        val (d1, b1, t1) = StepRepository.computeDailySteps("2026-12-22", 1000L, 4200L, "2026-12-23", 5500L)
        assertEquals("2026-12-23", d1)
        assertEquals(5500L, b1)
        assertEquals(0L, t1)

        val (_, b2, t2) = StepRepository.computeDailySteps("2026-12-23", 5500L, 0L, "2026-12-23", 6800L)
        assertEquals(5500L, b2)
        assertEquals(1300L, t2)

        // Reboot: hardware counter dropped from 6800 back to 200
        val (_, b3, t3) = StepRepository.computeDailySteps("2026-12-23", 5500L, 1300L, "2026-12-23", 200L)
        assertEquals(200L, b3)
        assertEquals(1500L, t3)
    }

    @Test
    fun fastStackBlurSmoothsImpulsePixel() {
        val size = 9
        val pixels = IntArray(size * size) { -0x1000000 }
        pixels[4 * size + 4] = -0x1 // bright white center pixel
        val out = FastStackBlur.blurPixels(pixels, size, size, radius = 2)
        assertEquals(pixels.size, out.size)
        val centerRed = (out[4 * size + 4] shr 16) and 0xFF
        val neighborRed = (out[4 * size + 5] shr 16) and 0xFF
        assertTrue(centerRed < 255)
        assertTrue(neighborRed > 0)
    }
}
