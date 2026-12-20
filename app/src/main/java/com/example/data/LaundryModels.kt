package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

enum class AppTab(val route: String, val label: String) {
    HOME("home", "Home"),
    ORDER("order", "Order"),
    ANTAR("antar", "Antar"),
    JEMPUT("jemput", "Jemput"),
    SETTING("setting", "Setting"),
}

enum class AppRole(val label: String) {
    OWNER("Pemilik Laundry"),
    CUSTOMER("Pelanggan"),
}

object StoreOwnerConfig {
    const val OWNER_EMAIL = "putrasoftware89@gmail.com"

    fun isOwnerAccount(email: String?, emailVerified: Boolean): Boolean =
        emailVerified && email?.equals(OWNER_EMAIL, ignoreCase = true) == true
}

enum class LaundryServiceType(
    val displayName: String,
    val unitLabel: String,
    val unitPrice: Int,
    val durationLabel: String,
    val shortDesc: String,
) {
    CUCI_KOMPLIT(
        displayName = "Cuci Komplit",
        unitLabel = "kg",
        unitPrice = 8000,
        durationLabel = "2 Hari",
        shortDesc = "Cuci, kering, setrika uap & lipat rapi",
    ),
    CUCI_KERING(
        displayName = "Cuci Kering",
        unitLabel = "kg",
        unitPrice = 6000,
        durationLabel = "1 Hari",
        shortDesc = "Cuci bersih, pengeringan mesin & lipat",
    ),
    SETRIKA_SAJA(
        displayName = "Setrika Saja",
        unitLabel = "kg",
        unitPrice = 5000,
        durationLabel = "1 Hari",
        shortDesc = "Setrika uap licin, rapi & harum",
    ),
    EXPRESS_6_JAM(
        displayName = "Express 6 Jam",
        unitLabel = "kg",
        unitPrice = 14000,
        durationLabel = "6 Jam",
        shortDesc = "Prioritas kilat cuci komplit hari ini",
    ),
    BED_COVER(
        displayName = "Bed Cover",
        unitLabel = "pcs",
        unitPrice = 25000,
        durationLabel = "2-3 Hari",
        shortDesc = "Cuci higienis selimut, sprei & bed cover",
    ),
    DRY_CLEAN(
        displayName = "Dry Clean",
        unitLabel = "pcs",
        unitPrice = 30000,
        durationLabel = "3 Hari",
        shortDesc = "Perawatan khusus jas, kebaya & gaun",
    );

    companion object {
        fun fromRaw(raw: String): LaundryServiceType =
            entries.firstOrNull { it.name == raw } ?: CUCI_KOMPLIT
    }
}

enum class FragranceOption(val label: String) {
    REGULER("Reguler"),
    LAVENDER("Lavender Fresh"),
    OCEAN_BREEZE("Ocean Breeze"),
    HYPOALLERGENIC("Sensitif / Bayi");

    companion object {
        fun fromRaw(raw: String): FragranceOption =
            entries.firstOrNull { it.name == raw } ?: OCEAN_BREEZE
    }
}

