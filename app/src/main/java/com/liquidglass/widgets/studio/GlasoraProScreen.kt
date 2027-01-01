package com.liquidglass.widgets.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.widgets.core.GlasoraBrand
import com.liquidglass.widgets.core.billing.BillingBridge
import com.liquidglass.widgets.core.billing.LocalPreviewBillingBridge
import com.liquidglass.widgets.core.billing.ProCatalog
import com.liquidglass.widgets.core.billing.ProSku
import com.liquidglass.widgets.studio.components.StudioCard
import com.liquidglass.widgets.studio.components.StudioGhostButton
import com.liquidglass.widgets.studio.components.StudioHeader

/**
 * Play-policy-compliant Glasora Pro entitlement & comparison hub (LG-023).
 * Displays honest BillingClient status with zero fake unlocks or ads.
 */
@Composable
fun GlasoraProScreen(
    billingBridge: BillingBridge = LocalPreviewBillingBridge,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val c = LocalStudioColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        StudioHeader(
            title = GlasoraBrand.PRO_NAME,
            subtitle = "Optional future expansion · ad-free core",
            showBack = true,
            onBack = onBack,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val heroShape = RoundedCornerShape(PrismaticRadius.hero)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(Brush.linearGradient(listOf(c.proGradientStart, c.proGradientMid, c.proGradientEnd)))
                        .border(1.dp, Color.White.copy(alpha = 0.32f), heroShape)
                        .padding(PrismaticSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(PrismaticSpace.sm)
                ) {
                    Text(
                        text = "Every theme. Every material.",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Clear price and trial terms will be shown here once Play Billing is connected. Nothing is charged in this build.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            item {
                StudioCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = c.mint,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current tier: ${billingBridge.activeTier().name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                            Text(
                                text = billingBridge.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.sub
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Free vs Planned ${GlasoraBrand.PRO_NAME}",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink
                )
            }

            items(ProCatalog.features) { feat ->
                Surface(
                    shape = RoundedCornerShape(PrismaticRadius.control),
                    color = c.glassFillTop,
                    border = BorderStroke(1.dp, c.glassRimTop.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (feat.includedInFree) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (feat.includedInFree) c.mint else c.sub,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(feat.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            Text(feat.subtitle, fontSize = 11.sp, color = c.sub)
                        }
                        Text(
                            text = if (feat.includedInFree) "FREE" else "PLANNED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (feat.includedInFree) c.mint else c.sub
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Planned Google Play Products",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink
                )
            }

            items(ProSku.entries) { sku ->
                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sku.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text(sku.cadenceLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.mint)
                        Text(sku.description, style = MaterialTheme.typography.bodySmall, color = c.sub)
                        Text("Play SKU: ${sku.productId}", fontSize = 10.sp, color = c.sub)
                    }
                }
            }

            item {
                StudioGhostButton(
                    text = "Restore purchases",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onToast("Play Billing is not yet connected in this build.")
                    }
                )
            }
        }
    }
}
