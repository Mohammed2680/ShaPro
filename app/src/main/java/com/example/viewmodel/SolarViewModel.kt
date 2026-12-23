package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SolarRepository
import com.example.data.SyncSnapshot
import com.example.model.ApplianceIconType
import com.example.model.ApplianceLoadItem
import com.example.model.BatteryType
import com.example.model.ClientInstallation
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.model.LithiumComparison
import com.example.model.LoadSummary
import com.example.model.PackageTier
import com.example.model.QuoteStatus
import com.example.model.SavedQuote
import com.example.model.ServiceLog
import com.example.model.ServiceLogType
import com.example.model.ServiceStatus
import com.example.model.ShopProfile
import com.example.model.SolarCalculator
import com.example.model.SystemProposal
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CalculatorState(
    val appliances: List<ApplianceLoadItem> = SolarCalculator.starterAppliances,
    val selectedTier: PackageTier = PackageTier.BALANCED,
    val selectedBatteryType: BatteryType = BatteryType.LITHIUM,
    val peakSunHours: Double = 5.5,
    val quoteCustomerName: String = "",
    val quoteCustomerPhone: String = "",
    val quotePriceOverride: Double? = null,
    val quoteNotes: String = "",
    val pendingInstallationPrefill: ClientInstallation? = null
) {
    val summary: LoadSummary get() = SolarCalculator.summarizeLoad(appliances)
    val proposals: List<SystemProposal> get() = SolarCalculator.generateAllProposals(summary, selectedBatteryType, peakSunHours)
    val selectedProposal: SystemProposal get() = SolarCalculator.generateProposal(summary, selectedTier, selectedBatteryType, peakSunHours)
    val lithiumComparison: LithiumComparison get() = SolarCalculator.compareLithiumVsLeadAcid(summary, selectedTier, peakSunHours)
    val effectiveQuotePrice: Double get() = quotePriceOverride ?: selectedProposal.totalPrice
}

data class SyncBadgeState(
    val fromCache: Boolean = false,
    val hasPendingWrites: Boolean = false
)

