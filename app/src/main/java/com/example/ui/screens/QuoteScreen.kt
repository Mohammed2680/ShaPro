package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BatteryType
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.model.QuoteStatus
import com.example.model.SavedQuote
import com.example.model.ShopProfile
import com.example.ui.components.TierBadge
import com.example.ui.components.loadShopLogoBitmap
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.util.QuoteShareHelper
import com.example.viewmodel.CalculatorState
import com.example.viewmodel.UiState
import kotlin.math.abs

@Composable
fun QuoteScreen(
    calcState: CalculatorState,
    shop: ShopProfile,
    quotesState: UiState<List<SavedQuote>>,
    inventoryState: UiState<List<InventoryItem>>,
    isSaving: Boolean,
    logoRevision: Int = 0,
    onCustomerChanged: (String, String) -> Unit,
    onPriceOverrideChanged: (Double?) -> Unit,
    onApplyInventoryPrice: (InventoryItem?, InventoryItem?, InventoryItem?, Double) -> Unit,
    onNotesChanged: (String) -> Unit,
    onEditShopProfile: () -> Unit,
    onSaveQuote: (String, Long) -> Unit,
    onUpdateQuoteStatus: (String, QuoteStatus) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onConvertToInstallation: () -> Unit,
    onConvertSavedQuoteToInstallation: (SavedQuote) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val solar = LocalSolarColors.current
    val proposal = calcState.selectedProposal
    val currency = shop.currency.ifBlank { "ر.س" }
    val logoBitmap = remember(logoRevision) { loadShopLogoBitmap(context) }

    val savedCount = (quotesState as? UiState.Success)?.data?.size ?: 0
    val quoteNumber = remember(savedCount) {
        "SP-2026-${(savedCount + 1).toString().padStart(3, '0')}"
    }

    var priceText by remember(calcState.selectedTier, calcState.selectedBatteryType, calcState.summary.dailyEnergyWh) {
        mutableStateOf(calcState.effectiveQuotePrice.toInt().toString())
    }
    // Sync displayed price field when inventory pricing updates quotePriceOverride externally
    LaunchedEffect(calcState.effectiveQuotePrice) {
        val currentNum = priceText.toDoubleOrNull()
        if (currentNum == null || abs(currentNum - calcState.effectiveQuotePrice) > 0.5) {
            priceText = calcState.effectiveQuotePrice.toInt().toString()
        }
    }

    var warrantyText by remember(proposal.warrantyMonths) {
        mutableStateOf(proposal.warrantyMonths.toString())
    }
    val effectiveWarranty = warrantyText.toIntOrNull()?.coerceIn(1, 240) ?: proposal.warrantyMonths
    val effectiveTerms = calcState.quoteNotes.ifBlank { shop.defaultTerms }

    val inventoryItems = (inventoryState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Branded Quotation Preview Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, solar.cardBorder)
            ) {
                Column {
                    // Header with shop branding
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(solar.heroTintStart, solar.heroTintEnd)))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (logoBitmap != null) Color.White else Color(0x33F5B027)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (logoBitmap != null) {
                                        Image(
                                            bitmap = logoBitmap.asImageBitmap(),
                                            contentDescription = "شعار المحل",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    } else {
                                        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color(0xFFF5B027))
                                    }
                                }
                                Column {
                                    Text(shop.shopName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    val meta = listOf(shop.city, shop.phone).filter { it.isNotBlank() }.joinToString(" • ")
                                    Text(
                                        meta.ifBlank { "اضغط تعديل لإضافة بيانات محلك" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Surface(color = Color(0x33FFFFFF), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        quoteNumber,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = Color(0xFFFFE59E),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                TextButton(onClick = onEditShopProfile) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تعديل الشعار", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }

                    // Body itemized breakdown
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تفاصيل العرض المقترح", style = MaterialTheme.typography.titleSmall)
                            TierBadge(proposal.tier)
                        }

                        QuoteRow("الانفرتر", "${DateUtils.formatDecimal(proposal.inverterKw)} ك.و (${proposal.inverterVoltage}V)", "${DateUtils.formatMoney(proposal.inverterPrice)} $currency")
                        QuoteRow("البطارية", proposal.batteryUnitLabel, "${DateUtils.formatMoney(proposal.batteryPrice)} $currency")
                        QuoteRow("الألواح", "${proposal.panelCount} × ${proposal.panelWattsEach}W", "${DateUtils.formatMoney(proposal.panelsPrice)} $currency")
                        QuoteRow("التركيب والملحقات", "هياكل وكوابل وحماية", "${DateUtils.formatMoney(proposal.installationPrice)} $currency")

                        HorizontalDivider(color = solar.cardBorder, modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("الإجمالي النهائي", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "ضمان $effectiveWarranty شهر • بطارية ${proposal.batteryWarrantyMonths} شهر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = solar.success
                                )
                            }
                            Text(
                                "${DateUtils.formatMoney(calcState.effectiveQuotePrice)} $currency",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Optional Inventory Price Linking Card
        if (inventoryItems.isNotEmpty()) {
            item {
                InventoryQuoteLinkCard(
                    inventoryItems = inventoryItems,
                    batteryType = calcState.selectedBatteryType,
                    proposal = proposal,
                    currency = currency,
                    onApply = { inv, bat, pnl ->
                        onApplyInventoryPrice(inv, bat, pnl, proposal.installationPrice)
                    }
                )
            }
        }

        // Customer & Price customization form
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, solar.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بيانات العميل وتخصيص السعر", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = calcState.quoteCustomerName,
                        onValueChange = { onCustomerChanged(it, calcState.quoteCustomerPhone) },
                        label = { Text("اسم العميل *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quote_customer_name_input")
                    )
                    OutlinedTextField(
                        value = calcState.quoteCustomerPhone,
                        onValueChange = { onCustomerChanged(calcState.quoteCustomerName, it) },
                        label = { Text("رقم جوال العميل") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("quote_customer_phone_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                priceText = filtered
                                onPriceOverrideChanged(filtered.toDoubleOrNull())
                            },
                            label = { Text("السعر النهائي ($currency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("quote_price_input")
                        )
                        OutlinedTextField(
                            value = warrantyText,
                            onValueChange = { warrantyText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("ضمان النظام (شهر)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = calcState.quoteNotes,
                        onValueChange = onNotesChanged,
                        label = { Text("شروط أو ملاحظات إضافية (اختياري)") },
                        placeholder = { Text(shop.defaultTerms.take(60)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Action Buttons (WhatsApp / PDF / Save / Convert to Sale)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val name = calcState.quoteCustomerName.trim().ifEmpty { "عميل كريم" }
                            QuoteShareHelper.shareQuotePdf(
                                context = context,
                                shop = shop,
                                quoteNumber = quoteNumber,
                                customerName = name,
                                customerPhone = calcState.quoteCustomerPhone.trim(),
                                proposal = proposal,
                                totalPrice = calcState.effectiveQuotePrice,
                                warrantyMonths = effectiveWarranty,
                                terms = effectiveTerms,
                                peakLoadWatts = calcState.summary.peakRunningWatts,
                                dailyEnergyWh = calcState.summary.dailyEnergyWh
                            )
                        },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("share_pdf_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إرسال PDF")
                    }
                    Button(
                        onClick = {
                            val name = calcState.quoteCustomerName.trim().ifEmpty { "عميل كريم" }
                            val text = QuoteShareHelper.buildWhatsAppQuoteText(
                                shop = shop,
                                quoteNumber = quoteNumber,
                                customerName = name,
                                proposal = proposal,
                                totalPrice = calcState.effectiveQuotePrice,
                                warrantyMonths = effectiveWarranty,
                                terms = effectiveTerms
                            )
                            QuoteShareHelper.shareText(context, text)
                        },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("share_whatsapp_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = solar.success)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("واتساب نص")
                    }
                }

                OutlinedButton(
                    onClick = {
                        val name = calcState.quoteCustomerName.trim().ifEmpty { "عميل كريم" }
                        QuoteShareHelper.shareQuoteImage(
                            context = context,
                            shop = shop,
                            quoteNumber = quoteNumber,
                            customerName = name,
                            customerPhone = calcState.quoteCustomerPhone.trim(),
                            proposal = proposal,
                            totalPrice = calcState.effectiveQuotePrice,
                            warrantyMonths = effectiveWarranty,
                            terms = effectiveTerms,
                            peakLoadWatts = calcState.summary.peakRunningWatts,
                            dailyEnergyWh = calcState.summary.dailyEnergyWh
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_image_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة كصورة للواتساب")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onSaveQuote(quoteNumber, effectiveWarranty.toLong()) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_quote_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ العرض")
                    }
                    Button(
                        onClick = onConvertToInstallation,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("convert_to_warranty_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تسجيل بيع وضمان")
                    }
                }
            }
        }

        // Saved Quotes History
        item {
            Text(
                "العروض المحفوظة",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        when (quotesState) {
            is UiState.Loading -> {
                item {
                    Text(
                        "جارٍ تحميل العروض المحفوظة...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is UiState.Error -> {
                item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            quotesState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (quotesState.data.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "لا توجد عروض محفوظة بعد. أدخل اسم العميل واضغط «حفظ العرض» لحفظه هنا والرجوع إليه في أي وقت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(quotesState.data, key = { it.id }) { quote ->
                        SavedQuoteCard(
                            quote = quote,
                            onStatusChange = { status -> onUpdateQuoteStatus(quote.id, status) },
                            onConvertToSale = { onConvertSavedQuoteToInstallation(quote) },
                            onDelete = { onDeleteQuote(quote.id) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun InventoryQuoteLinkCard(
    inventoryItems: List<InventoryItem>,
    batteryType: BatteryType,
    proposal: com.example.model.SystemProposal,
    currency: String,
    onApply: (InventoryItem?, InventoryItem?, InventoryItem?) -> Unit
) {
    val solar = LocalSolarColors.current
    val inverters = remember(inventoryItems) {
        inventoryItems.filter { InventoryCategory.fromRaw(it.category) == InventoryCategory.INVERTER }
    }
    val batteries = remember(inventoryItems, batteryType) {
        val target = if (batteryType == BatteryType.LITHIUM) InventoryCategory.BATTERY_LITHIUM else InventoryCategory.BATTERY_LEAD
        inventoryItems.filter { InventoryCategory.fromRaw(it.category) == target }
    }
    val panels = remember(inventoryItems) {
        inventoryItems.filter { InventoryCategory.fromRaw(it.category) == InventoryCategory.PANEL }
    }

    var selectedInverter by remember(inverters) { mutableStateOf(inverters.firstOrNull()) }
    var selectedBattery by remember(batteries) { mutableStateOf(batteries.firstOrNull()) }
    var selectedPanel by remember(panels) { mutableStateOf(panels.firstOrNull()) }

    val previewTotal = remember(selectedInverter, selectedBattery, selectedPanel, proposal) {
        val batUnits = proposal.batteryUnitCount.coerceAtLeast(1)
        val pnlUnits = proposal.panelCount.coerceAtLeast(1)
        (selectedInverter?.unitPrice ?: proposal.inverterPrice) +
            ((selectedBattery?.unitPrice ?: (proposal.batteryPrice / batUnits)) * batUnits) +
            ((selectedPanel?.unitPrice ?: (proposal.panelsPrice / pnlUnits)) * pnlUnits) +
            proposal.installationPrice
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, solar.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("ربط العرض بأسعار المخزون", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "اختر الأصناف المتوفرة لتحديث سعر العرض مباشرة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (inverters.isNotEmpty()) {
                InventoryPickerRow("الانفرتر", inverters, selectedInverter, currency) { selectedInverter = it }
            }
            if (batteries.isNotEmpty()) {
                InventoryPickerRow("البطارية (${batteryType.shortLabelAr})", batteries, selectedBattery, currency) { selectedBattery = it }
            }
            if (panels.isNotEmpty()) {
                InventoryPickerRow("الألواح الشمسية", panels, selectedPanel, currency) { selectedPanel = it }
            }

            if (inverters.isEmpty() && batteries.isEmpty() && panels.isEmpty()) {
                Text(
                    "لا توجد انفرترات أو بطاريات أو ألواح مطابقة في المخزون حالياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                OutlinedButton(
                    onClick = { onApply(selectedInverter, selectedBattery, selectedPanel) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_inventory_price_button")
                ) {
                    Text(
                        "تطبيق أسعار المخزون (${DateUtils.formatMoney(previewTotal)} $currency)",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryPickerRow(
    label: String,
    items: List<InventoryItem>,
    selected: InventoryItem?,
    currency: String,
    onSelect: (InventoryItem) -> Unit
) {
    val solar = LocalSolarColors.current
    var expanded by remember { mutableStateOf(false) }
    val lowStock = selected != null && selected.stockQty <= selected.lowStockThreshold

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        selected?.name ?: "استخدام السعر التقديري",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (selected != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${DateUtils.formatMoney(selected.unitPrice)} $currency",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "متوفر: ${selected.stockQty}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lowStock) MaterialTheme.colorScheme.error else solar.success
                        )
                    }
                }
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(item.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${DateUtils.formatMoney(item.unitPrice)} $currency • متوفر: ${item.stockQty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun QuoteRow(title: String, spec: String, price: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(spec, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            price,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SavedQuoteCard(
    quote: SavedQuote,
    onStatusChange: (QuoteStatus) -> Unit,
    onConvertToSale: () -> Unit,
    onDelete: () -> Unit
) {
    val solar = LocalSolarColors.current
    val status = QuoteStatus.fromRaw(quote.status)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, solar.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(quote.customerName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${quote.quoteNumber} • ${QuoteShareHelper.formatPackageTitle(quote.packageTier, quote.batteryType)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${DateUtils.formatMoney(quote.totalPrice)} ${quote.currency}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "انفرتر ${DateUtils.formatDecimal(quote.inverterKw)}kW • بطارية ${DateUtils.formatDecimal(quote.batteryKwh)}kWh • ${quote.panelCount} ألواح",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuoteStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { onStatusChange(st) },
                            label = { Text(st.labelAr, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = if (status == st) {
                                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف العرض", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
            if (status != QuoteStatus.SOLD) {
                TextButton(onClick = onConvertToSale) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تحويل إلى تركيب وضمان")
                }
            }
        }
    }
}
