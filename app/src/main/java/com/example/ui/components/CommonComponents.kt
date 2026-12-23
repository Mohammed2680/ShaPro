package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WindPower
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import com.example.R
import com.example.model.ApplianceIconType
import com.example.model.LithiumComparison
import com.example.model.PackageTier
import com.example.model.ShopProfile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSolarColors
import com.example.util.DateUtils
import com.example.viewmodel.SyncBadgeState

fun applianceIcon(type: ApplianceIconType): ImageVector = when (type) {
    ApplianceIconType.AC -> Icons.Rounded.WindPower
    ApplianceIconType.FRIDGE, ApplianceIconType.FREEZER -> Icons.Rounded.Kitchen
    ApplianceIconType.LIGHT -> Icons.Rounded.Lightbulb
    ApplianceIconType.TV -> Icons.Rounded.Tv
    ApplianceIconType.WASHER -> Icons.Rounded.LocalLaundryService
    ApplianceIconType.FAN -> Icons.Rounded.WindPower
    ApplianceIconType.PUMP -> Icons.Rounded.WaterDrop
    ApplianceIconType.ROUTER -> Icons.Rounded.Router
    ApplianceIconType.CHARGER -> Icons.Rounded.BatteryChargingFull
    ApplianceIconType.CUSTOM -> Icons.Rounded.Power
}

