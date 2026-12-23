package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.MetricColumn
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.viewmodel.UiState

@Composable
fun InventoryScreen(
    inventoryState: UiState<List<InventoryItem>>,
    currency: String,
    isSaving: Boolean,
    onSaveItem: (InventoryItem) -> Unit,
    onAdjustStock: (InventoryItem, Long) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSeedStarters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val solar = LocalSolarColors.current
    var selectedCategory by remember { mutableStateOf<InventoryCategory?>(null) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingItem = InventoryItem(category = selectedCategory?.name ?: InventoryCategory.PANEL.name)
                    showForm = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("إضافة صنف") },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_inventory_fab")
            )
        }
    ) { innerPadding ->
        when (inventoryState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(inventoryState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val allItems = inventoryState.data
                val filtered = remember(allItems, selectedCategory) {
                    if (selectedCategory == null) allItems
                    else allItems.filter { it.category == selectedCategory!!.name }
                }
                val totalValue = remember(allItems) { allItems.sumOf { it.unitPrice * it.stockQty } }
                val lowStockCount = remember(allItems) { allItems.count { it.stockQty <= it.lowStockThreshold } }
                val totalUnits = remember(allItems) { allItems.sumOf { it.stockQty } }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding()),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(solar.heroTintStart, solar.heroTintEnd)))
                                    .padding(18.dp)
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = Color(0xFFFFD166))
                                        Text("ملخص مخزون المحل", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        MetricColumn("قيمة البيع", DateUtils.formatMoney(totalValue), currency, valueColor = Color(0xFF6EF2BE), modifier = Modifier.weight(1f))
                                        MetricColumn("إجمالي القطع", "$totalUnits", "قطعة", valueColor = Color.White, modifier = Modifier.weight(1f))
                                        MetricColumn("مخزون منخفض", "$lowStockCount", "صنف", valueColor = if (lowStockCount > 0) Color(0xFFFF9B8F) else Color(0xFFFFD166), modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("الكل (${allItems.size})") }
                                )
                            }
                            items(InventoryCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.labelAr) }
                                )
                            }
                        }
                    }

                    if (allItems.isEmpty()) {
                        item {
                            EmptyStateIllustration(
                                title = "المخزون فارغ حالياً",
                                subtitle = "أضف الانفرترات والبطاريات والألواح وأسعارها لربطها مباشرة بعروض السعر وتقارير الأرباح.",
                                actionLabel = if (isSaving) "جارٍ الإضافة..." else "تعبئة أصناف قياسية (6 أصناف)",
                                onAction = { if (!isSaving) onSeedStarters() }
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "لا توجد أصناف ضمن هذه الفئة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            InventoryItemCard(
                                item = item,
                                currency = currency,
                                onMinus = { onAdjustStock(item, -1L) },
                                onPlus = { onAdjustStock(item, 1L) },
                                onEdit = {
                                    editingItem = item
                                    showForm = true
                                },
                                onDelete = { onDeleteItem(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm && editingItem != null) {
        InventoryFormSheet(
            initial = editingItem!!,
            currency = currency,
            onDismiss = { showForm = false },
            onSave = { updated ->
                onSaveItem(updated)
                showForm = false
            }
        )
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    currency: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val solar = LocalSolarColors.current
    val cat = InventoryCategory.fromRaw(item.category)
    val lowStock = item.stockQty <= item.lowStockThreshold
    val profit = (item.unitPrice - item.costPrice).coerceAtLeast(0.0)
    val catIcon = when (cat) {
        InventoryCategory.INVERTER -> Icons.Rounded.Bolt
        InventoryCategory.BATTERY_LITHIUM, InventoryCategory.BATTERY_LEAD -> Icons.Rounded.BatteryChargingFull
        InventoryCategory.PANEL -> Icons.Rounded.SolarPower
        InventoryCategory.ACCESSORY -> Icons.Rounded.Build
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (lowStock) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else solar.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(catIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val meta = listOf(cat.labelAr, item.brand, item.specSummary).filter { it.isNotBlank() }.joinToString(" • ")
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (lowStock) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(13.dp))
                            Text("منخفض", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(
                        "${DateUtils.formatMoney(item.unitPrice)} $currency",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "التكلفة: ${DateUtils.formatMoney(item.costPrice)} • ربح: ${DateUtils.formatMoney(profit)} $currency",
                        style = MaterialTheme.typography.labelSmall,
                        color = solar.success
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                ) {
                    IconButton(onClick = onMinus, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Remove, contentDescription = "إنقاص الكمية", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        "${item.stockQty}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(onClick = onPlus, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Add, contentDescription = "زيادة الكمية", modifier = Modifier.size(18.dp))
                    }
                }
            }

            HorizontalDivider(color = solar.cardBorder)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("الضمان: ${item.warrantyMonths} شهر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "تعديل الصنف", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الصنف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventoryFormSheet(
    initial: InventoryItem,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(InventoryCategory.fromRaw(initial.category)) }
    var brand by remember { mutableStateOf(initial.brand) }
    var spec by remember { mutableStateOf(initial.specSummary) }
    var sellPrice by remember { mutableStateOf(if (initial.unitPrice > 0) initial.unitPrice.toInt().toString() else "") }
    var costPrice by remember { mutableStateOf(if (initial.costPrice > 0) initial.costPrice.toInt().toString() else "") }
    var stockQty by remember { mutableStateOf(initial.stockQty.toString()) }
    var threshold by remember { mutableStateOf(initial.lowStockThreshold.toString()) }
    var warranty by remember { mutableStateOf(initial.warrantyMonths.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (initial.id.isBlank()) "إضافة صنف للمخزون" else "تعديل الصنف", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم الصنف *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("inv_name_input")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(InventoryCategory.entries) { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.labelAr, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("الماركة") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("المواصفات المختصرة") }, singleLine = true, modifier = Modifier.weight(1.3f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = sellPrice,
                    onValueChange = { sellPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("سعر البيع ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costPrice,
                    onValueChange = { costPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("سعر التكلفة") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stockQty,
                    onValueChange = { stockQty = it.filter { c -> c.isDigit() } },
                    label = { Text("الكمية") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = threshold,
                    onValueChange = { threshold = it.filter { c -> c.isDigit() } },
                    label = { Text("حد التنبيه") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = warranty,
                    onValueChange = { warranty = it.filter { c -> c.isDigit() } },
                    label = { Text("الضمان/شهر") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                category = category.name,
                                brand = brand.trim(),
                                specSummary = spec.trim(),
                                unitPrice = sellPrice.toDoubleOrNull() ?: 0.0,
                                costPrice = costPrice.toDoubleOrNull() ?: 0.0,
                                stockQty = stockQty.toLongOrNull() ?: 0L,
                                lowStockThreshold = threshold.toLongOrNull() ?: 2L,
                                warrantyMonths = warranty.toLongOrNull() ?: 12L
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_inventory_button")
            ) {
                Text("حفظ الصنف")
            }
        }
    }
}
