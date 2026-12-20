package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class LaundryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Silakan masuk dengan Google terlebih dahulu.")
        }
        return uid
    }

    private fun ordersCollection() = db.collection("orders")

    private fun storeConfigDoc() = db.collection("store_config").document("main")

    private fun addressesCollection(uid: String) =
        db.collection("users").document(uid).collection("addresses")

    private fun profileDocument(uid: String) =
        db.collection("users").document(uid).collection("profile").document("main")

    /**
     * Real-time order stream aligned with firestore.rules:
     * - Owner mode queries ALL /orders in real time
     * - Customer mode filters strictly with .whereEqualTo("userId", userId)
     */
    fun observeOrders(userId: String, isOwnerView: Boolean): Flow<List<LaundryOrder>> = flow {
        val query = if (isOwnerView) {
            ordersCollection()
        } else {
            ordersCollection().whereEqualTo("userId", userId)
        }
        val path = if (isOwnerView) "orders" else "orders?userId=$userId"
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LaundryOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeStoreConfig(userId: String): Flow<StoreConfig> = flow {
        val path = "store_config/main"
        emitAll(
            storeConfigDoc().snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StoreConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: StoreConfig()
                    } else {
                        StoreConfig()
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeAddresses(userId: String): Flow<List<SavedAddress>> = flow {
        val path = "users/$userId/addresses"
        emitAll(
            addressesCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedAddress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<SavedAddress> { it.primaryAddress }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSettings(userId: String): Flow<UserSettings?> = flow {
        val path = "users/$userId/profile/main"
        emitAll(
            profileDocument(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        expectedUid: String,
        operationType: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun generateOrderCode(): String {
        val datePart = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "SLY-$datePart-$suffix"
    }

    suspend fun createOrder(
        serviceType: LaundryServiceType,
        quantity: Int,
        pickupDistanceKm: Int,
        fragrance: FragranceOption,
        customerName: String,
        customerEmail: String,
        phoneNumber: String,
        pickupAddress: String,
        pickupDate: String,
        pickupSlot: String,
        notes: String,
        paymentMethod: PaymentMethod,
        storeConfig: StoreConfig,
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val cleanName = customerName.trim().ifBlank { "Pelanggan" }.take(80)
            val cleanEmail = customerEmail.trim().take(120)
            val cleanPhone = phoneNumber.trim().take(20)
            val cleanAddress = pickupAddress.trim()
            val cleanNotes = notes.trim().take(300)
            val clampedQty = quantity.coerceIn(1, 100)
            val clampedDistance = pickupDistanceKm.coerceIn(0, 100)

            require(cleanAddress.length in 5..250) {
                "Alamat penjemputan minimal 5 karakter."
            }

            val deliveryFee = LaundryDefaults.calculatePickupFee(clampedDistance, storeConfig)
            val totalPrice = LaundryDefaults.calculateTotal(serviceType, clampedQty, clampedDistance, storeConfig)
            val orderCode = generateOrderCode()
            val deliveryDate = when (pickupDate) {
                "Hari Ini" -> if (serviceType == LaundryServiceType.EXPRESS_6_JAM) "Hari Ini" else "Besok"
                "Besok" -> "Lusa"
                else -> "H+1"
            }

            val docRef = ordersCollection().document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "customerEmail" to cleanEmail,
                "orderCode" to orderCode,
                "serviceType" to serviceType.name,
                "serviceName" to serviceType.displayName,
                "unitLabel" to serviceType.unitLabel,
                "unitPrice" to serviceType.unitPrice,
                "quantity" to clampedQty,
                "pickupDistanceKm" to clampedDistance,
                "deliveryFee" to deliveryFee,
                "totalPrice" to totalPrice,
                "fragrance" to fragrance.name,
                "status" to OrderStatus.MENUNGGU_JEMPUT.name,
                "customerName" to cleanName,
                "phoneNumber" to cleanPhone,
                "pickupAddress" to cleanAddress,
                "pickupDate" to pickupDate.trim().ifBlank { "Hari Ini" }.take(30),
                "pickupSlot" to pickupSlot.trim().ifBlank { "08:00 - 10:00" }.take(30),
                "deliveryDate" to deliveryDate,
                "deliverySlot" to "16:00 - 18:00",
                "courierName" to LaundryDefaults.DEFAULT_COURIER_NAME,
                "washerName" to LaundryDefaults.DEFAULT_WASHER_NAME,
                "notes" to cleanNotes,
                "staffNote" to "",
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to PaymentStatus.BELUM_BAYAR.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(orderCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Owner-only comprehensive update: status, courier, actual weight & recalculated price,
     * payment status, delivery/pickup schedules, and staffNote sent live to the customer.
     */
    suspend fun updateOrderByOwner(
        order: LaundryOrder,
        newStatus: OrderStatus,
        quantity: Int,
        pickupDistanceKm: Int,
        courierName: String,
        washerName: String,
        paymentStatus: PaymentStatus,
        deliveryDate: String,
        deliverySlot: String,
        staffNote: String,
        storeConfig: StoreConfig,
    ): Result<Unit> {
        var docPath = "orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank()) { "ID pesanan tidak valid." }
            val clampedQty = quantity.coerceIn(1, 100)
            val clampedDistance = pickupDistanceKm.coerceIn(0, 100)
            val deliveryFee = LaundryDefaults.calculatePickupFee(clampedDistance, storeConfig)
            val totalPrice = (order.unitPrice.toInt() * clampedQty) + deliveryFee
            val cleanCourier = courierName.trim().ifBlank { LaundryDefaults.DEFAULT_COURIER_NAME }.take(60)
            val cleanWasher = washerName.trim().ifBlank { LaundryDefaults.DEFAULT_WASHER_NAME }.take(60)

            val docRef = ordersCollection().document(order.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "quantity" to clampedQty,
                    "pickupDistanceKm" to clampedDistance,
                    "deliveryFee" to deliveryFee,
                    "totalPrice" to totalPrice,
                    "courierName" to cleanCourier,
                    "washerName" to cleanWasher,
                    "paymentStatus" to paymentStatus.name,
                    "deliveryDate" to deliveryDate.trim().take(30),
                    "deliverySlot" to deliverySlot.trim().take(30),
                    "staffNote" to staffNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatusByOwner(
        orderId: String,
        newStatus: OrderStatus,
        courierName: String? = null,
    ): Result<Unit> {
        var docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "ID pesanan tidak valid." }
            val docRef = ordersCollection().document(orderId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (courierName != null) {
                updates["courierName"] = courierName.trim().take(60)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun customerCancelOrder(orderId: String): Result<Unit> {
        var docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "ID pesanan tidak valid." }
            val docRef = ordersCollection().document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to OrderStatus.DIBATALKAN.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun customerConfirmReceived(orderId: String): Result<Unit> {
        var docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "ID pesanan tidak valid." }
            val docRef = ordersCollection().document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to OrderStatus.SELESAI.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePickupDetails(
        orderId: String,
        pickupAddress: String,
        pickupDate: String,
        pickupSlot: String,
        phoneNumber: String,
        notes: String,
    ): Result<Unit> {
        var docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "ID pesanan tidak valid." }
            val cleanAddress = pickupAddress.trim()
            require(cleanAddress.length in 5..250) { "Alamat penjemputan minimal 5 karakter." }

            val docRef = ordersCollection().document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pickupAddress" to cleanAddress,
                    "pickupDate" to pickupDate.trim().take(30),
                    "pickupSlot" to pickupSlot.trim().take(30),
                    "phoneNumber" to phoneNumber.trim().take(20),
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        var docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "ID pesanan tidak valid." }
            val docRef = ordersCollection().document(orderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(
        outletName: String,
        whatsappNumber: String,
        openHours: String,
        storeOpen: Boolean,
        deliveryFee: Int,
        freeDeliveryMinKg: Int,
        announcement: String,
    ): Result<Unit> {
        val docPath = "store_config/main"
        return try {
            requireUserId()
            val payload = mapOf(
                "outletName" to outletName.trim().ifBlank { "SayyidahLaundry Pusat" }.take(80),
                "whatsappNumber" to whatsappNumber.trim().take(25),
                "openHours" to openHours.trim().ifBlank { "07:00 - 21:00" }.take(60),
                "storeOpen" to storeOpen,
                "deliveryFee" to deliveryFee.coerceIn(0, 100000),
                "freeDeliveryMinKg" to freeDeliveryMinKg.coerceIn(1, 50),
                "announcement" to announcement.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val snap = storeConfigDoc().get().await()
            if (snap.exists()) {
                storeConfigDoc().update(payload).await()
            } else {
                storeConfigDoc().set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAddress(
        existingId: String? = null,
        label: String,
        recipientName: String,
        phoneNumber: String,
        fullAddress: String,
        landmark: String,
        primaryAddress: Boolean,
        currentAddresses: List<SavedAddress>,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/addresses"
        return try {
            val uid = requireUserId()
            val cleanLabel = label.trim().ifBlank { "Rumah" }.take(40)
            val cleanRecipient = recipientName.trim().ifBlank { "Pelanggan" }.take(80)
            val cleanPhone = phoneNumber.trim().take(20)
            val cleanAddress = fullAddress.trim()
            val cleanLandmark = landmark.trim().take(120)

            require(cleanAddress.length in 5..250) {
                "Alamat lengkap minimal 5 karakter."
            }

            if (primaryAddress) {
                currentAddresses.filter { it.primaryAddress && it.id != existingId }.forEach { other ->
                    addressesCollection(uid).document(other.id).update(
                        mapOf(
                            "primaryAddress" to false,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            if (existingId.isNullOrBlank()) {
                val docRef = addressesCollection(uid).document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "label" to cleanLabel,
                        "recipientName" to cleanRecipient,
                        "phoneNumber" to cleanPhone,
                        "fullAddress" to cleanAddress,
                        "landmark" to cleanLandmark,
                        "primaryAddress" to primaryAddress,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val docRef = addressesCollection(uid).document(existingId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "label" to cleanLabel,
                        "recipientName" to cleanRecipient,
                        "phoneNumber" to cleanPhone,
                        "fullAddress" to cleanAddress,
                        "landmark" to cleanLandmark,
                        "primaryAddress" to primaryAddress,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/addresses/$addressId"
        return try {
            val uid = requireUserId()
            val docRef = addressesCollection(uid).document(addressId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(
        currentSettings: UserSettings?,
        displayName: String,
        phoneNumber: String,
        defaultFragrance: FragranceOption,
        defaultNotes: String,
        outletName: String,
        notificationsEnabled: Boolean,
        pickupReminderEnabled: Boolean,
        darkModeEnabled: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profile/main"
        return try {
            val uid = requireUserId()
            val docRef = profileDocument(uid)
            docPath = docRef.path

            val cleanName = displayName.trim().ifBlank { "Pelanggan" }.take(80)
            val cleanPhone = phoneNumber.trim().take(20)
            val cleanNotes = defaultNotes.trim().take(200)
            val cleanOutlet = outletName.trim().ifBlank { "SayyidahLaundry Pusat" }.take(80)

            val snap = docRef.get().await()
            if (snap.exists() || currentSettings != null) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "phoneNumber" to cleanPhone,
                        "defaultFragrance" to defaultFragrance.name,
                        "defaultNotes" to cleanNotes,
                        "outletName" to cleanOutlet,
                        "notificationsEnabled" to notificationsEnabled,
                        "pickupReminderEnabled" to pickupReminderEnabled,
                        "darkModeEnabled" to darkModeEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "phoneNumber" to cleanPhone,
                        "defaultFragrance" to defaultFragrance.name,
                        "defaultNotes" to cleanNotes,
                        "outletName" to cleanOutlet,
                        "notificationsEnabled" to notificationsEnabled,
                        "pickupReminderEnabled" to pickupReminderEnabled,
                        "darkModeEnabled" to darkModeEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes the authenticated user's personal profile, saved addresses, and terminal orders
     * in compliance with Google Play User Data Policy and Apple App Store Guideline 5.1.1(v).
     * Active non-terminal orders are kept intact for ongoing pickup/delivery fulfillment.
     */
    suspend fun deleteAccountPersonalData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()

            val addressesSnap = addressesCollection(uid).get().await()
            addressesSnap.documents.forEach { doc ->
                docPath = doc.reference.path
                doc.reference.delete().await()
            }

            val profileRef = profileDocument(uid)
            docPath = profileRef.path
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                profileRef.delete().await()
            }

            val ownOrdersSnap = ordersCollection().whereEqualTo("userId", uid).get().await()
            ownOrdersSnap.documents.forEach { doc ->
                val status = OrderStatus.fromRaw(doc.getString("status").orEmpty())
                if (status.isTerminal) {
                    docPath = doc.reference.path
                    doc.reference.delete().await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
