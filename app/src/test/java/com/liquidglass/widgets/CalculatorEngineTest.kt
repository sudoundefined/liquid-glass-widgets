package com.liquidglass.widgets

import com.liquidglass.widgets.core.util.CalculatorEngine
import com.liquidglass.widgets.core.util.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorEngineTest {

    private fun runKeys(vararg keys: String): CalculatorState =
        keys.fold(CalculatorState()) { acc, k -> CalculatorEngine.press(acc, k) }

    @Test
    fun basicMultiplication() {
        val state = runKeys("1", "2", "×", "4", "=")
        assertEquals("48", state.display)
    }

    @Test
    fun chainedOperations() {
        val state = runKeys("1", "0", "+", "5", "×", "2", "=")
        assertEquals("30", state.display)
    }

    @Test
    fun divideByZeroReturnsErrorAndRecovers() {
        val err = runKeys("9", "÷", "0", "=")
        assertEquals("Error", err.display)
        val recovered = CalculatorEngine.press(err, "5")
        assertEquals("5", recovered.display)
    }

    @Test
    fun decimalPercentAndSignToggle() {
        assertEquals("2.50", runKeys("2", ".", "5", ".", "0").display)
        assertEquals("2.5", CalculatorEngine.press(runKeys("2", ".", "5", "9"), "⌫").display)
        val pct = runKeys("5", "0", "%")
        assertEquals("0.5", pct.display)
        val neg = runKeys("7", "±")
        assertEquals("-7", neg.display)
        assertEquals("7", CalculatorEngine.press(neg, "±").display)
    }
}
