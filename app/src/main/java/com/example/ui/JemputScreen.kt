package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LaundryDefaults
import com.example.data.LaundryOrder
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.ui.theme.StatusPickedFg
import com.example.ui.theme.StatusWaitingFg
import com.example.ui.theme.StatusWashingFg

private enum class PickupFilter(val label: String) {
    WAITING("Menunggu Jemput"),
    PICKED("Dijemput"),
    WASHING("Proses Cuci"),
}

@Composable
fun JemputScreen(
    isOwnerView: Boolean,
    ordersState: UiState<List<LaundryOrder>>,
    onSchedulePickup: () -> Unit,
    onOpenOrderDetail: (LaundryOrder) -> Unit,
    onAdvanceByOwner: (LaundryOrder, OrderStatus) -> Unit,
    onUpdatePickupDetails: (
        order: LaundryOrder,
        pickupAddress: String,
        pickupDate: String,
        pickupSlot: String,
        phoneNumber: String,
        notes: String,
    ) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(PickupFilter.WAITING) }
    var editingPickupOrder by remember { mutableStateOf<LaundryOrder?>(null) }

    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val waitingCount = allOrders.count { it.parsedStatus == OrderStatus.MENUNGGU_JEMPUT }
    val pickedCount = allOrders.count { it.parsedStatus == OrderStatus.DIJEMPUT }
    val washingCount = allOrders.count { it.parsedStatus == OrderStatus.PROSES_CUCI }

    editingPickupOrder?.let { order ->
        EditPickupDialog(
            order = order,
            onDismiss = { editingPickupOrder = null },
            onSave = { addr, date, slot, phone, note ->
                onUpdatePickupDetails(order, addr, date, slot, phone, note)
                editingPickupOrder = null
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("jemput_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOwnerView) "Antrean Jemput Masuk" else "Penjemputan (Jemput)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (isOwnerView) {
                            "Terima permintaan jemput pelanggan & proses cucian"
                        } else {
                            "Atur jadwal penjemputan cucian kotor dari lokasi Anda"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!isOwnerView) {
                    Button(
                        onClick = onSchedulePickup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("jemput_schedule_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Jemput")
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TwoWheeler,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = if (isOwnerView) {
                            "Kurir penjemput: SIDDIQ · Pencuci/Penggosok: AYU. Klik kartu order untuk mengatur jarak km, ongkos jemput (≥ 2 km Rp 5.000), & berat aktual."
                        } else {
                            "Kurir penjemput: SIDDIQ · Pencuci/Penggosok: AYU. Jarak < 2 km gratis, jarak ≥ 2 km dikenakan ongkos penjemputan Rp 5.000 (08:00 - 21:00)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStatCard(
                    label = "Menunggu",
                    count = waitingCount,
                    accent = StatusWaitingFg,
                    icon = Icons.Rounded.Inventory2,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = PickupFilter.WAITING },
                )
                SummaryStatCard(
                    label = "Dijemput",
                    count = pickedCount,
                    accent = StatusPickedFg,
                    icon = Icons.Rounded.TwoWheeler,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = PickupFilter.PICKED },
                )
                SummaryStatCard(
                    label = "Dicuci",
                    count = washingCount,
                    accent = StatusWashingFg,
                    icon = Icons.Rounded.LocalLaundryService,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = PickupFilter.WASHING },
                )
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PickupFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                    )
                }
            }
        }

        when (ordersState) {
            UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ErrorOutline,
                        title = "Gagal memuat jadwal jemput",
                        subtitle = ordersState.message,
                    )
                }
            }
            is UiState.Success -> {
                val filtered = when (selectedFilter) {
                    PickupFilter.WAITING -> allOrders.filter { it.parsedStatus == OrderStatus.MENUNGGU_JEMPUT }
                    PickupFilter.PICKED -> allOrders.filter { it.parsedStatus == OrderStatus.DIJEMPUT }
                    PickupFilter.WASHING -> allOrders.filter { it.parsedStatus == OrderStatus.PROSES_CUCI }
                }

                if (filtered.isEmpty()) {
                    item {
                        val (title, subtitle) = when (selectedFilter) {
                            PickupFilter.WAITING -> "Belum ada antrean jemput" to if (isOwnerView) {
                                "Permintaan jemput baru dari pelanggan akan langsung tampil di sini."
                            } else {
                                "Jadwalkan penjemputan cucian kotor dari rumah atau kantor Anda sekarang."
                            }
                            PickupFilter.PICKED -> "Belum ada cucian dalam penjemputan" to "Pesanan yang sedang diambil kurir akan tampil di sini."
                            PickupFilter.WASHING -> "Tidak ada cucian sedang dicuci" to "Cucian yang tiba di outlet akan diproses di sini."
                        }
                        EmptyStateCard(
                            icon = Icons.Rounded.Inventory2,
                            title = title,
                            subtitle = subtitle,
                            actionLabel = if (!isOwnerView && selectedFilter == PickupFilter.WAITING) "Jadwalkan Jemput" else null,
                            onAction = if (!isOwnerView && selectedFilter == PickupFilter.WAITING) onSchedulePickup else null,
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { order ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LaundryOrderCard(
                                order = order,
                                showCustomerName = isOwnerView,
                                onClick = { onOpenOrderDetail(order) },
                                primaryActionLabel = if (isOwnerView) order.parsedStatus.nextActionLabel else null,
                                onPrimaryAction = if (isOwnerView) {
                                    order.parsedStatus.nextStatus?.let { next ->
                                        { onAdvanceByOwner(order, next) }
                                    }
                                } else null,
                            )
                            if (!isOwnerView && order.parsedStatus == OrderStatus.MENUNGGU_JEMPUT) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editingPickupOrder = order }) {
                                        Icon(Icons.Rounded.EditCalendar, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Ubah Jadwal / Alamat Jemput")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditPickupDialog(
    order: LaundryOrder,
    onDismiss: () -> Unit,
    onSave: (address: String, date: String, slot: String, phone: String, notes: String) -> Unit,
) {
    var address by remember(order) { mutableStateOf(order.pickupAddress) }
    var date by remember(order) { mutableStateOf(order.pickupDate) }
    var slot by remember(order) { mutableStateOf(order.pickupSlot) }
    var phone by remember(order) { mutableStateOf(order.phoneNumber) }
    var notes by remember(order) { mutableStateOf(order.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Jadwal Jemput") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = order.orderCode, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 250) address = it },
                    label = { Text("Alamat Penjemputan") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LaundryDefaults.dateOptions.forEach { d ->
                        FilterChip(selected = date == d, onClick = { date = d }, label = { Text(d) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LaundryDefaults.timeSlots.forEach { s ->
                        FilterChip(selected = slot == s, onClick = { slot = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 20) phone = it },
                    label = { Text("No. HP / WA") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Catatan") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(address, date, slot, phone, notes) }, enabled = address.trim().length >= 5) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
