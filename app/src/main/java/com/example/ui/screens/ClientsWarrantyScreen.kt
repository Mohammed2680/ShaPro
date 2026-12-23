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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BatteryType
import com.example.model.ClientInstallation
import com.example.model.PackageTier
import com.example.model.ServiceLog
import com.example.model.ServiceLogType
import com.example.model.ServiceStatus
import com.example.model.ShopProfile
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.util.QuoteShareHelper
import com.example.viewmodel.UiState

private enum class ClientFilter(val labelAr: String) {
    ALL("الكل"),
    LITHIUM("ليثيوم"),
    LEAD("عادية"),
    EXPIRING("قريب الانتهاء")
}

@Composable
fun ClientsWarrantyScreen(
    installationsState: UiState<List<ClientInstallation>>,
    serviceLogsState: UiState<List<ServiceLog>>,
    shop: ShopProfile,
    pendingPrefill: ClientInstallation?,
    onConsumePrefill: () -> Unit,
    onSaveInstallation: (ClientInstallation) -> Unit,
    onDeleteInstallation: (String) -> Unit,
    onAddServiceLog: (ClientInstallation, ServiceLogType, String, String, Long, ServiceStatus, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ClientFilter.ALL) }
    var editingInstallation by remember { mutableStateOf<ClientInstallation?>(null) }
    var showFormSheet by remember { mutableStateOf(false) }
    var selectedForLog by remember { mutableStateOf<ClientInstallation?>(null) }

    LaunchedEffect(pendingPrefill) {
        if (pendingPrefill != null) {
            editingInstallation = pendingPrefill
            showFormSheet = true
            onConsumePrefill()
        }
    }

    val allLogs = (serviceLogsState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingInstallation = ClientInstallation(city = shop.city)
                    showFormSheet = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("تسجيل عميل وضمان") },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_installation_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث بالاسم أو الجوال أو الرقم التسلسلي...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("clients_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ClientFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.labelAr) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (installationsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(installationsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val filtered = remember(installationsState.data, searchQuery, selectedFilter) {
                        val q = searchQuery.trim().lowercase()
                        installationsState.data.filter { inst ->
                            val matchesSearch = q.isEmpty() ||
                                inst.customerName.lowercase().contains(q) ||
                                inst.customerPhone.lowercase().contains(q) ||
                                inst.inverterSerial.lowercase().contains(q) ||
                                inst.batterySerial.lowercase().contains(q) ||
                                inst.panelsSerial.lowercase().contains(q)
                            val warrantyDays = DateUtils.daysUntil(DateUtils.addMonths(inst.installedAtMillis, inst.warrantyMonths.toInt()))
                            val matchesFilter = when (selectedFilter) {
                                ClientFilter.ALL -> true
                                ClientFilter.LITHIUM -> inst.batteryType == BatteryType.LITHIUM.name
                                ClientFilter.LEAD -> inst.batteryType == BatteryType.LEAD_ACID.name
                                ClientFilter.EXPIRING -> warrantyDays <= 90
                            }
                            matchesSearch && matchesFilter
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateIllustration(
                            title = if (installationsState.data.isEmpty()) "لا يوجد عملاء مسجلون بعد" else "لا توجد نتائج مطابقة",
                            subtitle = "سجّل عملية البيع مع أرقام البطارية والانفرتر والألواح لتتبع الضمان وتاريخ الصيانة.",
                            actionLabel = "تسجيل أول عميل",
                            onAction = {
                                editingInstallation = ClientInstallation(city = shop.city)
                                showFormSheet = true
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { inst ->
                                val clientLogs = allLogs.filter { it.installationId == inst.id }
                                InstallationCard(
                                    installation = inst,
                                    logCount = clientLogs.size,
                                    onOpenLogs = { selectedForLog = inst },
                                    onEdit = {
                                        editingInstallation = inst
                                        showFormSheet = true
                                    },
                                    onShareReminder = {
                                        val warrantyEnd = DateUtils.formatDate(DateUtils.addMonths(inst.installedAtMillis, inst.warrantyMonths.toInt()))
                                        QuoteShareHelper.shareMaintenanceReminder(
                                            context = context,
                                            shop = shop,
                                            installation = inst,
                                            messageType = "نذكركم ببطاقة الضمان الخاصة بكم (سارية حتى $warrantyEnd) وموعد الفحص الدوري القادم بتاريخ ${DateUtils.formatDate(inst.nextMaintenanceMillis)}."
                                        )
                                    },
                                    onDelete = { onDeleteInstallation(inst.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormSheet && editingInstallation != null) {
        InstallationFormSheet(
            initial = editingInstallation!!,
            onDismiss = { showFormSheet = false },
            onSave = { updated ->
                onSaveInstallation(updated)
                showFormSheet = false
            }
        )
    }

    if (selectedForLog != null) {
        val target = selectedForLog!!
        ClientServiceHistorySheet(
            installation = target,
            logs = allLogs.filter { it.installationId == target.id },
            currency = shop.currency.ifBlank { "ر.س" },
            onDismiss = { selectedForLog = null },
            onAddLog = { type, title, details, cost ->
                onAddServiceLog(target, type, title, details, System.currentTimeMillis(), ServiceStatus.COMPLETED, cost)
            }
        )
    }
}

@Composable
private fun InstallationCard(
    installation: ClientInstallation,
    logCount: Int,
    onOpenLogs: () -> Unit,
    onEdit: () -> Unit,
    onShareReminder: () -> Unit,
    onDelete: () -> Unit
) {
    val solar = LocalSolarColors.current
    val warrantyEndMillis = DateUtils.addMonths(installation.installedAtMillis, installation.warrantyMonths.toInt())
    val remainingDays = DateUtils.daysUntil(warrantyEndMillis)
    val warrantyFraction = DateUtils.warrantyProgress(installation.installedAtMillis, installation.warrantyMonths.toInt())
    val batteryAgeMonths = DateUtils.ageInMonths(installation.installedAtMillis)
    val batType = BatteryType.fromRaw(installation.batteryType)
    val barColor = when {
        remainingDays <= 30 -> MaterialTheme.colorScheme.error
        remainingDays <= 90 -> solar.warning
        else -> solar.success
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpenLogs),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, solar.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text(installation.customerName, style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${installation.customerPhone}${if (installation.city.isNotBlank()) " • ${installation.city}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    color = if (batType == BatteryType.LITHIUM) solar.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        batType.shortLabelAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (batType == BatteryType.LITHIUM) solar.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(installation.systemSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)

            // Serial numbers chip row
            val serials = listOfNotNull(
                installation.inverterSerial.takeIf { it.isNotBlank() }?.let { "انفرتر: $it" },
                installation.batterySerial.takeIf { it.isNotBlank() }?.let { "بطارية: $it" },
                installation.panelsSerial.takeIf { it.isNotBlank() }?.let { "ألواح: $it" }
            )
            if (serials.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("الأرقام التسلسلية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        serials.forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Warranty Progress
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "الضمان ينتهي: ${DateUtils.formatDate(warrantyEndMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (remainingDays < 0) "منتهي" else "متبقي $remainingDays يوم",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = barColor
                    )
                }
                LinearProgressIndicator(
                    progress = { warrantyFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(13.dp), tint = solar.success)
                        Text("عمر البطارية: $batteryAgeMonths شهر", style = MaterialTheme.typography.labelSmall)
                    }
                    Text("الزيارات: $logCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            HorizontalDivider(color = solar.cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onOpenLogs) {
                        Icon(Icons.Outlined.Build, contentDescription = "سجل الصيانة والأعطال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onShareReminder) {
                        Icon(Icons.Outlined.Share, contentDescription = "إرسال تذكير واتساب", tint = solar.success, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "تعديل البيانات", modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف العميل", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstallationFormSheet(
    initial: ClientInstallation,
    onDismiss: () -> Unit,
    onSave: (ClientInstallation) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial.customerName) }
    var phone by remember { mutableStateOf(initial.customerPhone) }
    var city by remember { mutableStateOf(initial.city) }
    var summary by remember { mutableStateOf(initial.systemSummary) }
    var batteryType by remember { mutableStateOf(BatteryType.fromRaw(initial.batteryType)) }
    var invSerial by remember { mutableStateOf(initial.inverterSerial) }
    var batSerial by remember { mutableStateOf(initial.batterySerial) }
    var pnlSerial by remember { mutableStateOf(initial.panelsSerial) }
    var warrantyMonths by remember { mutableStateOf(initial.warrantyMonths.toString()) }
    var batWarrantyMonths by remember { mutableStateOf(initial.batteryWarrantyMonths.toString()) }
    var notes by remember { mutableStateOf(initial.notes) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (initial.id.isBlank()) "تسجيل بيع وضمان جديد" else "تعديل بيانات العميل والضمان",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم العميل *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("inst_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الجوال *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f).testTag("inst_phone_input")
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("المدينة") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("ملخص المنظومة *") },
                placeholder = { Text("مثال: انفرتر 5kW + بطارية ليثيوم 10kWh + 6 ألواح") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("inst_summary_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BatteryType.entries.forEach { t ->
                    FilterChip(
                        selected = batteryType == t,
                        onClick = { batteryType = t },
                        label = { Text(t.shortLabelAr) }
                    )
                }
            }
            OutlinedTextField(
                value = invSerial,
                onValueChange = { invSerial = it },
                label = { Text("الرقم التسلسلي للانفرتر") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = batSerial,
                onValueChange = { batSerial = it },
                label = { Text("الرقم التسلسلي للبطارية") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pnlSerial,
                onValueChange = { pnlSerial = it },
                label = { Text("أرقام / دفعة الألواح الشمسية") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = warrantyMonths,
                    onValueChange = { warrantyMonths = it.filter { c -> c.isDigit() } },
                    label = { Text("ضمان النظام (شهر)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = batWarrantyMonths,
                    onValueChange = { batWarrantyMonths = it.filter { c -> c.isDigit() } },
                    label = { Text("ضمان البطارية (شهر)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات التركيب") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank() && summary.isNotBlank()) {
                        onSave(
                            initial.copy(
                                customerName = name.trim(),
                                customerPhone = phone.trim(),
                                city = city.trim(),
                                systemSummary = summary.trim(),
                                packageTier = PackageTier.fromRaw(initial.packageTier).name,
                                batteryType = batteryType.name,
                                inverterSerial = invSerial.trim(),
                                batterySerial = batSerial.trim(),
                                panelsSerial = pnlSerial.trim(),
                                warrantyMonths = warrantyMonths.toLongOrNull()?.coerceIn(1L, 240L) ?: 24L,
                                batteryWarrantyMonths = batWarrantyMonths.toLongOrNull()?.coerceIn(1L, 240L) ?: 60L,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && phone.isNotBlank() && summary.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_installation_button")
            ) {
                Text("حفظ بطاقة العميل والضمان")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientServiceHistorySheet(
    installation: ClientInstallation,
    logs: List<ServiceLog>,
    currency: String,
    onDismiss: () -> Unit,
    onAddLog: (ServiceLogType, String, String, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val solar = LocalSolarColors.current
    var logType by remember { mutableStateOf(ServiceLogType.MAINTENANCE) }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("0") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("سجل الأعطال والزيارات", style = MaterialTheme.typography.titleLarge)
                    Text(installation.customerName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Quick add log form
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إضافة زيارة صيانة أو عطل", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ServiceLogType.entries.forEach { t ->
                            FilterChip(
                                selected = logType == t,
                                onClick = { logType = t },
                                label = { Text(t.labelAr, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("العنوان (مثال: تنظيف ألواح / فحص انفرتر)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = details,
                            onValueChange = { details = it },
                            label = { Text("التفاصيل") },
                            modifier = Modifier.weight(1.7f)
                        )
                        OutlinedTextField(
                            value = cost,
                            onValueChange = { cost = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("التكلفة") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (title.isNotBlank()) {
                                onAddLog(logType, title.trim(), details.trim(), cost.toDoubleOrNull() ?: 0.0)
                                title = ""
                                details = ""
                                cost = "0"
                            }
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إضافة إلى سجل العميل")
                    }
                }
            }

            if (logs.isEmpty()) {
                Text(
                    "لا توجد زيارات أو أعطال مسجلة لهذا العميل بعد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                logs.forEach { log ->
                    val lt = ServiceLogType.fromRaw(log.logType)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, solar.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    lt.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (lt == ServiceLogType.FAULT) MaterialTheme.colorScheme.error else solar.success
                                )
                            }
                            if (log.details.isNotBlank()) {
                                Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(DateUtils.formatDate(log.visitDateMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${DateUtils.formatMoney(log.cost)} $currency", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
