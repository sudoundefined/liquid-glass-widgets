package com.liquidglass.widgets.core.util

/**
 * Maps ISO-4217 currency codes to localized symbols and sensible quick-add steps
 * for the Expense Ring widget (removing hardcoded INR assumption).
 */
object CurrencyFormatter {
    fun symbolFor(code: String): String = when (code.trim().uppercase()) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        "AUD" -> "A$"
        "CAD" -> "C$"
        "SGD" -> "S$"
        "AED" -> "AED "
        "CHF" -> "CHF "
        else -> "${code.trim().uppercase().ifBlank { "USD" }} "
    }

    fun quickAddStep(code: String): Int = when (code.trim().uppercase()) {
        "INR", "JPY", "KRW" -> 100
        else -> 10
    }

    fun defaultDailyBudget(code: String): Int = when (code.trim().uppercase()) {
        "INR" -> 2000
        "JPY" -> 5000
        "KRW" -> 50000
        else -> 100
    }

    fun formatAmount(amount: Int, code: String): String = "${symbolFor(code)}$amount"
}