@Composable
fun SyncStatusBadge(state: SyncBadgeState, modifier: Modifier = Modifier) {
    val solar = LocalSolarColors.current
    val (bg, fg, icon, label) = when {
        state.hasPendingWrites -> Quad(
            solar.warningContainer,
            solar.onWarningContainer,
            Icons.Outlined.Sync,
            "جارٍ المزامنة"
        )
        state.fromCache -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.CloudOff,
            "وضع دون إنترنت"
        )
        else -> Quad(
            solar.successContainer,
            solar.onSuccessContainer,
            Icons.Outlined.CloudDone,
            "متزامن"
        )
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun TierBadge(tier: PackageTier, modifier: Modifier = Modifier) {
    val solar = LocalSolarColors.current
    val (bg, fg) = when (tier) {
        PackageTier.ECONOMY -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        PackageTier.BALANCED -> solar.warningContainer to solar.onWarningContainer
        PackageTier.PREMIUM -> solar.successContainer to solar.onSuccessContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = tier.labelAr,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MetricColumn(
    label: String,
    value: String,
    unit: String,
    valueColor: Color = MaterialTheme.colorScheme.onPrimary,
    labelColor: Color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall,
            color = valueColor.copy(alpha = 0.85f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LithiumComparisonCard(
    comparison: LithiumComparison,
    currency: String,
    modifier: Modifier = Modifier
) {
    val solar = LocalSolarColors.current
    val maxCost = maxOf(comparison.lithiumTenYearCost, comparison.leadAcidTenYearCost, 1.0)
    val lithiumColor = solar.success
    val leadColor = MaterialTheme.colorScheme.outline

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, solar.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(solar.successContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = solar.success,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        "ليثيوم LiFePO4 مقابل البطارية العادية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "مقارنة التكلفة الحقيقية خلال 10 سنوات والعمر الافتراضي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Lithium Bar
            ComparisonBarRow(
                label = "ليثيوم (10 سنوات • بدون استبدال)",
                valueText = "${DateUtils.formatMoney(comparison.lithiumTenYearCost)} $currency",
                fraction = (comparison.lithiumTenYearCost / maxCost).toFloat(),
                barColor = lithiumColor
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Lead-Acid Bar
            ComparisonBarRow(
                label = "عادية جل/أسيد (${comparison.leadAcidReplacementsInTenYears + 1} طقم خلال 10 سنوات)",
                valueText = "${DateUtils.formatMoney(comparison.leadAcidTenYearCost)} $currency",
                fraction = (comparison.leadAcidTenYearCost / maxCost).toFloat(),
                barColor = leadColor
            )

            Spacer(modifier = Modifier.height(14.dp))
            if (comparison.tenYearSavingsWithLithium > 0) {
                Surface(
                    color = solar.successContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = solar.success,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "توفير الليثيوم على المدى الطويل: ${DateUtils.formatMoney(comparison.tenYearSavingsWithLithium)} $currency",
                            style = MaterialTheme.typography.labelLarge,
                            color = solar.onSuccessContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = solar.cardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ComparisonStatMini("دورات الشحن", "${comparison.lithiumCycles}", "${comparison.leadAcidCycles}")
                ComparisonStatMini("العمر", "${comparison.lithiumLifespanYears} سنوات", "${comparison.leadAcidLifespanYears} سنوات")
                ComparisonStatMini("الكفاءة", "${comparison.lithiumEfficiencyPct}%", "${comparison.leadAcidEfficiencyPct}%")
                ComparisonStatMini("عمق التفريغ", "${comparison.lithiumUsableDodPct}%", "${comparison.leadAcidUsableDodPct}%")
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
            val fillWidth = (size.width * fraction.coerceIn(0.08f, 1f))
            drawRoundRect(color = barColor, size = Size(fillWidth, size.height), cornerRadius = radius)
        }
    }
}

@Composable
private fun ComparisonStatMini(title: String, lithiumVal: String, leadVal: String) {
    val solar = LocalSolarColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(lithiumVal, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = solar.success)
        Text(leadVal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EmptyStateIllustration(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_warranty),
            contentDescription = title,
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(20.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopProfileSheet(
    currentProfile: ShopProfile,
    quotesCount: Int,
    clientsCount: Int,
    logsCount: Int,
    inventoryCount: Int = 0,
    onLogoChanged: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (ShopProfile) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var shopName by remember(currentProfile) { mutableStateOf(currentProfile.shopName) }
    var phone by remember(currentProfile) { mutableStateOf(currentProfile.phone) }
    var city by remember(currentProfile) { mutableStateOf(currentProfile.city) }
    var currency by remember(currentProfile) { mutableStateOf(currentProfile.currency.ifBlank { "ر.س" }) }
    var sunHours by remember(currentProfile) { mutableStateOf(DateUtils.formatDecimal(currentProfile.peakSunHours)) }
    var warrantyMonths by remember(currentProfile) { mutableStateOf(currentProfile.defaultWarrantyMonths.toString()) }
    var terms by remember(currentProfile) { mutableStateOf(currentProfile.defaultTerms) }
    var logoBitmap by remember { mutableStateOf(loadShopLogoBitmap(context)) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = saveShopLogoFromUri(context, uri)
            if (saved != null) {
                logoBitmap = saved
                onLogoChanged()
                Toast.makeText(context, "تم حفظ شعار المحل", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "تعذر قراءة الصورة المختارة", Toast.LENGTH_SHORT).show()
            }
        }
    }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("هوية المحل والإعدادات", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                "تظهر هذه البيانات تلقائياً في عروض السعر وملفات PDF ورسائل الواتساب.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Optional Shop Logo Picker (zero-permission Android Photo Picker)
            val solarLogo = LocalSolarColors.current
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, solarLogo.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = logoBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "شعار المحل",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(50.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.WbSunny,
                                contentDescription = "شعار افتراضي",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("شعار المحل (اختياري)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "يُطبع في رأس عرض السعر PDF والصورة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("pick_shop_logo_button")
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (logoBitmap == null) "اختيار" else "تغيير")
                        }
                        if (logoBitmap != null) {
                            TextButton(
                                onClick = {
                                    deleteShopLogo(context)
                                    logoBitmap = null
                                    onLogoChanged()
                                },
                                modifier = Modifier.testTag("remove_shop_logo_button")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "إزالة الشعار",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("اسم المحل / المؤسسة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("shop_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم التواصل") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("المدينة") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it.take(8) },
                    label = { Text("العملة") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sunHours,
                    onValueChange = { sunHours = it },
                    label = { Text("ساعات الذروة الشمسية") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = warrantyMonths,
                    onValueChange = { warrantyMonths = it.filter { ch -> ch.isDigit() } },
                    label = { Text("الضمان (شهر)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = terms,
                onValueChange = { terms = it },
                label = { Text("شروط التركيب والضمان الافتراضية") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            // Active Firebase Free Tier (Spark) card with live usage summary
            val solar = LocalSolarColors.current
            Surface(
                color = solar.successContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, solar.success.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = solar.success,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                "الباقة المجانية مفعّلة (Spark)",
                                style = MaterialTheme.typography.titleSmall,
                                color = solar.onSuccessContainer
                            )
                        }
                        Surface(
                            color = solar.success,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "مجانية",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        "التخزين السحابي والمزامنة والعمل دون إنترنت مفعّلة مؤقتاً على باقة Firebase المجانية بدون رسوم أو بطاقة دفع.",
                        style = MaterialTheme.typography.bodySmall,
                        color = solar.onSuccessContainer.copy(alpha = 0.88f)
                    )
                    HorizontalDivider(color = solar.success.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricColumn(
                            label = "عروض",
                            value = "$quotesCount",
                            unit = "عرض",
                            valueColor = solar.onSuccessContainer,
                            labelColor = solar.onSuccessContainer.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                        MetricColumn(
                            label = "العملاء",
                            value = "$clientsCount",
                            unit = "منظومة",
                            valueColor = solar.onSuccessContainer,
                            labelColor = solar.onSuccessContainer.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                        MetricColumn(
                            label = "المخزون",
                            value = "$inventoryCount",
                            unit = "صنف",
                            valueColor = solar.onSuccessContainer,
                            labelColor = solar.onSuccessContainer.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                        MetricColumn(
                            label = "الصيانة",
                            value = "$logsCount",
                            unit = "سجل",
                            valueColor = solar.onSuccessContainer,
                            labelColor = solar.onSuccessContainer.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (shopName.isNotBlank()) {
                        onSave(
                            currentProfile.copy(
                                shopName = shopName.trim(),
                                phone = phone.trim(),
                                city = city.trim(),
                                currency = currency.trim().ifEmpty { "ر.س" },
                                peakSunHours = sunHours.toDoubleOrNull()?.coerceIn(2.5, 9.0) ?: 5.5,
                                defaultWarrantyMonths = warrantyMonths.toLongOrNull()?.coerceIn(1L, 240L) ?: 24L,
                                defaultTerms = terms.trim()
                            )
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_shop_profile_button")
            ) {
                Text("حفظ إعدادات المحل")
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
            ) {
                Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

fun loadShopLogoBitmap(context: Context): Bitmap? {
    val file = File(context.filesDir, "shop_logo.png")
    if (!file.exists()) return null
    return try {
        BitmapFactory.decodeFile(file.absolutePath)
    } catch (_: Exception) {
        null
    }
}

private fun saveShopLogoFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val original = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null
        val maxDim = 512
        val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(original, targetW, targetH, true).also {
                if (it !== original) original.recycle()
            }
        } else {
            original
        }
        val outFile = File(context.filesDir, "shop_logo.png")
        FileOutputStream(outFile).use { out ->
            resized.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        resized
    } catch (_: Exception) {
        null
    }
}

private fun deleteShopLogo(context: Context) {
    try {
        val file = File(context.filesDir, "shop_logo.png")
        if (file.exists()) file.delete()
    } catch (_: Exception) {
    }
}

