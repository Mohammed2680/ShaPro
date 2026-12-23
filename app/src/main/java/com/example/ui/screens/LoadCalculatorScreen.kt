package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ApplianceLoadItem
import com.example.model.SolarCalculator
import com.example.ui.components.MetricColumn
import com.example.ui.components.applianceIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.viewmodel.CalculatorState

@Composable
fun LoadCalculatorScreen(
    calcState: CalculatorState,
    onAddPreset: (ApplianceLoadItem) -> Unit,
    onAddCustom: (String, Int, Int, Double, Double) -> Unit,
    onQtyChange: (String, Int) -> Unit,
    onHoursChange: (String, Double) -> Unit,
    onRemove: (String) -> Unit,
    onReset: () -> Unit,
    onGoToProposals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val solar = LocalSolarColors.current
    val summary = calcState.summary
    val balanced = calcState.selectedProposal
    var showCustomDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Live Sizing Summary Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(solar.heroTintStart, solar.heroTintEnd)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "ملخص الحمل المباشر",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    "${summary.totalDevices} جهاز مضاف • يحسب الانفرتر والبطارية فوراً",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            if (calcState.appliances.isNotEmpty()) {
                                IconButton(
                                    onClick = onReset,
                                    modifier = Modifier.testTag("reset_loads_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.RestartAlt,
                                        contentDescription = "تفريغ الأجهزة",
                                        tint = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MetricColumn(
                                label = "الحمل الأقصى",
                                value = "${summary.peakRunningWatts}",
                                unit = "واط",
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(42.dp)
                                    .background(Color.White.copy(alpha = 0.2f))
                            )
                            MetricColumn(
                                label = "الطاقة اليومية",
                                value = DateUtils.formatDecimal(summary.dailyEnergyWh / 1000.0),
                                unit = "kWh/يوم",
                                valueColor = Color(0xFFFFD166),
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(42.dp)
                                    .background(Color.White.copy(alpha = 0.2f))
                            )
                            MetricColumn(
                                label = "انفرتر مقترح",
                                value = DateUtils.formatDecimal(balanced.inverterKw),
                                unit = "kW",
                                valueColor = Color(0xFF6EF2BE),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "الألواح: ${balanced.panelCount} × ${balanced.panelWattsEach}W",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Text(
                                    "البطارية: ${DateUtils.formatDecimal(balanced.batteryKwh)} kWh",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFFE59E)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Visual solar kit accent banner
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, solar.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_solar_kit),
                        contentDescription = "مكونات المنظومة الشمسية",
                        modifier = Modifier
                            .size(width = 104.dp, height = 66.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "أضف أجهزة العميل بسرعة",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "اختر من القائمة أدناه أو أضف جهازاً مخصصاً بالواط وساعات التشغيل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick-Add Preset Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("إضافة سريعة", style = MaterialTheme.typography.titleMedium)
                TextButton(
                    onClick = { showCustomDialog = true },
                    modifier = Modifier.testTag("add_custom_appliance_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("جهاز مخصص")
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(SolarCalculator.defaultPresets, key = { it.localId }) { preset ->
                    FilterChip(
                        selected = false,
                        onClick = { onAddPreset(preset) },
                        label = {
                            Text("${preset.nameAr} (${preset.watts}W)", style = MaterialTheme.typography.labelMedium)
                        },
                        leadingIcon = {
                            Icon(
                                applianceIcon(preset.iconType),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            iconColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = solar.cardBorder
                        ),
                        modifier = Modifier.testTag("preset_${preset.localId}")
                    )
                }
            }
        }

        // Appliances Header
        item {
            Text(
                "الأجهزة المختارة (${calcState.appliances.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (calcState.appliances.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "لم تتم إضافة أي أجهزة بعد. اضغط على أي جهاز من الشريط أعلاه للبدء بحساب المنظومة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(calcState.appliances, key = { it.localId }) { item ->
                ApplianceItemCard(
                    item = item,
                    onQtyChange = { delta -> onQtyChange(item.localId, delta) },
                    onHoursChange = { delta -> onHoursChange(item.localId, delta) },
                    onRemove = { onRemove(item.localId) }
                )
            }
        }

        // Primary CTA -> Proposals
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onGoToProposals,
                enabled = calcState.appliances.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("go_to_proposals_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("عرض الباقات المقترحة (3 خيارات)", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCustomDialog) {
        CustomApplianceDialog(
            onDismiss = { showCustomDialog = false },
            onAdd = { name, watts, qty, hours, surge ->
                onAddCustom(name, watts, qty, hours, surge)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun ApplianceItemCard(
    item: ApplianceLoadItem,
    onQtyChange: (Int) -> Unit,
    onHoursChange: (Double) -> Unit,
    onRemove: () -> Unit
) {
    val solar = LocalSolarColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, solar.cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        applianceIcon(item.iconType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.nameAr, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${item.watts}W للجهاز",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "• ${DateUtils.formatMoney(item.dailyWh)} Wh/يوم",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (item.surgeFactor > 1.3) {
                            Surface(
                                color = solar.warningContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    "تيار إقلاع",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = solar.onWarningContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "حذف ${item.nameAr}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepperControl(
                    label = "العدد",
                    value = "${item.quantity}",
                    onMinus = { onQtyChange(-1) },
                    onPlus = { onQtyChange(1) }
                )
                StepperControl(
                    label = "ساعات/يوم",
                    value = DateUtils.formatDecimal(item.hoursPerDay),
                    onMinus = { onHoursChange(-0.5) },
                    onPlus = { onHoursChange(0.5) }
                )
            }
        }
    }
}

@Composable
private fun StepperControl(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 4.dp)
    ) {
        IconButton(
            onClick = onMinus,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص $label", modifier = Modifier.size(18.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.Bold
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(
            onClick = onPlus,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "زيادة $label", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CustomApplianceDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Int, Int, Double, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var watts by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var hours by remember { mutableStateOf("4") }
    var inductive by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة جهاز مخصص") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الجهاز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_appliance_name")
                )
                OutlinedTextField(
                    value = watts,
                    onValueChange = { watts = it.filter { c -> c.isDigit() } },
                    label = { Text("القدرة (واط)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("custom_appliance_watts")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it.filter { c -> c.isDigit() } },
                        label = { Text("العدد") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it },
                        label = { Text("ساعات التشغيل") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                FilterChip(
                    selected = inductive,
                    onClick = { inductive = !inductive },
                    label = { Text("يحتوي على محرك/ضاغط (تيار إقلاع عالٍ)") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = watts.toIntOrNull() ?: 0
                    val q = qty.toIntOrNull() ?: 1
                    val h = hours.toDoubleOrNull() ?: 4.0
                    if (name.isNotBlank() && w > 0) {
                        onAdd(name, w, q, h, if (inductive) 2.2 else 1.0)
                    }
                },
                modifier = Modifier.testTag("confirm_custom_appliance_button")
            ) {
                Text("إضافة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
