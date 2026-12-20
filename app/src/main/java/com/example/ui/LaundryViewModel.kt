package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRole
import com.example.data.AppTab
import com.example.data.FragranceOption
import com.example.data.LaundryOrder
import com.example.data.LaundryRepository
import com.example.data.LaundryServiceType
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.SavedAddress
import com.example.data.StoreConfig
import com.example.data.UiState
import com.example.data.UserSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LaundryViewModel(
    private val repository: LaundryRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val isOwnerAccount: Boolean,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    // Verified owner starts in OWNER mode and can switch to CUSTOMER to place test orders.
    // Non-owner Google accounts are strictly locked to CUSTOMER mode.
    private val _activeRole = MutableStateFlow(if (isOwnerAccount) AppRole.OWNER else AppRole.CUSTOMER)
    val activeRole: StateFlow<AppRole> = _activeRole.asStateFlow()

    private val _showCreateOrderSheet = MutableStateFlow(false)
    val showCreateOrderSheet: StateFlow<Boolean> = _showCreateOrderSheet.asStateFlow()

    private val _preselectedService = MutableStateFlow(LaundryServiceType.CUCI_KOMPLIT)
    val preselectedService: StateFlow<LaundryServiceType> = _preselectedService.asStateFlow()

    private val _selectedOrderForDetail = MutableStateFlow<LaundryOrder?>(null)
    val selectedOrderForDetail: StateFlow<LaundryOrder?> = _selectedOrderForDetail.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // Track previous snapshot for real-time in-app notifications
    private var lastRoleSeen: AppRole? = null
    private var previousOrdersById: Map<String, LaundryOrder>? = null

    val storeConfigState: StateFlow<UiState<StoreConfig>> = repository.observeStoreConfig(currentUserId)
        .map<StoreConfig, UiState<StoreConfig>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing store config", rootError)
            emit(UiState.Success(StoreConfig()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(StoreConfig()),
        )

    val ordersState: StateFlow<UiState<List<LaundryOrder>>> = _activeRole
        .flatMapLatest { role ->
            val ownerView = isOwnerAccount && role == AppRole.OWNER
            if (lastRoleSeen != role) {
                lastRoleSeen = role
                previousOrdersById = null
            }
            repository.observeOrders(currentUserId, isOwnerView = ownerView)
                .map<List<LaundryOrder>, UiState<List<LaundryOrder>>> { list ->
                    detectLiveChanges(list, ownerView)
                    val currentDetail = _selectedOrderForDetail.value
                    if (currentDetail != null) {
                        _selectedOrderForDetail.value = list.firstOrNull { it.id == currentDetail.id }
                    }
                    UiState.Success(list)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing orders", rootError)
                    emit(UiState.Error(rootError.message ?: "Gagal memuat daftar pesanan."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val addressesState: StateFlow<UiState<List<SavedAddress>>> = repository.observeAddresses(currentUserId)
        .map<List<SavedAddress>, UiState<List<SavedAddress>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing addresses", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuat daftar alamat."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val settingsState: StateFlow<UiState<UserSettings?>> = repository.observeSettings(currentUserId)
        .map<UserSettings?, UiState<UserSettings?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing settings", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuat pengaturan."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun detectLiveChanges(newList: List<LaundryOrder>, ownerView: Boolean) {
        val prev = previousOrdersById
        val nextMap = newList.associateBy { it.id }
        if (prev != null) {
            if (ownerView) {
                val brandNew = newList.firstOrNull {
                    it.id !in prev && it.parsedStatus == OrderStatus.MENUNGGU_JEMPUT
                }
                if (brandNew != null) {
                    _messages.tryEmit("Order baru masuk: ${brandNew.customerName} (${brandNew.orderCode})")
                }
            } else {
                val updated = newList.firstOrNull { order ->
                    val old = prev[order.id]
                    old != null && (
                        old.status != order.status ||
                            old.paymentStatus != order.paymentStatus ||
                            (old.staffNote != order.staffNote && order.staffNote.isNotBlank())
                        )
                }
                if (updated != null) {
                    val old = prev[updated.id]
                    when {
                        old?.status != updated.status ->
                            _messages.tryEmit("Update ${updated.orderCode}: ${updated.parsedStatus.label}")
                        old?.paymentStatus != updated.paymentStatus ->
                            _messages.tryEmit("Pembayaran ${updated.orderCode}: ${updated.parsedPaymentStatus.label}")
                        else ->
                            _messages.tryEmit("Pesan baru dari outlet (${updated.orderCode})")
                    }
                }
            }
        }
        previousOrdersById = nextMap
    }

    fun switchRole(role: AppRole) {
        if (!isOwnerAccount) return
        _selectedOrderForDetail.value = null
        _showCreateOrderSheet.value = false
        _activeRole.value = role
        _messages.tryEmit("Beralih ke Mode ${role.label}")
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun openCreateOrder(serviceType: LaundryServiceType = LaundryServiceType.CUCI_KOMPLIT) {
        val store = (storeConfigState.value as? UiState.Success)?.data ?: StoreConfig()
        if (!store.storeOpen && _activeRole.value == AppRole.CUSTOMER) {
            _messages.tryEmit("Maaf, SayyidahLaundry sedang tutup sementara. Jam buka: ${store.openHours}")
            return
        }
        _preselectedService.value = serviceType
        _showCreateOrderSheet.value = true
    }

    fun closeCreateOrder() {
        _showCreateOrderSheet.value = false
    }

    fun openOrderDetail(order: LaundryOrder) {
        _selectedOrderForDetail.value = order
    }

    fun closeOrderDetail() {
        _selectedOrderForDetail.value = null
    }

    fun createOrder(
        serviceType: LaundryServiceType,
        quantity: Int,
        pickupDistanceKm: Int,
        fragrance: FragranceOption,
        customerName: String,
        phoneNumber: String,
        pickupAddress: String,
        pickupDate: String,
        pickupSlot: String,
        notes: String,
        paymentMethod: PaymentMethod,
    ) {
        if (pickupAddress.trim().length < 5) {
            _messages.tryEmit("Alamat penjemputan minimal 5 karakter.")
            return
        }
        val store = (storeConfigState.value as? UiState.Success)?.data ?: StoreConfig()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createOrder(
                serviceType = serviceType,
                quantity = quantity,
                pickupDistanceKm = pickupDistanceKm,
                fragrance = fragrance,
                customerName = customerName.ifBlank { userDisplayName.ifBlank { "Pelanggan" } },
                customerEmail = userEmail,
                phoneNumber = phoneNumber,
                pickupAddress = pickupAddress,
                pickupDate = pickupDate,
                pickupSlot = pickupSlot,
                notes = notes,
                paymentMethod = paymentMethod,
                storeConfig = store,
            )
            _isMutating.value = false
            result.onSuccess { code ->
                _showCreateOrderSheet.value = false
                _messages.tryEmit("Pesanan $code terkirim ke SayyidahLaundry!")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal membuat pesanan.")
            }
        }
    }

    fun advanceOrderStatusByOwner(
        order: LaundryOrder,
        targetStatus: OrderStatus,
        courierName: String? = null,
    ) {
        if (!isOwnerAccount) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.advanceOrderStatusByOwner(
                orderId = order.id,
                newStatus = targetStatus,
                courierName = courierName,
            )
            _isMutating.value = false
            result.onSuccess {
                _messages.tryEmit("Status ${order.orderCode} → ${targetStatus.label}")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal memperbarui status.")
            }
        }
    }

    fun updateOrderByOwner(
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
    ) {
        if (!isOwnerAccount) return
        val store = (storeConfigState.value as? UiState.Success)?.data ?: StoreConfig()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateOrderByOwner(
                order = order,
                newStatus = newStatus,
                quantity = quantity,
                pickupDistanceKm = pickupDistanceKm,
                courierName = courierName,
                washerName = washerName,
                paymentStatus = paymentStatus,
                deliveryDate = deliveryDate,
                deliverySlot = deliverySlot,
                staffNote = staffNote,
                storeConfig = store,
            )
            _isMutating.value = false
            result.onSuccess {
                _messages.tryEmit("Pesanan ${order.orderCode} diperbarui & tersinkronisasi.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal menyimpan perubahan pesanan.")
            }
        }
    }

    fun customerCancelOrder(order: LaundryOrder) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.customerCancelOrder(order.id)
            _isMutating.value = false
            result.onSuccess {
                _messages.tryEmit("Pesanan ${order.orderCode} dibatalkan.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Tidak dapat membatalkan pesanan.")
            }
        }
    }

    fun customerConfirmReceived(order: LaundryOrder) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.customerConfirmReceived(order.id)
            _isMutating.value = false
            result.onSuccess {
                _messages.tryEmit("Terima kasih! Pesanan ${order.orderCode} selesai.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal mengonfirmasi pesanan diterima.")
            }
        }
    }

    fun updatePickupDetails(
        order: LaundryOrder,
        pickupAddress: String,
        pickupDate: String,
        pickupSlot: String,
        phoneNumber: String,
        notes: String,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updatePickupDetails(
                orderId = order.id,
                pickupAddress = pickupAddress,
                pickupDate = pickupDate,
                pickupSlot = pickupSlot,
                phoneNumber = phoneNumber,
                notes = notes,
            )
            _isMutating.value = false
            result.onSuccess {
                _messages.tryEmit("Jadwal jemput ${order.orderCode} diperbarui.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal memperbarui jadwal jemput.")
            }
        }
    }

    fun deleteOrder(order: LaundryOrder) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteOrder(order.id)
            _isMutating.value = false
            result.onSuccess {
                _selectedOrderForDetail.value = null
                _messages.tryEmit("Pesanan ${order.orderCode} dihapus.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal menghapus pesanan.")
            }
        }
    }

    fun saveStoreConfig(
        outletName: String,
        whatsappNumber: String,
        openHours: String,
        storeOpen: Boolean,
        deliveryFee: Int,
        freeDeliveryMinKg: Int,
        announcement: String,
        showToast: Boolean = true,
    ) {
        if (!isOwnerAccount) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveStoreConfig(
                outletName = outletName,
                whatsappNumber = whatsappNumber,
                openHours = openHours,
                storeOpen = storeOpen,
                deliveryFee = deliveryFee,
                freeDeliveryMinKg = freeDeliveryMinKg,
                announcement = announcement,
            )
            _isMutating.value = false
            result.onSuccess {
                if (showToast) _messages.tryEmit("Pengaturan toko tersinkron ke semua pelanggan.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal menyimpan pengaturan toko.")
            }
        }
    }

    fun saveAddress(
        existingId: String? = null,
        label: String,
        recipientName: String,
        phoneNumber: String,
        fullAddress: String,
        landmark: String,
        primaryAddress: Boolean,
        onDone: () -> Unit = {},
    ) {
        val currentList = (addressesState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveAddress(
                existingId = existingId,
                label = label,
                recipientName = recipientName.ifBlank { userDisplayName.ifBlank { "Pelanggan" } },
                phoneNumber = phoneNumber,
                fullAddress = fullAddress,
                landmark = landmark,
                primaryAddress = primaryAddress,
                currentAddresses = currentList,
            )
            _isMutating.value = false
            result.onSuccess {
                _messages.tryEmit(if (existingId == null) "Alamat baru disimpan." else "Alamat diperbarui.")
                onDone()
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal menyimpan alamat.")
            }
        }
    }

    fun setPrimaryAddress(address: SavedAddress) {
        saveAddress(
            existingId = address.id,
            label = address.label,
            recipientName = address.recipientName,
            phoneNumber = address.phoneNumber,
            fullAddress = address.fullAddress,
            landmark = address.landmark,
            primaryAddress = true,
        )
    }

    fun deleteAddress(address: SavedAddress) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteAddress(address.id)
            _isMutating.value = false
            result.onSuccess {
                _messages.tryEmit("Alamat \"${address.label}\" dihapus.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal menghapus alamat.")
            }
        }
    }

    fun saveSettings(
        displayName: String,
        phoneNumber: String,
        defaultFragrance: FragranceOption,
        defaultNotes: String,
        outletName: String,
        notificationsEnabled: Boolean,
        pickupReminderEnabled: Boolean,
        darkModeEnabled: Boolean,
        showToast: Boolean = true,
    ) {
        val current = (settingsState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveSettings(
                currentSettings = current,
                displayName = displayName.ifBlank { userDisplayName.ifBlank { "Pelanggan" } },
                phoneNumber = phoneNumber,
                defaultFragrance = defaultFragrance,
                defaultNotes = defaultNotes,
                outletName = outletName,
                notificationsEnabled = notificationsEnabled,
                pickupReminderEnabled = pickupReminderEnabled,
                darkModeEnabled = darkModeEnabled,
            )
            _isMutating.value = false
            result.onSuccess {
                if (showToast) _messages.tryEmit("Pengaturan berhasil disimpan.")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Gagal menyimpan pengaturan.")
            }
        }
    }

    fun showMessage(message: String) {
        _messages.tryEmit(message)
    }

    suspend fun deleteAccountPersonalData(): Result<Unit> {
        _isMutating.value = true
        val result = repository.deleteAccountPersonalData()
        _isMutating.value = false
        return result
    }

    private companion object {
        const val TAG = "LaundryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