class SolarViewModel(
    private val repository: SolarRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _calcState = MutableStateFlow(CalculatorState())
    val calcState: StateFlow<CalculatorState> = _calcState.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val shopSnapshotFlow = repository.observeShopProfile(currentUserId)
    private val quotesSnapshotFlow = repository.observeQuotes(currentUserId)
    private val installationsSnapshotFlow = repository.observeInstallations(currentUserId)
    private val serviceLogsSnapshotFlow = repository.observeServiceLogs(currentUserId)
    private val inventorySnapshotFlow = repository.observeInventory(currentUserId)

    val shopProfileState: StateFlow<UiState<ShopProfile?>> = shopSnapshotFlow
        .map<SyncSnapshot<ShopProfile?>, UiState<ShopProfile?>> { UiState.Success(it.data) }
        .catch { error ->
            val root = handleStreamError("shopProfile", error)
            emit(UiState.Error(root.message ?: "تعذر تحميل بيانات المحل"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val quotesState: StateFlow<UiState<List<SavedQuote>>> = quotesSnapshotFlow
        .map<SyncSnapshot<List<SavedQuote>>, UiState<List<SavedQuote>>> { UiState.Success(it.data) }
        .catch { error ->
            val root = handleStreamError("quotes", error)
            emit(UiState.Error(root.message ?: "تعذر تحميل عروض السعر"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val installationsState: StateFlow<UiState<List<ClientInstallation>>> = installationsSnapshotFlow
        .map<SyncSnapshot<List<ClientInstallation>>, UiState<List<ClientInstallation>>> { UiState.Success(it.data) }
        .catch { error ->
            val root = handleStreamError("installations", error)
            emit(UiState.Error(root.message ?: "تعذر تحميل سجلات العملاء"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val serviceLogsState: StateFlow<UiState<List<ServiceLog>>> = serviceLogsSnapshotFlow
        .map<SyncSnapshot<List<ServiceLog>>, UiState<List<ServiceLog>>> { UiState.Success(it.data) }
        .catch { error ->
            val root = handleStreamError("serviceLogs", error)
            emit(UiState.Error(root.message ?: "تعذر تحميل سجل الصيانة"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val inventoryState: StateFlow<UiState<List<InventoryItem>>> = inventorySnapshotFlow
        .map<SyncSnapshot<List<InventoryItem>>, UiState<List<InventoryItem>>> { UiState.Success(it.data) }
        .catch { error ->
            val root = handleStreamError("inventory", error)
            emit(UiState.Error(root.message ?: "تعذر تحميل المخزون"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val syncBadgeState: StateFlow<SyncBadgeState> = combine(
        quotesSnapshotFlow.catch { emit(SyncSnapshot(emptyList(), fromCache = true, hasPendingWrites = false)) },
        installationsSnapshotFlow.catch { emit(SyncSnapshot(emptyList(), fromCache = true, hasPendingWrites = false)) },
        serviceLogsSnapshotFlow.catch { emit(SyncSnapshot(emptyList(), fromCache = true, hasPendingWrites = false)) },
        inventorySnapshotFlow.catch { emit(SyncSnapshot(emptyList(), fromCache = true, hasPendingWrites = false)) }
    ) { quotes, installs, logs, inv ->
        SyncBadgeState(
            fromCache = quotes.fromCache || installs.fromCache || logs.fromCache || inv.fromCache,
            hasPendingWrites = quotes.hasPendingWrites || installs.hasPendingWrites || logs.hasPendingWrites || inv.hasPendingWrites
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SyncBadgeState())

    private fun handleStreamError(tag: String, error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w("SolarVM", "Stream error ($tag)", root)
        return root
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    // --- Calculator Actions ---
    fun addPresetAppliance(preset: ApplianceLoadItem) {
        _calcState.update { state ->
            val existing = state.appliances.find { it.nameAr == preset.nameAr }
            val updated = if (existing != null) {
                state.appliances.map {
                    if (it.localId == existing.localId) it.copy(quantity = (it.quantity + 1).coerceAtMost(50)) else it
                }
            } else {
                state.appliances + preset.copy(localId = UUID.randomUUID().toString())
            }
            state.copy(appliances = updated, quotePriceOverride = null)
        }
    }

    fun addCustomAppliance(name: String, watts: Int, qty: Int, hours: Double, surgeFactor: Double) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || watts <= 0) return
        val item = ApplianceLoadItem(
            localId = UUID.randomUUID().toString(),
            nameAr = cleanName,
            watts = watts.coerceIn(1, 30000),
            quantity = qty.coerceIn(1, 100),
            hoursPerDay = hours.coerceIn(0.5, 24.0),
            surgeFactor = surgeFactor.coerceIn(1.0, 4.0),
            iconType = ApplianceIconType.CUSTOM
        )
        _calcState.update { it.copy(appliances = it.appliances + item, quotePriceOverride = null) }
    }

    fun updateApplianceQuantity(localId: String, delta: Int) {
        _calcState.update { state ->
            val updated = state.appliances.mapNotNull { item ->
                if (item.localId == localId) {
                    val next = item.quantity + delta
                    if (next <= 0) null else item.copy(quantity = next.coerceAtMost(100))
                } else item
            }
            state.copy(appliances = updated, quotePriceOverride = null)
        }
    }

    fun updateApplianceHours(localId: String, delta: Double) {
        _calcState.update { state ->
            val updated = state.appliances.map { item ->
                if (item.localId == localId) {
                    item.copy(hoursPerDay = (item.hoursPerDay + delta).coerceIn(0.5, 24.0))
                } else item
            }
            state.copy(appliances = updated, quotePriceOverride = null)
        }
    }

    fun removeAppliance(localId: String) {
        _calcState.update { state ->
            state.copy(
                appliances = state.appliances.filterNot { it.localId == localId },
                quotePriceOverride = null
            )
        }
    }

    fun resetAppliances() {
        _calcState.update { it.copy(appliances = emptyList(), quotePriceOverride = null) }
    }

    fun selectTier(tier: PackageTier) {
        _calcState.update { it.copy(selectedTier = tier, quotePriceOverride = null) }
    }

    fun selectBatteryType(type: BatteryType) {
        _calcState.update { it.copy(selectedBatteryType = type, quotePriceOverride = null) }
    }

    fun setPeakSunHours(hours: Double) {
        _calcState.update { it.copy(peakSunHours = hours.coerceIn(2.5, 9.0), quotePriceOverride = null) }
    }

    fun updateQuoteCustomer(name: String, phone: String) {
        _calcState.update { it.copy(quoteCustomerName = name, quoteCustomerPhone = phone) }
    }

    fun updateQuotePriceOverride(price: Double?) {
        _calcState.update { it.copy(quotePriceOverride = price) }
    }

    fun updateQuoteNotes(notes: String) {
        _calcState.update { it.copy(quoteNotes = notes) }
    }

    fun prepareInstallationFromCurrentQuote(shop: ShopProfile): ClientInstallation {
        val calc = _calcState.value
        val prop = calc.selectedProposal
        val now = System.currentTimeMillis()
        val sixMonths = now + 180L * 24L * 3600L * 1000L
        return ClientInstallation(
            customerName = calc.quoteCustomerName.trim(),
            customerPhone = calc.quoteCustomerPhone.trim(),
            city = shop.city,
            systemSummary = "انفرتر ${prop.inverterKw}kW + ${prop.batteryUnitLabel} + ${prop.panelCount} ألواح",
            packageTier = prop.tier.name,
            batteryType = prop.batteryType.name,
            panelCount = prop.panelCount.toLong(),
            inverterKw = prop.inverterKw,
            batteryKwh = prop.batteryKwh,
            installedAtMillis = now,
            warrantyMonths = prop.warrantyMonths.toLong(),
            batteryWarrantyMonths = prop.batteryWarrantyMonths.toLong(),
            nextMaintenanceMillis = sixMonths,
            notes = calc.quoteNotes
        ).also { prefill ->
            _calcState.update { it.copy(pendingInstallationPrefill = prefill) }
        }
    }

    fun prepareInstallationFromSavedQuote(quote: SavedQuote, shop: ShopProfile) {
        val now = System.currentTimeMillis()
        val sixMonths = now + 180L * 24L * 3600L * 1000L
        val batType = BatteryType.fromRaw(quote.batteryType)
        val prefill = ClientInstallation(
            customerName = quote.customerName,
            customerPhone = quote.customerPhone,
            city = shop.city,
            systemSummary = "انفرتر ${quote.inverterKw}kW + بطارية ${batType.shortLabelAr} ${quote.batteryKwh}kWh + ${quote.panelCount} ألواح",
            packageTier = quote.packageTier,
            batteryType = quote.batteryType,
            panelCount = quote.panelCount,
            inverterKw = quote.inverterKw,
            batteryKwh = quote.batteryKwh,
            installedAtMillis = now,
            warrantyMonths = quote.warrantyMonths,
            batteryWarrantyMonths = if (batType == BatteryType.LITHIUM) 60L else 12L,
            nextMaintenanceMillis = sixMonths,
            notes = quote.notes
        )
        _calcState.update { it.copy(pendingInstallationPrefill = prefill) }
    }

    fun consumeInstallationPrefill() {
        _calcState.update { it.copy(pendingInstallationPrefill = null) }
    }

    // --- Firestore Mutations ---
    fun saveShopProfile(profile: ShopProfile) {
        val existsAlready = (shopProfileState.value as? UiState.Success)?.data != null
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveShopProfile(profile, existsAlready)
            _isSaving.value = false
            result.onSuccess {
                _calcState.update { it.copy(peakSunHours = profile.peakSunHours.coerceIn(2.5, 9.0)) }
                _feedbackMessage.value = "تم حفظ بيانات المحل بنجاح"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر حفظ بيانات المحل"
            }
        }
    }

    fun saveCurrentQuote(shop: ShopProfile, quoteNumber: String, warrantyMonths: Long) {
        val calc = _calcState.value
        val name = calc.quoteCustomerName.trim()
        if (name.isEmpty()) {
            _feedbackMessage.value = "يرجى إدخال اسم العميل أولاً"
            return
        }
        val prop = calc.selectedProposal
        val summary = calc.summary
        val quote = SavedQuote(
            quoteNumber = quoteNumber,
            customerName = name,
            customerPhone = calc.quoteCustomerPhone.trim(),
            packageTier = prop.tier.name,
            batteryType = prop.batteryType.name,
            peakLoadWatts = summary.peakRunningWatts.toLong(),
            dailyEnergyWh = summary.dailyEnergyWh.toLong(),
            inverterKw = prop.inverterKw,
            batteryKwh = prop.batteryKwh,
            panelWattsEach = prop.panelWattsEach.toLong(),
            panelCount = prop.panelCount.toLong(),
            totalPrice = calc.effectiveQuotePrice,
            currency = shop.currency.ifBlank { "ر.س" },
            warrantyMonths = warrantyMonths,
            notes = calc.quoteNotes.trim(),
            status = QuoteStatus.DRAFT.name
        )
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveQuote(quote)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم حفظ عرض السعر ($quoteNumber) وسيتم مزامنته تلقائياً"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر حفظ عرض السعر"
            }
        }
    }

    fun updateQuoteStatus(quoteId: String, status: QuoteStatus) {
        viewModelScope.launch {
            repository.updateQuoteStatus(quoteId, status)
                .onSuccess { _feedbackMessage.value = "تم تحديث حالة العرض إلى: ${status.labelAr}" }
                .onFailure { _feedbackMessage.value = "تعذر تحديث حالة العرض" }
        }
    }

    fun deleteQuote(quoteId: String) {
        viewModelScope.launch {
            repository.deleteQuote(quoteId)
                .onSuccess { _feedbackMessage.value = "تم حذف عرض السعر" }
                .onFailure { _feedbackMessage.value = "تعذر حذف عرض السعر" }
        }
    }

    fun saveInstallation(installation: ClientInstallation) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveInstallation(installation)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = if (installation.id.isBlank()) {
                    "تم تسجيل العميل والأرقام التسلسلية والضمان"
                } else {
                    "تم تحديث بيانات العميل والضمان"
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر حفظ سجل العميل"
            }
        }
    }

    fun deleteInstallation(installationId: String) {
        viewModelScope.launch {
            repository.deleteInstallation(installationId)
                .onSuccess { _feedbackMessage.value = "تم حذف سجل التركيب" }
                .onFailure { _feedbackMessage.value = "تعذر حذف السجل" }
        }
    }

    fun addServiceLog(
        installation: ClientInstallation,
        type: ServiceLogType,
        title: String,
        details: String,
        visitDateMillis: Long,
        status: ServiceStatus,
        cost: Double
    ) {
        val log = ServiceLog(
            installationId = installation.id,
            customerName = installation.customerName,
            logType = type.name,
            title = title,
            details = details,
            visitDateMillis = visitDateMillis,
            status = status.name,
            cost = cost
        )
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addServiceLog(log)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "تم تسجيل ${type.labelAr} بنجاح"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر حفظ السجل"
            }
        }
    }

    fun markServiceCompleted(logId: String) {
        viewModelScope.launch {
            repository.markServiceLogCompleted(logId)
                .onSuccess { _feedbackMessage.value = "تم إتمام الزيارة بنجاح" }
                .onFailure { _feedbackMessage.value = "تعذر تحديث حالة الزيارة" }
        }
    }

    fun completeRoutineMaintenance(installation: ClientInstallation) {
        viewModelScope.launch {
            repository.completeRoutineMaintenance(installation)
                .onSuccess { _feedbackMessage.value = "تم تسجيل الصيانة وجدولة الموعد القادم بعد 6 أشهر" }
                .onFailure { _feedbackMessage.value = "تعذر إتمام الصيانة" }
        }
    }

    // --- Inventory Mutations ---
    fun saveInventoryItem(item: InventoryItem) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveInventoryItem(item)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = if (item.id.isBlank()) "تمت إضافة الصنف إلى المخزون" else "تم تحديث بيانات الصنف"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "تعذر حفظ الصنف"
            }
        }
    }

    fun adjustInventoryStock(item: InventoryItem, delta: Long) {
        val next = (item.stockQty + delta).coerceIn(0L, 100000L)
        if (next == item.stockQty) return
        viewModelScope.launch {
            repository.updateInventoryStock(item.id, next)
                .onFailure { _feedbackMessage.value = "تعذر تحديث الكمية" }
        }
    }

    fun deleteInventoryItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteInventoryItem(itemId)
                .onSuccess { _feedbackMessage.value = "تم حذف الصنف من المخزون" }
                .onFailure { _feedbackMessage.value = "تعذر حذف الصنف" }
        }
    }

    fun addStarterInventory() {
        val starters = listOf(
            InventoryItem(name = "انفرتر هجين 5kW", category = InventoryCategory.INVERTER.name, brand = "Growatt", specSummary = "48V • MPPT مدمج", unitPrice = 3450.0, costPrice = 2700.0, stockQty = 5, lowStockThreshold = 2, warrantyMonths = 24),
            InventoryItem(name = "انفرتر هجين 3.5kW", category = InventoryCategory.INVERTER.name, brand = "Must", specSummary = "24V • موجة نقية", unitPrice = 2150.0, costPrice = 1650.0, stockQty = 4, lowStockThreshold = 2, warrantyMonths = 12),
            InventoryItem(name = "بطارية ليثيوم 5.12kWh", category = InventoryCategory.BATTERY_LITHIUM.name, brand = "Pylontech", specSummary = "48V 100Ah LiFePO4", unitPrice = 5400.0, costPrice = 4350.0, stockQty = 6, lowStockThreshold = 2, warrantyMonths = 60),
            InventoryItem(name = "بطارية جل 200Ah", category = InventoryCategory.BATTERY_LEAD.name, brand = "Narada", specSummary = "12V 200Ah عميقة التفريغ", unitPrice = 860.0, costPrice = 670.0, stockQty = 10, lowStockThreshold = 4, warrantyMonths = 12),
            InventoryItem(name = "لوح شمسي 550W", category = InventoryCategory.PANEL.name, brand = "LONGi", specSummary = "مونو هاف سيل", unitPrice = 470.0, costPrice = 355.0, stockQty = 28, lowStockThreshold = 8, warrantyMonths = 120),
            InventoryItem(name = "طقم حماية وكوابل شمسية", category = InventoryCategory.ACCESSORY.name, brand = "SolarPro", specSummary = "قواطع DC/AC + كابل 6مم", unitPrice = 650.0, costPrice = 420.0, stockQty = 12, lowStockThreshold = 3, warrantyMonths = 12)
        )
        viewModelScope.launch {
            _isSaving.value = true
            var ok = 0
            starters.forEach { if (repository.saveInventoryItem(it).isSuccess) ok++ }
            _isSaving.value = false
            _feedbackMessage.value = "تمت إضافة $ok أصناف قياسية للمخزون"
        }
    }

    fun applyInventoryPriceToQuote(inverter: InventoryItem?, battery: InventoryItem?, panel: InventoryItem?, installationFee: Double) {
        val prop = _calcState.value.selectedProposal
        val total = (inverter?.unitPrice ?: prop.inverterPrice) +
            ((battery?.unitPrice ?: (prop.batteryPrice / prop.batteryUnitCount)) * prop.batteryUnitCount) +
            ((panel?.unitPrice ?: (prop.panelsPrice / prop.panelCount)) * prop.panelCount) +
            installationFee
        _calcState.update { it.copy(quotePriceOverride = total) }
        _feedbackMessage.value = "تم تحديث سعر العرض تلقائياً من أسعار المخزون"
    }
}

