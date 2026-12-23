package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BatteryType
import com.example.model.ClientInstallation
import com.example.model.InventoryItem
import com.example.model.PackageTier
import com.example.model.QuoteStatus
import com.example.model.SavedQuote
import com.example.model.ServiceLog
import com.example.ui.components.MetricColumn
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.viewmodel.UiState

@Composable
fun ReportsScreen(
    quotesState: UiState<List<SavedQuote>>,
    installationsState: UiState<List<ClientInstallation>>,
    serviceLogsState: UiState<List<ServiceLog>>,
    inventoryState: UiState<List<InventoryItem>>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val solar = LocalSolarColors.current
    val quotes = (quotesState as? UiState.Success)?.data ?: emptyList()
    val installs = (installationsState as? UiState.Success)?.data ?: emptyList()
    val logs = (serviceLogsState as? UiState.Success)?.data ?: emptyList()
    val inventory = (inventoryState as? UiState.Success)?.data ?: emptyList()

    val soldQuotes = remember(quotes) { quotes.filter { it.status == QuoteStatus.SOLD.name } }
    val totalQuotedValue = remember(quotes) { quotes.sumOf { it.totalPrice } }
    val totalSoldValue = remember(soldQuotes) { soldQuotes.sumOf { it.totalPrice } }
    val conversionPct = remember(quotes, soldQuotes) {
        if (quotes.isEmpty()) 0 else ((soldQuotes.size * 100.0) / quotes.size).toInt()
    }
    val serviceRevenue = remember(logs) { logs.sumOf { it.cost } }

    val invCostValue = remember(inventory) { inventory.sumOf { it.costPrice * it.stockQty } }
    val invSellValue = remember(inventory) { inventory.sumOf { it.unitPrice * it.stockQty } }
    val invProjectedProfit = (invSellValue - invCostValue).coerceAtLeast(0.0)
    val lowStockItems = remember(inventory) { inventory.filter { it.stockQty <= it.lowStockThreshold } }

    val tierCounts = remember(quotes, installs) {
        PackageTier.entries.associateWith { tier ->
            installs.count { it.packageTier == tier.name } + quotes.count { it.packageTier == tier.name }
        }
    }
    val lithiumCount = remember(installs) { installs.count { it.batteryType == BatteryType.LITHIUM.name } }
    val leadCount = remember(installs) { installs.count { it.batteryType == BatteryType.LEAD_ACID.name } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Sales Banner
        item {
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(solar.heroTintStart, solar.heroTintEnd)))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = Color(0xFFFFD166))
                            Text("تقارير المبيعات والأداء", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            MetricColumn("المبيعات المؤكدة", DateUtils.formatMoney(totalSoldValue), currency, valueColor = Color(0xFF6EF2BE), modifier = Modifier.weight(1f))
                            MetricColumn("إجمالي العروض", DateUtils.formatMoney(totalQuotedValue), currency, valueColor = Color(0xFFFFD166), modifier = Modifier.weight(1f))
                            MetricColumn("معدل الإغلاق", "$conversionPct%", "تحويل بيع", valueColor = Color.White, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Profit & Service KPI Row
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallKpiCard(
                    label = "الربح المتوقع للمخزون",
                    value = "${DateUtils.formatMoney(invProjectedProfit)} $currency",
                    sub = "التكلفة: ${DateUtils.formatMoney(invCostValue)}",
                    accent = solar.success,
                    modifier = Modifier.weight(1f)
                )
                SmallKpiCard(
                    label = "إيرادات الصيانة",
                    value = "${DateUtils.formatMoney(serviceRevenue)} $currency",
                    sub = "${logs.size} زيارة/عطل",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Package Demand Chart
        item {
            val maxCount = maxOf(tierCounts.values.maxOrNull() ?: 1, 1)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, solar.cardBorder)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("الباقات الأكثر طلباً", style = MaterialTheme.typography.titleMedium)
                    PackageTier.entries.forEach { tier ->
                        val count = tierCounts[tier] ?: 0
                        val color = when (tier) {
                            PackageTier.ECONOMY -> MaterialTheme.colorScheme.outline
                            PackageTier.BALANCED -> MaterialTheme.colorScheme.secondary
                            PackageTier.PREMIUM -> solar.success
                        }
                        ReportBarRow(label = tier.labelAr, value = "$count", fraction = count.toFloat() / maxCount, barColor = color)
                    }
                }
            }
        }

        // Battery Technology Split
        item {
            val totalBat = maxOf(lithiumCount + leadCount, 1)
            val lithiumRatio = lithiumCount.toFloat() / totalBat
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, solar.cardBorder)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = solar.success)
                        Text("نسبة البطاريات المركّبة", style = MaterialTheme.typography.titleMedium)
                    }
                    val track = MaterialTheme.colorScheme.surfaceVariant
                    val lColor = solar.success
                    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                        drawRoundRect(color = track, size = size, cornerRadius = CornerRadius(20f, 20f))
                        if (lithiumCount + leadCount > 0) {
                            drawRoundRect(
                                color = lColor,
                                size = Size(size.width * lithiumRatio, size.height),
                                cornerRadius = CornerRadius(20f, 20f)
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ليثيوم LiFePO4: $lithiumCount منظومة", style = MaterialTheme.typography.bodySmall, color = solar.success, fontWeight = FontWeight.Bold)
                        Text("عادية: $leadCount منظومة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Quote Pipeline Breakdown
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, solar.cardBorder)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("حالة عروض السعر", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        QuoteStatus.entries.forEach { status ->
                            val c = quotes.count { it.status == status.name }
                            MetricColumn(
                                label = status.labelAr,
                                value = "$c",
                                unit = "عرض",
                                valueColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Low stock summary
        if (lowStockItems.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text("أصناف تحتاج إعادة توريد (${lowStockItems.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        lowStockItems.forEach { item ->
                            Text(
                                "• ${item.name} — المتبقي ${item.stockQty} فقط",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SmallKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val solar = LocalSolarColors.current
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, solar.cardBorder)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily), fontWeight = FontWeight.Bold, color = accent)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReportBarRow(label: String, value: String, fraction: Float, barColor: Color) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily), fontWeight = FontWeight.Bold)
        }
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            drawRoundRect(color = track, size = size, cornerRadius = CornerRadius(size.height / 2f, size.height / 2f))
            val w = (size.width * fraction.coerceIn(0.03f, 1f))
            if (value != "0") {
                drawRoundRect(color = barColor, size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2f, size.height / 2f))
            }
        }
    }
}
