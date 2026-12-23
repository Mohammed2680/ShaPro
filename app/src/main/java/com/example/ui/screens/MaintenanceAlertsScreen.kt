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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BatteryType
import com.example.model.ClientInstallation
import com.example.model.ServiceLog
import com.example.model.ServiceLogType
import com.example.model.ServiceStatus
import com.example.model.ShopProfile
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.MetricColumn
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.util.QuoteShareHelper
import com.example.viewmodel.UiState

private enum class AlertKind { MAINTENANCE, WARRANTY, BATTERY_AGE }

private data class SmartAlert(
    val id: String,
    val installation: ClientInstallation,
    val kind: AlertKind,
    val title: String,
    val description: String,
    val urgencyDays: Int,
    val isUrgent: Boolean
)

@Composable
fun MaintenanceAlertsScreen(
    installationsState: UiState<List<ClientInstallation>>,
    serviceLogsState: UiState<List<ServiceLog>>,
    shop: ShopProfile,
    onCompleteMaintenance: (ClientInstallation) -> Unit,
    onMarkLogCompleted: (String) -> Unit,
    onGoToClients: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val solar = LocalSolarColors.current
    val installations = (installationsState as? UiState.Success)?.data ?: emptyList()
    val serviceLogs = (serviceLogsState as? UiState.Success)?.data ?: emptyList()

    val alerts = remember(installations) {
        buildList {
            installations.forEach { inst ->
                val maintDays = DateUtils.daysUntil(inst.nextMaintenanceMillis)
                if (maintDays <= 60) {
                    add(
                        SmartAlert(
                            id = "maint_${inst.id}",
                            installation = inst,
                            kind = AlertKind.MAINTENANCE,
                            title = if (maintDays < 0) "صيانة دورية متأخرة" else "موعد صيانة دورية قريب",
                            description = "العميل ${inst.customerName} — ${DateUtils.remainingLabel(maintDays)} (${DateUtils.formatDate(inst.nextMaintenanceMillis)})",
                            urgencyDays = maintDays,
                            isUrgent = maintDays <= 7
                        )
                    )
                }

                val warrantyEnd = DateUtils.addMonths(inst.installedAtMillis, inst.warrantyMonths.toInt())
                val wDays = DateUtils.daysUntil(warrantyEnd)
                if (wDays <= 60) {
                    add(
                        SmartAlert(
                            id = "war_${inst.id}",
                            installation = inst,
                            kind = AlertKind.WARRANTY,
                            title = if (wDays < 0) "انتهى ضمان المنظومة" else "الضمان يقترب من الانتهاء",
                            description = "ينتهي في ${DateUtils.formatDate(warrantyEnd)} (${DateUtils.remainingLabel(wDays)})",
                            urgencyDays = wDays,
                            isUrgent = wDays <= 14
                        )
                    )
                }

                val batType = BatteryType.fromRaw(inst.batteryType)
                val ageMonths = DateUtils.ageInMonths(inst.installedAtMillis)
                val thresholdMonths = if (batType == BatteryType.LITHIUM) 60 else 20
                if (ageMonths >= thresholdMonths) {
                    add(
                        SmartAlert(
                            id = "bat_${inst.id}",
                            installation = inst,
                            kind = AlertKind.BATTERY_AGE,
                            title = "فحص عمر البطارية (${batType.shortLabelAr})",
                            description = "مر $ageMonths شهر على التركيب — يُنصح بفحص السعة والجهد واقتراح ترقية ليثيوم.",
                            urgencyDays = 0,
                            isUrgent = batType == BatteryType.LEAD_ACID && ageMonths >= 24
                        )
                    )
                }
            }
        }.sortedBy { it.urgencyDays }
    }

    val urgentCount = alerts.count { it.isUrgent }
    val soonCount = alerts.count { !it.isUrgent }
    val scheduledLogs = serviceLogs.filter { it.status == ServiceStatus.SCHEDULED.name }
    val completedLogs = serviceLogs.filter { it.status == ServiceStatus.COMPLETED.name }.take(8)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary KPI banner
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
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color(0xFFFFD166))
                            Text("مركز تنبيهات الصيانة والضمان", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            MetricColumn("تنبيهات عاجلة", "$urgentCount", "تحتاج متابعة", valueColor = Color(0xFFFF9B8F), modifier = Modifier.weight(1f))
                            MetricColumn("تنبيهات قريبة", "$soonCount", "خلال 60 يوم", valueColor = Color(0xFFFFD166), modifier = Modifier.weight(1f))
                            MetricColumn("إجمالي العملاء", "${installations.size}", "منظومة نشطة", valueColor = Color(0xFF6EF2BE), modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (installations.isEmpty()) {
            item {
                EmptyStateIllustration(
                    title = "لا توجد تنبيهات صيانة حالياً",
                    subtitle = "عند تسجيل أول عميل وتاريخ تركيبه، سيُنشئ التطبيق تنبيهات الصيانة والضمان وعمر البطارية تلقائياً.",
                    actionLabel = "إضافة عميل جديد",
                    onAction = onGoToClients
                )
            }
        } else if (alerts.isEmpty()) {
            item {
                Surface(
                    color = solar.successContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = solar.success, modifier = Modifier.size(28.dp))
                        Column {
                            Text("كل المنظومات في حالة ممتازة", style = MaterialTheme.typography.titleSmall, color = solar.onSuccessContainer)
                            Text("لا توجد صيانات مستحقة أو ضمانات قريبة الانتهاء خلال الـ 60 يوماً القادمة.", style = MaterialTheme.typography.bodySmall, color = solar.onSuccessContainer)
                        }
                    }
                }
            }
        } else {
            item {
                Text("التنبيهات النشطة (${alerts.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(alerts, key = { it.id }) { alert ->
                AlertCard(
                    alert = alert,
                    onComplete = { onCompleteMaintenance(alert.installation) },
                    onWhatsApp = {
                        val msg = when (alert.kind) {
                            AlertKind.MAINTENANCE -> "نود تذكيركم بموعد الصيانة الدورية لمنظومتكم الشمسية لضمان أعلى كفاءة إنتاجية."
                            AlertKind.WARRANTY -> "نحيطكم علماً بأن ضمان منظومتكم الشمسية يقترب من نهايته. يسعدنا جدولة فحص شامل قبل انتهاء الضمان."
                            AlertKind.BATTERY_AGE -> "مر وقت طويل على تشغيل البطارية. ننصح بفحص كفاءتها ومعرفة خيارات الترقية لبطاريات الليثيوم."
                        }
                        QuoteShareHelper.shareMaintenanceReminder(context, shop, alert.installation, msg)
                    }
                )
            }
        }

        if (scheduledLogs.isNotEmpty()) {
            item {
                Text("زيارات مجدولة (${scheduledLogs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
            }
            items(scheduledLogs, key = { it.id }) { log ->
                ServiceLogRow(
                    log = log,
                    currency = shop.currency.ifBlank { "ر.س" },
                    onMarkDone = { onMarkLogCompleted(log.id) }
                )
            }
        }

        if (completedLogs.isNotEmpty()) {
            item {
                Text("آخر زيارات الصيانة والأعطال", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
            }
            items(completedLogs, key = { it.id }) { log ->
                ServiceLogRow(log = log, currency = shop.currency.ifBlank { "ر.س" }, onMarkDone = null)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AlertCard(
    alert: SmartAlert,
    onComplete: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val solar = LocalSolarColors.current
    val styleTriple: Triple<Color, Color, ImageVector> = when {
        alert.kind == AlertKind.BATTERY_AGE -> Triple(solar.warningContainer, solar.onWarningContainer, Icons.Rounded.BatteryAlert)
        alert.kind == AlertKind.WARRANTY -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Icons.Rounded.VerifiedUser)
        alert.isUrgent -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Rounded.Warning)
        else -> Triple(solar.warningContainer, solar.onWarningContainer, Icons.Rounded.Build)
    }
    val (bg, fg, icon) = styleTriple

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (alert.isUrgent) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else solar.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(alert.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (alert.kind == AlertKind.MAINTENANCE) {
                    Button(
                        onClick = onComplete,
                        modifier = Modifier.weight(1f).testTag("complete_maintenance_${alert.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = solar.success)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تمت الصيانة")
                    }
                }
                OutlinedButton(
                    onClick = onWhatsApp,
                    modifier = Modifier.weight(1f).testTag("remind_whatsapp_${alert.id}")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تذكير واتساب")
                }
            }
        }
    }
}

@Composable
private fun ServiceLogRow(
    log: ServiceLog,
    currency: String,
    onMarkDone: (() -> Unit)?
) {
    val solar = LocalSolarColors.current
    val lt = ServiceLogType.fromRaw(log.logType)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, solar.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (lt == ServiceLogType.FAULT) MaterialTheme.colorScheme.errorContainer else solar.successContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (lt == ServiceLogType.FAULT) Icons.Rounded.Warning else Icons.Rounded.Build,
                    contentDescription = null,
                    tint = if (lt == ServiceLogType.FAULT) MaterialTheme.colorScheme.error else solar.success,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("${log.customerName} — ${log.title}", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${lt.labelAr} • ${DateUtils.formatDate(log.visitDateMillis)}${if (log.cost > 0) " • ${DateUtils.formatMoney(log.cost)} $currency" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onMarkDone != null) {
                OutlinedButton(onClick = onMarkDone) {
                    Text("إتمام", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
