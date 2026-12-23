package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BatteryType
import com.example.model.PackageTier
import com.example.model.SystemProposal
import com.example.ui.components.LithiumComparisonCard
import com.example.ui.components.TierBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.viewmodel.CalculatorState

@Composable
fun ProposalsScreen(
    calcState: CalculatorState,
    currency: String,
    onSelectTier: (PackageTier) -> Unit,
    onSelectBatteryType: (BatteryType) -> Unit,
    onSunHoursChange: (Double) -> Unit,
    onGoToQuote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val solar = LocalSolarColors.current
    val proposals = calcState.proposals

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Battery Type Toggle & Peak Sun Hours
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, solar.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("نوع البطارية المقترح", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BatteryType.entries.forEach { type ->
                            val selected = calcState.selectedBatteryType == type
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectBatteryType(type) },
                                label = {
                                    Text(
                                        type.labelAr,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battery_type_${type.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("ساعات الذروة الشمسية بالمنطقة", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "${DateUtils.formatDecimal(calcState.peakSunHours)} ساعة",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = calcState.peakSunHours.toFloat(),
                        onValueChange = { onSunHoursChange((it * 2).toInt() / 2.0) },
                        valueRange = 3.5f..7.5f,
                        steps = 7
                    )
                }
            }
        }

        // Heading
        item {
            Column {
                Text("اختر الباقة الأنسب للعميل", style = MaterialTheme.typography.titleMedium)
                Text(
                    "بناءً على حمل ${calcState.summary.peakRunningWatts} واط واستهلاك ${DateUtils.formatDecimal(calcState.summary.dailyEnergyWh / 1000.0)} kWh يومياً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3 Proposal Tier Cards
        items(proposals, key = { it.tier.name }) { proposal ->
            ProposalTierCard(
                proposal = proposal,
                currency = currency,
                selected = proposal.tier == calcState.selectedTier,
                onClick = { onSelectTier(proposal.tier) }
            )
        }

        // Lithium vs Lead-Acid 10-year comparison card
        item {
            LithiumComparisonCard(
                comparison = calcState.lithiumComparison,
                currency = currency
            )
        }

        // CTA -> Quote
        item {
            Button(
                onClick = onGoToQuote,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("go_to_quote_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("إصدار عرض سعر بباقة (${calcState.selectedTier.labelAr})", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProposalTierCard(
    proposal: SystemProposal,
    currency: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val solar = LocalSolarColors.current
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else solar.cardBorder
    val borderWidth = if (selected) 2.dp else 1.dp
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("proposal_tier_${proposal.tier.name.lowercase()}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TierBadge(proposal.tier)
                    if (proposal.tier == PackageTier.BALANCED) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "الأكثر مبيعاً",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (selected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "الباقة المختارة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    proposal.tier.subtitleAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${DateUtils.formatMoney(proposal.totalPrice)} $currency",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "شامل التركيب والبرمجة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = solar.cardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            SpecLine(Icons.Rounded.Bolt, "الانفرتر", "${DateUtils.formatDecimal(proposal.inverterKw)} ك.و (${proposal.inverterVoltage}V)")
            Spacer(modifier = Modifier.height(6.dp))
            SpecLine(Icons.Rounded.BatteryChargingFull, "البطارية", "${proposal.batteryUnitLabel} • ${DateUtils.formatDecimal(proposal.batteryKwh)} kWh")
            Spacer(modifier = Modifier.height(6.dp))
            SpecLine(Icons.Rounded.SolarPower, "الألواح", "${proposal.panelCount} × ${proposal.panelWattsEach} واط (${DateUtils.formatDecimal(proposal.totalSolarKw)} kWp)")

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("تشغيل احتياطي: ${DateUtils.formatDecimal(proposal.autonomyHours)} س", style = MaterialTheme.typography.labelSmall)
                Text("ضمان البطارية: ${proposal.batteryWarrantyMonths} شهر", style = MaterialTheme.typography.labelSmall, color = solar.success)
            }
        }
    }
}

@Composable
private fun SpecLine(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(68.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