enum class PaymentMethod(val label: String) {
    COD("Tunai (COD)"),
    QRIS("QRIS"),
    TRANSFER("Transfer Bank");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

enum class PaymentStatus(val label: String) {
    BELUM_BAYAR("Belum Bayar"),
    LUNAS("Lunas");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: BELUM_BAYAR
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int, val description: String) {
    MENUNGGU_JEMPUT("Menunggu Jemput", 0, "Pesanan masuk, menunggu kurir penjemput SIDDIQ menjemput cucian"),
    DIJEMPUT("Dijemput", 1, "Kurir penjemput SIDDIQ sedang/telah menjemput cucian dari lokasi"),
    PROSES_CUCI("Sedang Dicuci", 2, "Cucian sedang dicuci & digosok oleh AYU di outlet SayyidahLaundry"),
    SIAP_DIANTAR("Siap Diantar", 3, "Cucian rapi & wangi dari AYU, siap diantar kembali oleh SIDDIQ"),
    DIANTAR("Sedang Diantar", 4, "Kurir SIDDIQ sedang mengantar cucian menuju alamat tujuan"),
    SELESAI("Selesai", 5, "Cucian telah diterima pelanggan dengan baik"),
    DIBATALKAN("Dibatalkan", -1, "Pesanan telah dibatalkan");

    val isTerminal: Boolean
        get() = this == SELESAI || this == DIBATALKAN

    val nextStatus: OrderStatus?
        get() = when (this) {
            MENUNGGU_JEMPUT -> DIJEMPUT
            DIJEMPUT -> PROSES_CUCI
            PROSES_CUCI -> SIAP_DIANTAR
            SIAP_DIANTAR -> DIANTAR
            DIANTAR -> SELESAI
            SELESAI, DIBATALKAN -> null
        }

    val nextActionLabel: String?
        get() = when (this) {
            MENUNGGU_JEMPUT -> "Konfirmasi Dijemput"
            DIJEMPUT -> "Mulai Cuci"
            PROSES_CUCI -> "Selesai Cuci (Siap Antar)"
            SIAP_DIANTAR -> "Mulai Antar"
            DIANTAR -> "Tandai Terkirim"
            SELESAI, DIBATALKAN -> null
        }

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: MENUNGGU_JEMPUT
    }
}

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    val outletName: String = "SayyidahLaundry Pusat",
    val whatsappNumber: String = "",
    val openHours: String = "07:00 - 21:00",
    val storeOpen: Boolean = true,
    val deliveryFee: Long = 5000L,
    val freeDeliveryMinKg: Long = 2L,
    val announcement: String = "Jemput < 2 km gratis · Jarak ≥ 2 km ongkos penjemputan Rp 5.000 · Kurir: SIDDIQ · Pencuci/Penggosok: AYU",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LaundryOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerEmail: String = "",
    val orderCode: String = "",
    val serviceType: String = LaundryServiceType.CUCI_KOMPLIT.name,
    val serviceName: String = LaundryServiceType.CUCI_KOMPLIT.displayName,
    val unitLabel: String = "kg",
    val unitPrice: Long = 8000L,
    val quantity: Long = 3L,
    val pickupDistanceKm: Long = 2L,
    val deliveryFee: Long = 5000L,
    val totalPrice: Long = 29000L,
    val fragrance: String = FragranceOption.OCEAN_BREEZE.name,
    val status: String = OrderStatus.MENUNGGU_JEMPUT.name,
    val customerName: String = "",
    val phoneNumber: String = "",
    val pickupAddress: String = "",
    val pickupDate: String = "Hari Ini",
    val pickupSlot: String = "08:00 - 10:00",
    val deliveryDate: String = "Besok",
    val deliverySlot: String = "16:00 - 18:00",
    val courierName: String = LaundryDefaults.DEFAULT_COURIER_NAME,
    val washerName: String = LaundryDefaults.DEFAULT_WASHER_NAME,
    val notes: String = "",
    val staffNote: String = "",
    val paymentMethod: String = PaymentMethod.COD.name,
    val paymentStatus: String = PaymentStatus.BELUM_BAYAR.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus
        get() = OrderStatus.fromRaw(status)

    val parsedServiceType: LaundryServiceType
        get() = LaundryServiceType.fromRaw(serviceType)

    val parsedFragrance: FragranceOption
        get() = FragranceOption.fromRaw(fragrance)

    val parsedPaymentMethod: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)

    val parsedPaymentStatus: PaymentStatus
        get() = PaymentStatus.fromRaw(paymentStatus)

    val displayCourierName: String
        get() = courierName.ifBlank { LaundryDefaults.DEFAULT_COURIER_NAME }

    val displayWasherName: String
        get() = washerName.ifBlank { LaundryDefaults.DEFAULT_WASHER_NAME }
}

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Rumah",
    val recipientName: String = "",
    val phoneNumber: String = "",
    val fullAddress: String = "",
    val landmark: String = "",
    val primaryAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    val userId: String = "",
    val displayName: String = "",
    val phoneNumber: String = "",
    val defaultFragrance: String = FragranceOption.OCEAN_BREEZE.name,
    val defaultNotes: String = "",
    val outletName: String = "SayyidahLaundry Pusat",
    val notificationsEnabled: Boolean = true,
    val pickupReminderEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedFragrance: FragranceOption
        get() = FragranceOption.fromRaw(defaultFragrance)
}

object LaundryDefaults {
    val dateOptions = listOf("Hari Ini", "Besok", "Lusa")
    val timeSlots = listOf(
        "08:00 - 10:00",
        "10:00 - 12:00",
        "13:00 - 15:00",
        "16:00 - 18:00",
        "19:00 - 21:00",
    )
    val courierSuggestions = listOf(
        "SIDDIQ",
    )
    val washerSuggestions = listOf(
        "AYU",
    )
    val distanceQuickOptions = listOf(1, 2, 3, 4, 5)
    val addressLabels = listOf("Rumah", "Kantor", "Kos", "Apartemen", "Lainnya")

    const val DEFAULT_COURIER_NAME = "SIDDIQ"
    const val DEFAULT_WASHER_NAME = "AYU"
    const val PICKUP_FEE_MIN_DISTANCE_KM = 2
    const val DEFAULT_FREE_DELIVERY_MIN_KG = 2
    const val DEFAULT_DELIVERY_FEE = 5000

    /**
     * Aturan ongkos penjemputan SayyidahLaundry:
     * Jarak < 2 km gratis (Rp 0), jarak >= 2 km dikenakan ongkos penjemputan Rp 5.000 (sesuai storeConfig.deliveryFee).
     */
    fun calculatePickupFee(
        distanceKm: Int,
        storeConfig: StoreConfig = StoreConfig(),
    ): Int {
        val fee = storeConfig.deliveryFee.toInt().coerceAtLeast(0)
        return if (distanceKm >= PICKUP_FEE_MIN_DISTANCE_KM) fee else 0
    }

    fun calculateTotal(
        serviceType: LaundryServiceType,
        quantity: Int,
        distanceKm: Int,
        storeConfig: StoreConfig = StoreConfig(),
    ): Int {
        val subtotal = serviceType.unitPrice * quantity
        return subtotal + calculatePickupFee(distanceKm, storeConfig)
    }
}

fun formatRupiah(amount: Long): String {
    val locale = Locale("in", "ID")
    val formatter = NumberFormat.getNumberInstance(locale)
    return "Rp ${formatter.format(amount)}"
}

fun formatRupiah(amount: Int): String = formatRupiah(amount.toLong())

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("in", "ID"))
    return fmt.format(date)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
