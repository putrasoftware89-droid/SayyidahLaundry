package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FragranceOption
import com.example.data.LaundryDefaults
import com.example.data.LaundryOrder
import com.example.data.LaundryServiceType
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.SavedAddress
import com.example.data.StoreConfig
import com.example.data.UserSettings
import com.example.data.formatRupiah
import com.example.data.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrderSheet(
    initialService: LaundryServiceType,
    storeConfig: StoreConfig,
    savedAddresses: List<SavedAddress>,
    settings: UserSettings?,
    defaultCustomerName: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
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
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val primaryAddr = remember(savedAddresses) {
        savedAddresses.firstOrNull { it.primaryAddress } ?: savedAddresses.firstOrNull()
    }

    var selectedService by remember(initialService) { mutableStateOf(initialService) }
    var quantity by remember { mutableIntStateOf(3) }
    var pickupDistanceKm by remember { mutableIntStateOf(LaundryDefaults.PICKUP_FEE_MIN_DISTANCE_KM) }
    var selectedFragrance by remember(settings) {
        mutableStateOf(settings?.parsedFragrance ?: FragranceOption.OCEAN_BREEZE)
    }
    var customerName by remember(settings, defaultCustomerName) {
        mutableStateOf(settings?.displayName?.ifBlank { defaultCustomerName } ?: defaultCustomerName)
    }
    var phoneNumber by remember(settings, primaryAddr) {
        mutableStateOf(settings?.phoneNumber?.ifBlank { primaryAddr?.phoneNumber.orEmpty() } ?: primaryAddr?.phoneNumber.orEmpty())
    }
    var pickupAddress by remember(primaryAddr) {
        mutableStateOf(primaryAddr?.fullAddress.orEmpty())
    }
    var pickupDate by remember { mutableStateOf("Hari Ini") }
    var pickupSlot by remember { mutableStateOf(LaundryDefaults.timeSlots.first()) }
    var notes by remember(settings) { mutableStateOf(settings?.defaultNotes.orEmpty()) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }

    val subtotal = selectedService.unitPrice * quantity
    val deliveryFee = LaundryDefaults.calculatePickupFee(pickupDistanceKm, storeConfig)
    val totalPrice = subtotal + deliveryFee

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pesan Antar Jemput",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Jarak < 2 km gratis · Jarak ≥ 2 km ${formatRupiah(storeConfig.deliveryFee)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup form order")
                }
            }

            Text("Pilih Layanan Laundry", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LaundryServiceType.entries.forEach { service ->
                    FilterChip(
                        selected = selectedService == service,
                        onClick = { selectedService = service },
                        label = { Text("${service.displayName} (${formatRupiah(service.unitPrice)}/${service.unitLabel})") },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Estimasi ${if (selectedService.unitLabel == "kg") "Berat" else "Jumlah"}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "${formatRupiah(selectedService.unitPrice)} / ${selectedService.unitLabel} (timbang aktual saat jemput)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }, enabled = quantity > 1) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi jumlah")
                        }
                        Text(
                            text = "$quantity ${selectedService.unitLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        IconButton(onClick = { if (quantity < 100) quantity++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah jumlah")
                        }
                    }
                }
            }

            Text("Pilihan Pewangi", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FragranceOption.entries.forEach { option ->
                    FilterChip(
                        selected = selectedFragrance == option,
                        onClick = { selectedFragrance = option },
                        label = { Text(option.label) },
                    )
                }
            }

            if (savedAddresses.isNotEmpty()) {
                Text("Pilih Alamat Tersimpan", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    savedAddresses.forEach { addr ->
                        FilterChip(
                            selected = pickupAddress == addr.fullAddress,
                            onClick = {
                                pickupAddress = addr.fullAddress
                                if (addr.phoneNumber.isNotBlank()) phoneNumber = addr.phoneNumber
                                if (addr.recipientName.isNotBlank()) customerName = addr.recipientName
                            },
                            label = { Text(addr.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = pickupAddress,
                onValueChange = { if (it.length <= 250) pickupAddress = it },
                label = { Text("Alamat Penjemputan & Pengantaran *") },
                placeholder = { Text("Contoh: Jl. Sudirman No. 45, RT 02/05") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_address_input"),
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jarak Penjemputan",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (pickupDistanceKm >= LaundryDefaults.PICKUP_FEE_MIN_DISTANCE_KM) {
                                    "Jarak ≥ 2 km: ongkos penjemputan ${formatRupiah(storeConfig.deliveryFee)}"
                                } else {
                                    "Jarak < 2 km: gratis ongkos penjemputan"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pickupDistanceKm >= LaundryDefaults.PICKUP_FEE_MIN_DISTANCE_KM) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (pickupDistanceKm > 1) pickupDistanceKm-- },
                                enabled = pickupDistanceKm > 1,
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi jarak")
                            }
                            Text(
                                text = "$pickupDistanceKm km",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            IconButton(
                                onClick = { if (pickupDistanceKm < 30) pickupDistanceKm++ },
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah jarak")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LaundryDefaults.distanceQuickOptions.forEach { km ->
                            val chipLabel = if (km < LaundryDefaults.PICKUP_FEE_MIN_DISTANCE_KM) {
                                "$km km (Gratis)"
                            } else if (km == LaundryDefaults.PICKUP_FEE_MIN_DISTANCE_KM) {
                                "$km km (${formatRupiah(storeConfig.deliveryFee)})"
                            } else {
                                "$km km"
                            }
                            FilterChip(
                                selected = pickupDistanceKm == km,
                                onClick = { pickupDistanceKm = km },
                                label = { Text(chipLabel) },
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Kurir Penjemput: ${LaundryDefaults.DEFAULT_COURIER_NAME} · Pencuci/Penggosok: ${LaundryDefaults.DEFAULT_WASHER_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { if (it.length <= 80) customerName = it },
                    label = { Text("Nama Pemesan") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { if (it.length <= 20) phoneNumber = it },
                    label = { Text("No. HP / WA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Text("Jadwal Jemput", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LaundryDefaults.dateOptions.forEach { date ->
                    FilterChip(
                        selected = pickupDate == date,
                        onClick = { pickupDate = date },
                        label = { Text(date) },
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LaundryDefaults.timeSlots.forEach { slot ->
                    FilterChip(
                        selected = pickupSlot == slot,
                        onClick = { pickupSlot = slot },
                        label = { Text(slot) },
                    )
                }
            }

            Text("Metode Pembayaran", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) },
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text("Catatan Khusus (Opsional)") },
                placeholder = { Text("Misal: Pisahkan baju putih, jangan disetrika bagian sablon") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtotal (${selectedService.displayName} x $quantity)", style = MaterialTheme.typography.bodyMedium)
                        Text(formatRupiah(subtotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ongkos Penjemputan ($pickupDistanceKm km)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (deliveryFee == 0) "GRATIS" else formatRupiah(deliveryFee),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (deliveryFee == 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Estimasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = formatRupiah(totalPrice),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        selectedService,
                        quantity,
                        pickupDistanceKm,
                        selectedFragrance,
                        customerName,
                        phoneNumber,
                        pickupAddress,
                        pickupDate,
                        pickupSlot,
                        notes,
                        paymentMethod,
                    )
                },
                enabled = !isSubmitting && pickupAddress.trim().length >= 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_order_button"),
            ) {
                Text(
                    text = if (isSubmitting) "Mengirim Pesanan..." else "Kirim Order ke ${storeConfig.outletName}",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailSheet(
    order: LaundryOrder,
    isOwnerView: Boolean,
    storeConfig: StoreConfig,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onOwnerSave: (
        newStatus: OrderStatus,
        quantity: Int,
        pickupDistanceKm: Int,
        courierName: String,
        washerName: String,
        paymentStatus: PaymentStatus,
        deliveryDate: String,
        deliverySlot: String,
        staffNote: String,
    ) -> Unit,
    onCustomerCancel: () -> Unit,
    onCustomerConfirmReceived: () -> Unit,
    onDeleteOrder: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val status = order.parsedStatus

    // Owner editable state synced with current order
    var editStatus by remember(order.id, order.status) { mutableStateOf(status) }
    var editQuantity by remember(order.id, order.quantity) { mutableIntStateOf(order.quantity.toInt().coerceIn(1, 100)) }
    var editDistanceKm by remember(order.id, order.pickupDistanceKm) {
        mutableIntStateOf(order.pickupDistanceKm.toInt().coerceIn(0, 100))
    }
    var editCourier by remember(order.id, order.courierName) { mutableStateOf(order.displayCourierName) }
    var editWasher by remember(order.id, order.washerName) { mutableStateOf(order.displayWasherName) }
    var editPaymentStatus by remember(order.id, order.paymentStatus) { mutableStateOf(order.parsedPaymentStatus) }
    var editDeliveryDate by remember(order.id, order.deliveryDate) { mutableStateOf(order.deliveryDate) }
    var editDeliverySlot by remember(order.id, order.deliverySlot) { mutableStateOf(order.deliverySlot) }
    var editStaffNote by remember(order.id, order.staffNote) { mutableStateOf(order.staffNote) }

    val recalculatedDelivery = LaundryDefaults.calculatePickupFee(editDistanceKm, storeConfig)
    val recalculatedTotal = (order.unitPrice.toInt() * editQuantity) + recalculatedDelivery

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Batalkan Pesanan?") },
            text = { Text("Pesanan ${order.orderCode} akan dibatalkan dan diinformasikan ke SayyidahLaundry.") },
            confirmButton = {
                TextButton(onClick = {
                    showCancelConfirm = false
                    onCustomerCancel()
                }) {
                    Text("Ya, Batalkan", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showCancelConfirm = false }) { Text("Kembali") } },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Riwayat Pesanan?") },
            text = { Text("Data pesanan ${order.orderCode} akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteOrder()
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") } },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = order.orderCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        PaymentStatusBadge(paymentStatus = order.parsedPaymentStatus)
                    }
                    Text(text = order.serviceName, style = MaterialTheme.typography.headlineSmall)
                }
                OrderStatusBadge(status = status)
            }

            OrderProgressStepper(status = status)

            Text(
                text = status.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (order.staffNote.isNotBlank() && !isOwnerView) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Pesan dari SayyidahLaundry",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = order.staffNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            // Order Info Summary
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    DetailRow("Pelanggan", order.customerName.ifBlank { "-" })
                    if (order.phoneNumber.isNotBlank()) DetailRow("Telepon / WA", order.phoneNumber)
                    if (order.customerEmail.isNotBlank() && isOwnerView) DetailRow("Email", order.customerEmail)
                    DetailRow("Alamat", order.pickupAddress)
                    DetailRow("Jarak Penjemputan", "${order.pickupDistanceKm} km")
                    DetailRow("Jadwal Jemput", "${order.pickupDate}, ${order.pickupSlot}")
                    DetailRow("Estimasi Antar", "${order.deliveryDate}, ${order.deliverySlot}")
                    DetailRow("Kurir Penjemput", order.displayCourierName)
                    DetailRow("Pencuci / Penggosok", order.displayWasherName)
                    DetailRow("Pewangi", order.parsedFragrance.label)
                    DetailRow("Pembayaran", "${order.parsedPaymentMethod.label} (${order.parsedPaymentStatus.label})")
                    if (order.notes.isNotBlank()) DetailRow("Catatan Pelanggan", order.notes)
                    DetailRow("Dibuat", formatTimestamp(order.createdAt))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DetailRow("Rincian", "${order.quantity} ${order.unitLabel} × ${formatRupiah(order.unitPrice)}")
                    DetailRow(
                        "Ongkos Penjemputan",
                        if (order.deliveryFee == 0L) "GRATIS (< 2 km)" else formatRupiah(order.deliveryFee),
                    )
                    DetailRow("Total", formatRupiah(order.totalPrice), bold = true)
                }
            }

            if (isOwnerView) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Panel Kelola Pemilik (Live Sync ke Pelanggan)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                Text("Status Pesanan", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OrderStatus.entries.forEach { s ->
                        FilterChip(
                            selected = editStatus == s,
                            onClick = { editStatus = s },
                            label = { Text(s.label) },
                        )
                    }
                }

                // Actual weight/quantity adjuster
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Berat / Jumlah Aktual", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Total baru: ${formatRupiah(recalculatedTotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (editQuantity > 1) editQuantity-- }, enabled = editQuantity > 1) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi berat")
                            }
                            Text(
                                text = "$editQuantity ${order.unitLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { if (editQuantity < 100) editQuantity++ }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah berat")
                            }
                        }
                    }
                }

                // Actual distance adjuster
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Jarak Penjemputan (km)", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Ongkos: ${if (recalculatedDelivery == 0) "GRATIS (< 2 km)" else formatRupiah(recalculatedDelivery)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (editDistanceKm > 0) editDistanceKm-- }, enabled = editDistanceKm > 0) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi jarak")
                            }
                            Text(
                                text = "$editDistanceKm km",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { if (editDistanceKm < 50) editDistanceKm++ }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah jarak")
                            }
                        }
                    }
                }

                Text("Status Pembayaran", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentStatus.entries.forEach { ps ->
                        FilterChip(
                            selected = editPaymentStatus == ps,
                            onClick = { editPaymentStatus = ps },
                            label = { Text(ps.label) },
                        )
                    }
                }

                Text("Keterangan Kurir Penjemput", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LaundryDefaults.courierSuggestions.forEach { name ->
                        FilterChip(
                            selected = editCourier == name,
                            onClick = { editCourier = name },
                            label = { Text(name) },
                        )
                    }
                }
                OutlinedTextField(
                    value = editCourier,
                    onValueChange = { if (it.length <= 60) editCourier = it },
                    label = { Text("Kurir Penjemput") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Pencuci / Penggosok", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LaundryDefaults.washerSuggestions.forEach { name ->
                        FilterChip(
                            selected = editWasher == name,
                            onClick = { editWasher = name },
                            label = { Text(name) },
                        )
                    }
                }
                OutlinedTextField(
                    value = editWasher,
                    onValueChange = { if (it.length <= 60) editWasher = it },
                    label = { Text("Nama Pencuci / Penggosok") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Jadwal Pengantaran", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LaundryDefaults.dateOptions.forEach { d ->
                        FilterChip(selected = editDeliveryDate == d, onClick = { editDeliveryDate = d }, label = { Text(d) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LaundryDefaults.timeSlots.forEach { s ->
                        FilterChip(selected = editDeliverySlot == s, onClick = { editDeliverySlot = s }, label = { Text(s) })
                    }
                }

                OutlinedTextField(
                    value = editStaffNote,
                    onValueChange = { if (it.length <= 300) editStaffNote = it },
                    label = { Text("Catatan / Pesan untuk Pelanggan") },
                    placeholder = { Text("Misal: Jarak 2 km ongkos penjemputan Rp 5.000") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = {
                        onOwnerSave(
                            editStatus,
                            editQuantity,
                            editDistanceKm,
                            editCourier,
                            editWasher,
                            editPaymentStatus,
                            editDeliveryDate,
                            editDeliverySlot,
                            editStaffNote,
                        )
                    },
                    enabled = !isMutating,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("owner_save_order_button"),
                ) {
                    Text(if (isMutating) "Menyimpan..." else "Simpan & Sinkronkan ke Pelanggan")
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isMutating,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus Pesanan")
                }
            } else {
                // Customer Actions
                if (status == OrderStatus.DIANTAR) {
                    Button(
                        onClick = onCustomerConfirmReceived,
                        enabled = !isMutating,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("customer_confirm_received_button"),
                    ) {
                        Text("Konfirmasi Cucian Diterima (Selesai)")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (status == OrderStatus.MENUNGGU_JEMPUT) {
                        OutlinedButton(
                            onClick = { showCancelConfirm = true },
                            enabled = !isMutating,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Batalkan Pesanan")
                        }
                    }
                    if (status.isTerminal) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = !isMutating,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hapus Riwayat")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}
