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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.LaundryOrder
import com.example.data.LaundryServiceType
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.formatRupiah

private enum class OrderFilter(val label: String) {
    ALL("Semua"),
    PICKUP("Jemput"),
    WASHING("Proses"),
    DELIVERY("Antar"),
    DONE("Selesai"),
    CANCELLED("Batal"),
}

@Composable
fun OrderScreen(
    isOwnerView: Boolean,
    ordersState: UiState<List<LaundryOrder>>,
    onCreateOrder: (LaundryServiceType) -> Unit,
    onOpenOrderDetail: (LaundryOrder) -> Unit,
    onAdvanceByOwner: (LaundryOrder, OrderStatus) -> Unit,
    onConfirmReceivedByCustomer: (LaundryOrder) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(OrderFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("order_screen"),
    ) {
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isOwnerView) "Semua Order Masuk" else "Pesanan Saya",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (isOwnerView) {
                        "Sinkron real-time dengan seluruh pelanggan"
                    } else {
                        "Status diperbarui live oleh SayyidahLaundry"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!isOwnerView) {
                Button(
                    onClick = { onCreateOrder(LaundryServiceType.CUCI_KOMPLIT) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("order_new_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Buat")
                }
            }
        }

        if (isOwnerView) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama pelanggan, kode order, atau alamat...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OrderFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when (ordersState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyStateCard(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Gagal memuat pesanan",
                    subtitle = ordersState.message,
                )
            }
            is UiState.Success -> {
                val allOrders = ordersState.data
                val filtered = remember(allOrders, selectedFilter, searchQuery, isOwnerView) {
                    val byStatus = when (selectedFilter) {
                        OrderFilter.ALL -> allOrders
                        OrderFilter.PICKUP -> allOrders.filter {
                            it.parsedStatus == OrderStatus.MENUNGGU_JEMPUT || it.parsedStatus == OrderStatus.DIJEMPUT
                        }
                        OrderFilter.WASHING -> allOrders.filter { it.parsedStatus == OrderStatus.PROSES_CUCI }
                        OrderFilter.DELIVERY -> allOrders.filter {
                            it.parsedStatus == OrderStatus.SIAP_DIANTAR || it.parsedStatus == OrderStatus.DIANTAR
                        }
                        OrderFilter.DONE -> allOrders.filter { it.parsedStatus == OrderStatus.SELESAI }
                        OrderFilter.CANCELLED -> allOrders.filter { it.parsedStatus == OrderStatus.DIBATALKAN }
                    }
                    val q = searchQuery.trim().lowercase()
                    if (isOwnerView && q.isNotEmpty()) {
                        byStatus.filter {
                            it.customerName.lowercase().contains(q) ||
                                it.orderCode.lowercase().contains(q) ||
                                it.pickupAddress.lowercase().contains(q) ||
                                it.serviceName.lowercase().contains(q) ||
                                it.displayCourierName.lowercase().contains(q) ||
                                it.displayWasherName.lowercase().contains(q)
                        }
                    } else {
                        byStatus
                    }
                }

                val activeTotal = allOrders.filter { !it.parsedStatus.isTerminal }.sumOf { it.totalPrice }
                if (allOrders.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total Order Aktif (${allOrders.count { !it.parsedStatus.isTerminal }})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = formatRupiah(activeTotal),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = if (allOrders.isEmpty()) {
                            if (isOwnerView) "Belum ada order pelanggan" else "Belum ada pesanan laundry"
                        } else {
                            "Tidak ada pesanan sesuai filter"
                        },
                        subtitle = if (allOrders.isEmpty()) {
                            if (isOwnerView) {
                                "Order yang dikirim pelanggan akan langsung muncul di sini secara live."
                            } else {
                                "Tekan tombol Buat untuk mulai memesan antar jemput di SayyidahLaundry."
                            }
                        } else {
                            "Ubah filter status atau kata kunci pencarian."
                        },
                        actionLabel = if (allOrders.isEmpty() && !isOwnerView) "Buat Order Pertama" else null,
                        onAction = if (allOrders.isEmpty() && !isOwnerView) {
                            { onCreateOrder(LaundryServiceType.CUCI_KOMPLIT) }
                        } else null,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(filtered, key = { it.id }) { order ->
                            val actionLabel = if (isOwnerView) {
                                order.parsedStatus.nextActionLabel
                            } else if (order.parsedStatus == OrderStatus.DIANTAR) {
                                "Cucian Diterima"
                            } else {
                                null
                            }
                            val actionHandler: (() -> Unit)? = if (isOwnerView) {
                                order.parsedStatus.nextStatus?.let { next ->
                                    { onAdvanceByOwner(order, next) }
                                }
                            } else if (order.parsedStatus == OrderStatus.DIANTAR) {
                                { onConfirmReceivedByCustomer(order) }
                            } else {
                                null
                            }

                            LaundryOrderCard(
                                order = order,
                                showCustomerName = isOwnerView,
                                onClick = { onOpenOrderDetail(order) },
                                primaryActionLabel = actionLabel,
                                onPrimaryAction = actionHandler,
                            )
                        }
                    }
                }
            }
        }
    }
}
