package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BatteryType
import com.example.model.ClientInstallation
import com.example.model.InventoryCategory
import com.example.model.InventoryItem
import com.example.model.PackageTier
import com.example.model.QuoteStatus
import com.example.model.SavedQuote
import com.example.model.ServiceLog
import com.example.model.ServiceLogType
import com.example.model.ServiceStatus
import com.example.model.ShopProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class SyncSnapshot<T>(
    val data: T,
    val fromCache: Boolean,
    val hasPendingWrites: Boolean
)

class SolarRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredDb(context.applicationContext)
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "يجب تسجيل الدخول بحساب Google قبل الحفظ." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeShopProfile(userId: String): Flow<SyncSnapshot<ShopProfile?>> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    val profile = if (snapshot.exists()) {
                        snapshot.toObject(ShopProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                    SyncSnapshot(
                        data = profile,
                        fromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeQuotes(userId: String): Flow<SyncSnapshot<List<SavedQuote>>> = flow {
        val path = "users/$userId/quotes"
        emitAll(
            userDoc(userId).collection("quotes")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(SavedQuote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    SyncSnapshot(
                        data = list,
                        fromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeInstallations(userId: String): Flow<SyncSnapshot<List<ClientInstallation>>> = flow {
        val path = "users/$userId/installations"
        emitAll(
            userDoc(userId).collection("installations")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(ClientInstallation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.installedAtMillis }
                    SyncSnapshot(
                        data = list,
                        fromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeServiceLogs(userId: String): Flow<SyncSnapshot<List<ServiceLog>>> = flow {
        val path = "users/$userId/serviceLogs"
        emitAll(
            userDoc(userId).collection("serviceLogs")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(ServiceLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.visitDateMillis }
                    SyncSnapshot(
                        data = list,
                        fromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveShopProfile(profile: ShopProfile, existsAlready: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val name = profile.shopName.trim().take(80)
            require(name.isNotEmpty()) { "اسم المحل مطلوب" }
            val currency = profile.currency.trim().take(10).ifEmpty { "ر.س" }
            val sunHours = profile.peakSunHours.coerceIn(2.0, 10.0)
            val warranty = profile.defaultWarrantyMonths.coerceIn(1L, 240L)

            val docRef = userDoc(uid)
            if (existsAlready) {
                val updates = mapOf<String, Any?>(
                    "shopName" to name,
                    "phone" to profile.phone.trim().take(30),
                    "city" to profile.city.trim().take(60),
                    "address" to profile.address.trim().take(160),
                    "currency" to currency,
                    "peakSunHours" to sunHours,
                    "defaultTerms" to profile.defaultTerms.trim().take(800),
                    "defaultWarrantyMonths" to warranty,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "shopName" to name,
                    "phone" to profile.phone.trim().take(30),
                    "city" to profile.city.trim().take(60),
                    "address" to profile.address.trim().take(160),
                    "currency" to currency,
                    "peakSunHours" to sunHours,
                    "defaultTerms" to profile.defaultTerms.trim().take(800),
                    "defaultWarrantyMonths" to warranty,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existsAlready) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuote(quote: SavedQuote): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes"
        return try {
            val uid = requireUserId()
            val customer = quote.customerName.trim().take(80)
            require(customer.isNotEmpty()) { "اسم العميل مطلوب" }
            val quoteNum = quote.quoteNumber.trim().take(40).ifEmpty { "SP-${System.currentTimeMillis() % 100000}" }
            val docRef = userDoc(uid).collection("quotes").document()
            path = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "quoteNumber" to quoteNum,
                "customerName" to customer,
                "customerPhone" to quote.customerPhone.trim().take(30),
                "packageTier" to PackageTier.fromRaw(quote.packageTier).name,
                "batteryType" to BatteryType.fromRaw(quote.batteryType).name,
                "peakLoadWatts" to quote.peakLoadWatts.coerceIn(0L, 500000L),
                "dailyEnergyWh" to quote.dailyEnergyWh.coerceIn(0L, 5000000L),
                "inverterKw" to quote.inverterKw.coerceIn(0.1, 500.0),
                "batteryKwh" to quote.batteryKwh.coerceIn(0.1, 1000.0),
                "panelWattsEach" to quote.panelWattsEach.coerceIn(100L, 1000L),
                "panelCount" to quote.panelCount.coerceIn(1L, 500L),
                "totalPrice" to quote.totalPrice.coerceIn(0.0, 10000000.0),
                "currency" to quote.currency.trim().take(10).ifEmpty { "ر.س" },
                "warrantyMonths" to quote.warrantyMonths.coerceIn(1L, 240L),
                "notes" to quote.notes.trim().take(600),
                "status" to QuoteStatus.fromRaw(quote.status).name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateQuoteStatus(quoteId: String, status: QuoteStatus): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes/$quoteId"
        return try {
            val uid = requireUserId()
            require(quoteId.isNotBlank()) { "معرّف العرض غير صالح" }
            val docRef = userDoc(uid).collection("quotes").document(quoteId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuote(quoteId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes/$quoteId"
        return try {
            val uid = requireUserId()
            require(quoteId.isNotBlank())
            val docRef = userDoc(uid).collection("quotes").document(quoteId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveInstallation(installation: ClientInstallation): Result<String> {
        val isUpdate = installation.id.isNotBlank()
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/installations"
        return try {
            val uid = requireUserId()
            val name = installation.customerName.trim().take(80)
            val phone = installation.customerPhone.trim().take(30)
            val summary = installation.systemSummary.trim().take(140)
            require(name.isNotEmpty()) { "اسم العميل مطلوب" }
            require(phone.isNotEmpty()) { "رقم الجوال مطلوب" }
            require(summary.isNotEmpty()) { "وصف المنظومة مطلوب" }

            val colRef = userDoc(uid).collection("installations")
            val docRef = if (isUpdate) colRef.document(installation.id) else colRef.document()
            path = docRef.path

            val baseFields = mutableMapOf<String, Any?>(
                "customerName" to name,
                "customerPhone" to phone,
                "city" to installation.city.trim().take(60),
                "address" to installation.address.trim().take(160),
                "systemSummary" to summary,
                "packageTier" to PackageTier.fromRaw(installation.packageTier).name,
                "batteryType" to BatteryType.fromRaw(installation.batteryType).name,
                "inverterSerial" to installation.inverterSerial.trim().take(60),
                "batterySerial" to installation.batterySerial.trim().take(60),
                "panelsSerial" to installation.panelsSerial.trim().take(120),
                "panelCount" to installation.panelCount.coerceIn(0L, 500L),
                "inverterKw" to installation.inverterKw.coerceIn(0.0, 500.0),
                "batteryKwh" to installation.batteryKwh.coerceIn(0.0, 1000.0),
                "installedAtMillis" to installation.installedAtMillis.coerceAtLeast(1L),
                "warrantyMonths" to installation.warrantyMonths.coerceIn(1L, 240L),
                "batteryWarrantyMonths" to installation.batteryWarrantyMonths.coerceIn(1L, 240L),
                "nextMaintenanceMillis" to installation.nextMaintenanceMillis.coerceAtLeast(1L),
                "notes" to installation.notes.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!isUpdate) {
                baseFields["userId"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields.filterValues { it != null }).await()
            } else {
                docRef.update(baseFields.filterValues { it != null }).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInstallation(installationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/installations/$installationId"
        return try {
            val uid = requireUserId()
            require(installationId.isNotBlank())
            val docRef = userDoc(uid).collection("installations").document(installationId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addServiceLog(log: ServiceLog): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/serviceLogs"
        return try {
            val uid = requireUserId()
            require(log.installationId.isNotBlank()) { "يجب اختيار عميل مسجل" }
            val title = log.title.trim().take(100)
            require(title.isNotEmpty()) { "عنوان الزيارة أو العطل مطلوب" }
            val customerName = log.customerName.trim().take(80).ifEmpty { "عميل" }

            val docRef = userDoc(uid).collection("serviceLogs").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "installationId" to log.installationId,
                "customerName" to customerName,
                "logType" to ServiceLogType.fromRaw(log.logType).name,
                "title" to title,
                "details" to log.details.trim().take(800),
                "visitDateMillis" to log.visitDateMillis.coerceAtLeast(1L),
                "status" to ServiceStatus.fromRaw(log.status).name,
                "cost" to log.cost.coerceIn(0.0, 1000000.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markServiceLogCompleted(logId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/serviceLogs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank())
            val docRef = userDoc(uid).collection("serviceLogs").document(logId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to ServiceStatus.COMPLETED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeRoutineMaintenance(installation: ClientInstallation): Result<Unit> {
        return try {
            val uid = requireUserId()
            val now = System.currentTimeMillis()
            val sixMonthsLater = now + 180L * 24L * 3600L * 1000L
            // Update next maintenance date
            userDoc(uid).collection("installations").document(installation.id).update(
                mapOf(
                    "nextMaintenanceMillis" to sixMonthsLater,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Log completed routine maintenance record
            addServiceLog(
                ServiceLog(
                    installationId = installation.id,
                    customerName = installation.customerName,
                    logType = ServiceLogType.MAINTENANCE.name,
                    title = "صيانة دورية وفحص المنظومة",
                    details = "تم فحص الألواح والتوصيلات والانفرتر والبطارية وجدولة الصيانة القادمة بعد 6 أشهر.",
                    visitDateMillis = now,
                    status = ServiceStatus.COMPLETED.name,
                    cost = 0.0
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/installations/${installation.id}")
            Result.failure(e)
        }
    }

    fun observeInventory(userId: String): Flow<SyncSnapshot<List<InventoryItem>>> = flow {
        val path = "users/$userId/inventory"
        emitAll(
            userDoc(userId).collection("inventory")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.category }, { it.name }))
                    SyncSnapshot(
                        data = list,
                        fromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveInventoryItem(item: InventoryItem): Result<String> {
        val isUpdate = item.id.isNotBlank()
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory"
        return try {
            val uid = requireUserId()
            val cleanName = item.name.trim().take(100)
            require(cleanName.isNotEmpty()) { "اسم الصنف مطلوب" }
            val colRef = userDoc(uid).collection("inventory")
            val docRef = if (isUpdate) colRef.document(item.id) else colRef.document()
            path = docRef.path

            val fields = mutableMapOf<String, Any?>(
                "name" to cleanName,
                "category" to InventoryCategory.fromRaw(item.category).name,
                "brand" to item.brand.trim().take(60),
                "specSummary" to item.specSummary.trim().take(100),
                "sku" to item.sku.trim().take(40),
                "unitPrice" to item.unitPrice.coerceIn(0.0, 1000000.0),
                "costPrice" to item.costPrice.coerceIn(0.0, 1000000.0),
                "stockQty" to item.stockQty.coerceIn(0L, 100000L),
                "lowStockThreshold" to item.lowStockThreshold.coerceIn(0L, 10000L),
                "warrantyMonths" to item.warrantyMonths.coerceIn(0L, 240L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!isUpdate) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields.filterValues { it != null }).await()
            } else {
                docRef.update(fields.filterValues { it != null }).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInventoryStock(itemId: String, newQty: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userDoc(uid).collection("inventory").document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "stockQty" to newQty.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userDoc(uid).collection("inventory").document(itemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        @Volatile
        private var configuredDb: FirebaseFirestore? = null

        fun createConfiguredDb(context: Context): FirebaseFirestore {
            configuredDb?.let { return it }
            synchronized(this) {
                configuredDb?.let { return it }
                val databaseId = context.getString(R.string.firestore_database_id)
                val instance = FirebaseFirestore.getInstance(databaseId)
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                .build()
                        )
                        .build()
                    instance.firestoreSettings = settings
                } catch (_: IllegalStateException) {
                    // Settings already applied after first use
                }
                configuredDb = instance
                return instance
            }
        }
    }
}
