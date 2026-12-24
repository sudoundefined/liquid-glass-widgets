package com.liquidglass.widgets.core.util

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

@Serializable
data class CalculatorState(
    val display: String = "0",
    val expression: String = "",
    val accumulator: Double? = null,
    val pendingOp: String? = null,
    val clearOnNextDigit: Boolean = false
)

/**
 * Pure-Kotlin state machine powering the interactive home-screen Glass Calculator widget.
 */
object CalculatorEngine {

    fun press(state: CalculatorState, key: String): CalculatorState = when (key) {
        "AC" -> CalculatorState()
        "C", "⌫" -> {
            if (state.clearOnNextDigit || state.display == "Error") {
                state.copy(display = "0", clearOnNextDigit = false)
            } else {
                val trimmed = state.display.dropLast(1)
                state.copy(display = if (trimmed.isEmpty() || trimmed == "-") "0" else trimmed)
            }
        }
        "±" -> {
            if (state.display == "0" || state.display == "Error") state
            else if (state.display.startsWith("-")) state.copy(display = state.display.removePrefix("-"))
            else state.copy(display = "-${state.display}")
        }
        "%" -> {
            val v = state.display.toDoubleOrNull() ?: return state
            val result = v / 100.0
            state.copy(display = formatNumber(result), clearOnNextDigit = true)
        }
        "." -> {
            if (state.clearOnNextDigit || state.display == "Error") {
                state.copy(display = "0.", clearOnNextDigit = false)
            } else if (state.display.contains(".")) {
                state
            } else {
                state.copy(display = state.display + ".")
            }
        }
        "+", "−", "×", "÷" -> {
            val current = state.display.toDoubleOrNull() ?: 0.0
            if (state.accumulator != null && state.pendingOp != null && !state.clearOnNextDigit) {
                val evaluated = eval(state.accumulator, current, state.pendingOp)
                if (evaluated == null) {
                    CalculatorState(display = "Error", expression = "", clearOnNextDigit = true)
                } else {
                    val formatted = formatNumber(evaluated)
                    CalculatorState(
                        display = formatted,
                        expression = "$formatted $key",
                        accumulator = evaluated,
                        pendingOp = key,
                        clearOnNextDigit = true
                    )
                }
            } else {
                val formatted = formatNumber(current)
                state.copy(
                    expression = "$formatted $key",
                    accumulator = current,
                    pendingOp = key,
                    clearOnNextDigit = true
                )
            }
        }
        "=" -> {
            val acc = state.accumulator
            val op = state.pendingOp
            if (acc == null || op == null) {
                state
            } else {
                val current = state.display.toDoubleOrNull() ?: acc
                val evaluated = eval(acc, current, op)
                if (evaluated == null) {
                    CalculatorState(display = "Error", expression = "", clearOnNextDigit = true)
                } else {
                    val formatted = formatNumber(evaluated)
                    CalculatorState(
                        display = formatted,
                        expression = "${formatNumber(acc)} $op ${formatNumber(current)}",
                        accumulator = null,
                        pendingOp = null,
                        clearOnNextDigit = true
                    )
                }
            }
        }
        else -> {
            if (key.length == 1 && key[0].isDigit()) {
                val next = if (state.display == "0" || state.clearOnNextDigit || state.display == "Error") {
                    key
                } else if (state.display.replace("-", "").replace(".", "").length >= 12) {
                    state.display
                } else {
                    state.display + key
                }
                state.copy(display = next, clearOnNextDigit = false)
            } else {
                state
            }
        }
    }

    private fun eval(a: Double, b: Double, op: String): Double? = when (op) {
        "+" -> a + b
        "−" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) null else a / b
        else -> b
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val bd = BigDecimal.valueOf(value).round(MathContext(10, RoundingMode.HALF_UP))
        val stripped = bd.stripTrailingZeros()
        val plain = if (stripped.compareTo(BigDecimal.ZERO) == 0) "0" else stripped.toPlainString()
        return if (plain.length > 13) bd.toString() else plain
    }
}
