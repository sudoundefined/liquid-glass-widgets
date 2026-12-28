package com.liquidglass.widgets.core.billing

import com.liquidglass.widgets.core.GlasoraBrand

enum class ProTier {
    FREE,
    PRO
}

enum class ProSku(
    val productId: String,
    val title: String,
    val cadenceLabel: String,
    val description: String
) {
    ANNUAL(
        productId = "glasora_pro_annual",
        title = "${GlasoraBrand.PRO_NAME} Annual",
        cadenceLabel = "Yearly · Cancel anytime",
        description = "Planned subscription once Google Play Billing is connected."
    ),
    LIFETIME(
        productId = "glasora_pro_lifetime",
        title = "${GlasoraBrand.PRO_NAME} Lifetime",
        cadenceLabel = "One-time unlock",
        description = "Planned single purchase for users who prefer no subscriptions."
    )
}

data class ProFeatureComparison(
    val title: String,
    val subtitle: String,
    val includedInFree: Boolean
)

/**
 * Play-policy-compliant entitlement & BillingClient bridge contract (LG-023).
 *
 * Guarantees:
 * - Zero fake payment bypasses in release builds.
 * - Zero ads and zero paywalls on all 34 core widgets, Studio, QR sharing, Backup, or Diagnostics.
 * - Play Billing Library (com.android.billingclient:billing-ktx) can be wired directly
 *   behind [BillingBridge] once Play Console product IDs are active.
 */
interface BillingBridge {
    val isPlayBillingConnected: Boolean
    val statusMessage: String
    fun activeTier(): ProTier
}

object LocalPreviewBillingBridge : BillingBridge {
    override val isPlayBillingConnected: Boolean = false
    override val statusMessage: String =
        "Google Play Billing is not connected in this build. All core widgets and tools remain free and ad-free."

    override fun activeTier(): ProTier = ProTier.FREE
}

object ProCatalog {
    val features: List<ProFeatureComparison> = listOf(
        ProFeatureComparison(
            title = "All 35 native widgets (free starter)",
            subtitle = "34 core widgets + Custom Card builder across Time, Weather, System, Health, Utility, Productivity & Stack",
            includedInFree = true
        ),
        ProFeatureComparison(
            title = "Glascend Studio & Prismatic themes",
            subtitle = "8 glass materials, 4 finishes, Undo/Redo, Compare & live wallpaper blur",
            includedInFree = true
        ),
        ProFeatureComparison(
            title = "QR preset sharing & JSON backup",
            subtitle = "Full backup/restore, SAF export/import & redacted diagnostics report",
            includedInFree = true
        ),
        ProFeatureComparison(
            title = "Unlimited Custom Builder templates",
            subtitle = "Planned Pro expansion for multi-card custom widget decks",
            includedInFree = false
        ),
        ProFeatureComparison(
            title = "Curated seasonal theme packs",
            subtitle = "Planned designer wallpaper & optical material collections",
            includedInFree = false
        ),
        ProFeatureComparison(
            title = "Priority early access to new optics",
            subtitle = "Planned lab presets & future desktop/tablet layouts",
            includedInFree = false
        )
    )

    val coreWidgetCountAlwaysFree: Int = 34
    val totalRegisteredWidgets: Int = 35
}
