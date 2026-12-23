package com.example.model

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object SolarCalculator {

    val defaultPresets: List<ApplianceLoadItem> = listOf(
        ApplianceLoadItem("preset_fridge", "ثلاجة", 180, 1, 10.0, 2.5, ApplianceIconType.FRIDGE),
        ApplianceLoadItem("preset_ac15", "مكيف سبليت 1.5 طن", 1400, 1, 6.0, 2.0, ApplianceIconType.AC),
        ApplianceLoadItem("preset_ac1", "مكيف 1 طن", 950, 1, 6.0, 2.0, ApplianceIconType.AC),
        ApplianceLoadItem("preset_lights", "إضاءة LED", 12, 8, 8.0, 1.0, ApplianceIconType.LIGHT),
        ApplianceLoadItem("preset_tv", "تلفزيون شاشة", 110, 1, 5.0, 1.0, ApplianceIconType.TV),
        ApplianceLoadItem("preset_washer", "غسالة ملابس", 500, 1, 1.5, 2.2, ApplianceIconType.WASHER),
        ApplianceLoadItem("preset_fan", "مروحة سقف/طاولة", 65, 2, 10.0, 1.2, ApplianceIconType.FAN),
        ApplianceLoadItem("preset_pump", "مضخة مياه", 750, 1, 1.0, 2.8, ApplianceIconType.PUMP),
        ApplianceLoadItem("preset_freezer", "فريزر", 220, 1, 9.0, 2.4, ApplianceIconType.FREEZER),
        ApplianceLoadItem("preset_router", "راوتر إنترنت", 15, 1, 24.0, 1.0, ApplianceIconType.ROUTER),
        ApplianceLoadItem("preset_charger", "شواحن جوال ولابتوب", 65, 2, 4.0, 1.0, ApplianceIconType.CHARGER)
    )

    // Initial realistic home setup so first-time users immediately see live calculations
    val starterAppliances: List<ApplianceLoadItem> = listOf(
        ApplianceLoadItem("init_fridge", "ثلاجة", 180, 1, 10.0, 2.5, ApplianceIconType.FRIDGE),
        ApplianceLoadItem("init_lights", "إضاءة LED", 12, 8, 8.0, 1.0, ApplianceIconType.LIGHT),
        ApplianceLoadItem("init_tv", "تلفزيون شاشة", 110, 1, 5.0, 1.0, ApplianceIconType.TV),
        ApplianceLoadItem("init_fan", "مروحة سقف/طاولة", 65, 2, 10.0, 1.2, ApplianceIconType.FAN),
        ApplianceLoadItem("init_router", "راوتر إنترنت", 15, 1, 24.0, 1.0, ApplianceIconType.ROUTER)
    )

    private val standardInverterSizesKw = listOf(1.5, 3.0, 3.5, 5.0, 6.0, 8.0, 10.0, 12.0, 15.0, 20.0, 25.0, 30.0)

    fun summarizeLoad(items: List<ApplianceLoadItem>): LoadSummary {
        if (items.isEmpty()) {
            return LoadSummary(0, 0, 0, 0)
        }
        val runningWatts = items.sumOf { it.totalRunningWatts }
        // Simultaneous peak assumes 85% diversity for multiple appliances plus largest single inductive surge increment
        val maxSurgeIncrement = items.maxOfOrNull { max(0, it.totalSurgeWatts - it.totalRunningWatts) } ?: 0
        val peakRunning = if (items.size <= 2) runningWatts else (runningWatts * 0.85).roundToInt()
        val peakSurge = peakRunning + (maxSurgeIncrement * 0.55).roundToInt()
        val dailyWh = items.sumOf { it.dailyWh }.roundToInt()
        val totalDevices = items.sumOf { it.quantity }
        return LoadSummary(
            peakRunningWatts = peakRunning,
            peakSurgeWatts = peakSurge,
            dailyEnergyWh = dailyWh,
            totalDevices = totalDevices
        )
    }

    fun generateProposal(
        summary: LoadSummary,
        tier: PackageTier,
        batteryType: BatteryType,
        peakSunHours: Double
    ): SystemProposal {
        val safeSunHours = peakSunHours.coerceIn(2.5, 9.0)
        val safeDailyWh = max(summary.dailyEnergyWh, 800)
        val safePeakW = max(summary.peakRunningWatts, 400)

        val (headroomFactor, nightBackupShare, panelMargin, panelWattsEach) = when (tier) {
            PackageTier.ECONOMY -> TierParams(1.15, 0.45, 1.15, 550)
            PackageTier.BALANCED -> TierParams(1.30, 0.65, 1.30, 550)
            PackageTier.PREMIUM -> TierParams(1.55, 0.90, 1.50, 585)
        }

        val rawInverterKw = max(safePeakW * headroomFactor, summary.peakSurgeWatts * 0.72) / 1000.0
        val inverterKw = standardInverterSizesKw.firstOrNull { it >= rawInverterKw }
            ?: ceil(rawInverterKw / 5.0) * 5.0

        val systemVoltage = when {
            inverterKw <= 1.8 -> 12
            inverterKw <= 3.8 -> 24
            else -> 48
        }

        val efficiency = if (batteryType == BatteryType.LITHIUM) 0.95 else 0.80
        val depthOfDischarge = if (batteryType == BatteryType.LITHIUM) 0.85 else 0.50

        val requiredBatteryWh = (safeDailyWh * nightBackupShare) / (efficiency * depthOfDischarge)
        val rawBatteryKwh = requiredBatteryWh / 1000.0

        val (batteryKwh, unitCount, unitLabel) = if (batteryType == BatteryType.LITHIUM) {
            val moduleKwh = if (systemVoltage == 24) 2.56 else if (systemVoltage == 12) 1.28 else 5.12
            val modules = max(1, ceil(rawBatteryKwh / moduleKwh).toInt())
            val totalKwh = ((modules * moduleKwh) * 100).roundToInt() / 100.0
            val moduleAh = if (systemVoltage == 48) "100Ah" else "100Ah"
            Triple(totalKwh, modules, "$modules × ليثيوم $moduleAh (${systemVoltage}V)")
        } else {
            // Standard 12V 200Ah Gel/Lead-Acid battery = 2.4kWh nominal
            val seriesCount = systemVoltage / 12
            val neededUnits = ceil(rawBatteryKwh / 2.4).toInt()
            val parallelStrings = max(1, ceil(neededUnits.toDouble() / seriesCount).toInt())
            val totalUnits = parallelStrings * seriesCount
            val totalKwh = ((totalUnits * 2.4) * 10).roundToInt() / 10.0
            Triple(totalKwh, totalUnits, "$totalUnits × جل/أسيد 200Ah (12V)")
        }

        val solarEnergyTargetWh = safeDailyWh * panelMargin / 0.78
        val panelCount = max(2, ceil(solarEnergyTargetWh / (panelWattsEach * safeSunHours)).toInt())
        val totalSolarKw = ((panelCount * panelWattsEach) / 100.0).roundToInt() / 10.0

        val usableBatteryWh = batteryKwh * 1000.0 * depthOfDischarge * efficiency
        val averageHourlyWh = max(120.0, safeDailyWh / 18.0)
        val autonomyHours = ((usableBatteryWh / averageHourlyWh) * 10.0).roundToInt() / 10.0

        // Market-calibrated unit pricing (SAR baseline, editable by seller on Quote screen)
        val inverterPrice = (inverterKw * when (tier) {
            PackageTier.ECONOMY -> 520.0
            PackageTier.BALANCED -> 690.0
            PackageTier.PREMIUM -> 890.0
        }).roundToNearest50()

        val batteryPrice = if (batteryType == BatteryType.LITHIUM) {
            (batteryKwh * when (tier) {
                PackageTier.ECONOMY -> 980.0
                PackageTier.BALANCED -> 1080.0
                PackageTier.PREMIUM -> 1190.0
            }).roundToNearest50()
        } else {
            (unitCount * when (tier) {
                PackageTier.ECONOMY -> 780.0
                PackageTier.BALANCED -> 860.0
                PackageTier.PREMIUM -> 950.0
            }).roundToNearest50()
        }

        val panelUnitPrice = when (tier) {
            PackageTier.ECONOMY -> 420.0
            PackageTier.BALANCED -> 470.0
            PackageTier.PREMIUM -> 530.0
        }
        val panelsPrice = (panelCount * panelUnitPrice).roundToNearest50()

        val installationPrice = (900.0 + panelCount * 165.0 + inverterKw * 90.0).roundToNearest50()
        val totalPrice = inverterPrice + batteryPrice + panelsPrice + installationPrice

        val warrantyMonths = when (tier) {
            PackageTier.ECONOMY -> 12
            PackageTier.BALANCED -> 24
            PackageTier.PREMIUM -> 36
        }
        val batteryWarrantyMonths = if (batteryType == BatteryType.LITHIUM) {
            when (tier) {
                PackageTier.ECONOMY -> 48
                PackageTier.BALANCED -> 60
                PackageTier.PREMIUM -> 84
            }
        } else {
            12
        }

        return SystemProposal(
            tier = tier,
            batteryType = batteryType,
            inverterKw = inverterKw,
            inverterVoltage = systemVoltage,
            batteryKwh = batteryKwh,
            batteryUnitCount = unitCount,
            batteryUnitLabel = unitLabel,
            panelWattsEach = panelWattsEach,
            panelCount = panelCount,
            totalSolarKw = totalSolarKw,
            autonomyHours = autonomyHours.coerceAtMost(48.0),
            inverterPrice = inverterPrice,
            batteryPrice = batteryPrice,
            panelsPrice = panelsPrice,
            installationPrice = installationPrice,
            totalPrice = totalPrice,
            warrantyMonths = warrantyMonths,
            batteryWarrantyMonths = batteryWarrantyMonths
        )
    }

    fun generateAllProposals(
        summary: LoadSummary,
        batteryType: BatteryType,
        peakSunHours: Double
    ): List<SystemProposal> = PackageTier.entries.map { tier ->
        generateProposal(summary, tier, batteryType, peakSunHours)
    }

    fun compareLithiumVsLeadAcid(
        summary: LoadSummary,
        tier: PackageTier,
        peakSunHours: Double
    ): LithiumComparison {
        val lithium = generateProposal(summary, tier, BatteryType.LITHIUM, peakSunHours)
        val leadAcid = generateProposal(summary, tier, BatteryType.LEAD_ACID, peakSunHours)
        val replacements = 3 // Lead-acid lasts ~2.5-3 yrs in warm climates -> 3 replacements over 10 yrs (4 sets total)
        val lithium10Y = lithium.batteryPrice
        val leadAcid10Y = leadAcid.batteryPrice * (1 + replacements)
        return LithiumComparison(
            lithiumInitialCost = lithium.batteryPrice,
            leadAcidInitialCost = leadAcid.batteryPrice,
            lithiumTenYearCost = lithium10Y,
            leadAcidTenYearCost = leadAcid10Y,
            leadAcidReplacementsInTenYears = replacements,
            lithiumLifespanYears = 10,
            leadAcidLifespanYears = 3,
            lithiumCycles = 6000,
            leadAcidCycles = 700,
            lithiumEfficiencyPct = 95,
            leadAcidEfficiencyPct = 80,
            lithiumUsableDodPct = 85,
            leadAcidUsableDodPct = 50,
            tenYearSavingsWithLithium = leadAcid10Y - lithium10Y
        )
    }

    private fun Double.roundToNearest50(): Double =
        (this / 50.0).roundToInt() * 50.0

    private data class TierParams(
        val headroomFactor: Double,
        val nightBackupShare: Double,
        val panelMargin: Double,
        val panelWattsEach: Int
    )
}
