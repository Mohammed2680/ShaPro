package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PackageTier(val labelAr: String, val subtitleAr: String) {
    ECONOMY("اقتصادية", "تغطية الأساسيات بأقل تكلفة"),
    BALANCED("متوازنة", "أفضل توازن بين الأداء والسعر"),
    PREMIUM("قوية", "استقلالية عالية وتوسع مستقبلي");

    companion object {
        fun fromRaw(raw: String): PackageTier =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class BatteryType(val labelAr: String, val shortLabelAr: String) {
    LITHIUM("ليثيوم LiFePO4", "ليثيوم"),
    LEAD_ACID("بطارية عادية (جل/أسيد)", "عادية");

    companion object {
        fun fromRaw(raw: String): BatteryType =
            entries.firstOrNull { it.name == raw } ?: LITHIUM
    }
}

enum class QuoteStatus(val labelAr: String) {
    DRAFT("مسودة"),
    SENT("مرسل"),
    SOLD("تم البيع");

    companion object {
        fun fromRaw(raw: String): QuoteStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class ServiceLogType(val labelAr: String) {
    MAINTENANCE("صيانة دورية"),
    FAULT("عطل"),
    WARRANTY_CLAIM("مطالبة ضمان");

    companion object {
        fun fromRaw(raw: String): ServiceLogType =
            entries.firstOrNull { it.name == raw } ?: MAINTENANCE
    }
}

enum class ServiceStatus(val labelAr: String) {
    SCHEDULED("مجدولة"),
    COMPLETED("مكتملة");

    companion object {
        fun fromRaw(raw: String): ServiceStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class ApplianceIconType {
    AC, FRIDGE, LIGHT, TV, WASHER, FAN, PUMP, ROUTER, FREEZER, CHARGER, CUSTOM
}

data class ApplianceLoadItem(
    val localId: String,
    val nameAr: String,
    val watts: Int,
    val quantity: Int,
    val hoursPerDay: Double,
    val surgeFactor: Double = 1.0,
    val iconType: ApplianceIconType = ApplianceIconType.CUSTOM
) {
    val totalRunningWatts: Int get() = watts * quantity
    val totalSurgeWatts: Int get() = (watts * quantity * surgeFactor).toInt()
    val dailyWh: Double get() = watts * quantity * hoursPerDay
}

data class LoadSummary(
    val peakRunningWatts: Int,
    val peakSurgeWatts: Int,
    val dailyEnergyWh: Int,
    val totalDevices: Int
)

data class SystemProposal(
    val tier: PackageTier,
    val batteryType: BatteryType,
    val inverterKw: Double,
    val inverterVoltage: Int,
    val batteryKwh: Double,
    val batteryUnitCount: Int,
    val batteryUnitLabel: String,
    val panelWattsEach: Int,
    val panelCount: Int,
    val totalSolarKw: Double,
    val autonomyHours: Double,
    val inverterPrice: Double,
    val batteryPrice: Double,
    val panelsPrice: Double,
    val installationPrice: Double,
    val totalPrice: Double,
    val warrantyMonths: Int,
    val batteryWarrantyMonths: Int
)

data class LithiumComparison(
    val lithiumInitialCost: Double,
    val leadAcidInitialCost: Double,
    val lithiumTenYearCost: Double,
    val leadAcidTenYearCost: Double,
    val leadAcidReplacementsInTenYears: Int,
    val lithiumLifespanYears: Int,
    val leadAcidLifespanYears: Int,
    val lithiumCycles: Int,
    val leadAcidCycles: Int,
    val lithiumEfficiencyPct: Int,
    val leadAcidEfficiencyPct: Int,
    val lithiumUsableDodPct: Int,
    val leadAcidUsableDodPct: Int,
    val tenYearSavingsWithLithium: Double
)

// --- Firestore Models (No is-prefixed Booleans, all properties defaulted, @Keep + @IgnoreExtraProperties) ---

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "شمسي برو للطاقة",
    val phone: String = "",
    val city: String = "",
    val address: String = "",
    val currency: String = "ر.س",
    val peakSunHours: Double = 5.5,
    val defaultTerms: String = "يشمل السعر التوريد والتركيب والبرمجة والتجربة. يبدأ الضمان من تاريخ التركيب ولا يشمل سوء الاستخدام أو التعديلات الخارجية.",
    val defaultWarrantyMonths: Long = 24L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedQuote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quoteNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val packageTier: String = PackageTier.BALANCED.name,
    val batteryType: String = BatteryType.LITHIUM.name,
    val peakLoadWatts: Long = 0L,
    val dailyEnergyWh: Long = 0L,
    val inverterKw: Double = 0.0,
    val batteryKwh: Double = 0.0,
    val panelWattsEach: Long = 550L,
    val panelCount: Long = 0L,
    val totalPrice: Double = 0.0,
    val currency: String = "ر.س",
    val warrantyMonths: Long = 24L,
    val notes: String = "",
    val status: String = QuoteStatus.DRAFT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClientInstallation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val city: String = "",
    val address: String = "",
    val systemSummary: String = "",
    val packageTier: String = PackageTier.BALANCED.name,
    val batteryType: String = BatteryType.LITHIUM.name,
    val inverterSerial: String = "",
    val batterySerial: String = "",
    val panelsSerial: String = "",
    val panelCount: Long = 0L,
    val inverterKw: Double = 0.0,
    val batteryKwh: Double = 0.0,
    val installedAtMillis: Long = System.currentTimeMillis(),
    val warrantyMonths: Long = 24L,
    val batteryWarrantyMonths: Long = 60L,
    val nextMaintenanceMillis: Long = System.currentTimeMillis() + 180L * 24L * 3600L * 1000L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val installationId: String = "",
    val customerName: String = "",
    val logType: String = ServiceLogType.MAINTENANCE.name,
    val title: String = "",
    val details: String = "",
    val visitDateMillis: Long = System.currentTimeMillis(),
    val status: String = ServiceStatus.SCHEDULED.name,
    val cost: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class InventoryCategory(val labelAr: String) {
    INVERTER("انفرترات"),
    BATTERY_LITHIUM("بطاريات ليثيوم"),
    BATTERY_LEAD("بطاريات عادية"),
    PANEL("ألواح شمسية"),
    ACCESSORY("ملحقات وحماية");

    companion object {
        fun fromRaw(raw: String): InventoryCategory =
            entries.firstOrNull { it.name == raw } ?: ACCESSORY
    }
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = InventoryCategory.PANEL.name,
    val brand: String = "",
    val specSummary: String = "",
    val sku: String = "",
    val unitPrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 2L,
    val warrantyMonths: Long = 12L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

