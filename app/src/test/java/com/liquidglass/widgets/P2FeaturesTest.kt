package com.liquidglass.widgets

import com.liquidglass.widgets.core.data.BreathingState
import com.liquidglass.widgets.core.data.ExpenseState
import com.liquidglass.widgets.core.data.UnitsConfig
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.util.CurrencyFormatter
import com.liquidglass.widgets.core.util.QrCodeGenerator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class P2FeaturesTest {

    @Test
    fun widgetRegistryReachesFull34Parity() {
        assertEquals(34, WidgetRegistry.count)
        listOf("expense_ring", "network_speed", "breathing", "rain_radar", "city_compare").forEach { id ->
            assertNotNull("Expected P2 widget '$id' in WidgetRegistry", WidgetRegistry.resolveByIdOrAlias(id))
        }
    }

    @Test
    fun qrCodeGeneratorProducesValidVersion1AndRejectsOverflow() {
        val matrix = QrCodeGenerator.encodeMatrix("{\"name\":\"Mint\"}")
        assertEquals(21, matrix.size)
        // Top-left finder corners must be dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])
        assertTrue(matrix[6][6])
        assertTrue(matrix[3][3])
        // Quiet inner ring of finder pattern must be light
        assertFalse(matrix[1][1])

        assertTrue(QrCodeGenerator.canEncode("a".repeat(QrCodeGenerator.MAX_PAYLOAD_BYTES)))
        assertFalse(QrCodeGenerator.canEncode("a".repeat(QrCodeGenerator.MAX_PAYLOAD_BYTES + 1)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun qrCodeGeneratorThrowsWhenExceedingByteLimit() {
        QrCodeGenerator.encodeMatrix("x".repeat(QrCodeGenerator.MAX_PAYLOAD_BYTES + 1))
    }

    @Test
    fun currencyFormatterMapsSymbolsAndStepsDynamically() {
        assertEquals("₹", CurrencyFormatter.symbolFor("INR"))
        assertEquals("$", CurrencyFormatter.symbolFor("usd"))
        assertEquals("€", CurrencyFormatter.symbolFor("EUR"))
        assertEquals("£", CurrencyFormatter.symbolFor("GBP"))
        assertEquals("¥", CurrencyFormatter.symbolFor("JPY"))
        assertEquals(100, CurrencyFormatter.quickAddStep("INR"))
        assertEquals(10, CurrencyFormatter.quickAddStep("USD"))
        assertEquals("$100", CurrencyFormatter.formatAmount(100, "USD"))
    }

    @Test
    fun legacyUnitsJsonDeserializesWithoutSecondaryCityFields() {
        val json = Json { ignoreUnknownKeys = true }
        val legacy = """{"useFahrenheit":false,"cityName":"Bengaluru","baseCurrency":"INR","targetCurrency":"USD"}"""
        val decoded = json.decodeFromString(UnitsConfig.serializer(), legacy)
        assertEquals("", decoded.secondaryCityName)
        assertEquals(0.0, decoded.secondaryLat, 0.0)
        assertEquals(0.0, decoded.secondaryLon, 0.0)
    }

    @Test
    fun expenseAndBreathingStatesRoundTrip() {
        val exp = ExpenseState(dateKey = "2026-12-25", spent = 250, budget = 2000)
        val br = BreathingState(phase = 2, completedCycles = 3)
        val expJson = Json.encodeToString(ExpenseState.serializer(), exp)
        val brJson = Json.encodeToString(BreathingState.serializer(), br)
        assertEquals(exp, Json.decodeFromString(ExpenseState.serializer(), expJson))
        assertEquals(br, Json.decodeFromString(BreathingState.serializer(), brJson))
    }
}
