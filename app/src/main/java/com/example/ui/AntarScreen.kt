package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LaundryOrder
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.ui.theme.StatusDeliveringFg
import com.example.ui.theme.StatusDoneFg
import com.example.ui.theme.StatusReadyFg

private enum class DeliveryFilter(val label: String) {
    READY("Siap Antar"),
    ON_WAY("Diantar"),
    DELIVERED("Terkirim"),
}

@Composable
fun AntarScreen(
    isOwnerView: Boolean,
    ordersState: UiState<List<LaundryOrder>>,
    onOpenOrderDetail: (LaundryOrder) -> Unit,
    onAdvanceByOwner: (LaundryOrder, OrderStatus) -> Unit,
    onConfirmReceivedByCustomer: (LaundryOrder) -> Unit,
    onGoToOrderTab: () -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(DeliveryFilter.READY) }

    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val readyCount = allOrders.count { it.parsedStatus == OrderStatus.SIAP_DIANTAR }
    val onWayCount = allOrders.count { it.parsedStatus == OrderStatus.DIANTAR }
    val deliveredCount = allOrders.count { it.parsedStatus == OrderStatus.SELESAI }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("antar_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = if (isOwnerView) "Antar Kurir (Live)" else "Pengantaran (Antar)",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (isOwnerView) {
                        "Kelola pengiriman cucian selesai ke alamat pelanggan"
                    } else {
                        "Pantau status pengiriman cucian bersih menuju alamat Anda"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_courier_delivery_1797689664908),
                        contentDescription = stringResource(R.string.cd_courier_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 112.dp, height = 84.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOwnerView) "Antrean Kirim Real-Time" else "Antar Rapi & Tepat Waktu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$readyCount siap diantar · $onWayCount sedang di jalan. Kurir: SIDDIQ · Cuci/Gosok: AYU.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStatCard(
                    label = "Siap Antar",
                    count = readyCount,
                    accent = StatusReadyFg,
                    icon = Icons.Rounded.Schedule,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = DeliveryFilter.READY },
                )
                SummaryStatCard(
                    label = "Diantar",
                    count = onWayCount,
                    accent = StatusDeliveringFg,
                    icon = Icons.Rounded.LocalShipping,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = DeliveryFilter.ON_WAY },
                )
                SummaryStatCard(
                    label = "Terkirim",
                    count = deliveredCount,
                    accent = StatusDoneFg,
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = DeliveryFilter.DELIVERED },
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeliveryFilter.entries.forEach { filter ->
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
                        title = "Gagal memuat pengantaran",
                        subtitle = ordersState.message,
                    )
                }
            }
            is UiState.Success -> {
                val filtered = when (selectedFilter) {
                    DeliveryFilter.READY -> allOrders.filter { it.parsedStatus == OrderStatus.SIAP_DIANTAR }
                    DeliveryFilter.ON_WAY -> allOrders.filter { it.parsedStatus == OrderStatus.DIANTAR }
                    DeliveryFilter.DELIVERED -> allOrders.filter { it.parsedStatus == OrderStatus.SELESAI }
                }

                if (filtered.isEmpty()) {
                    item {
                        val (title, subtitle) = when (selectedFilter) {
                            DeliveryFilter.READY -> "Belum ada cucian siap diantar" to "Pesanan yang selesai dicuci akan tampil otomatis di sini."
                            DeliveryFilter.ON_WAY -> "Tidak ada kurir sedang mengantar" to "Cucian yang sedang dikirim kurir akan muncul di tab ini."
                            DeliveryFilter.DELIVERED -> "Belum ada riwayat terkirim" to "Pesanan yang telah diterima pelanggan tercatat rapi di sini."
                        }
                        EmptyStateCard(
                            icon = Icons.Rounded.LocalShipping,
                            title = title,
                            subtitle = subtitle,
                            actionLabel = "Lihat Semua Order",
                            onAction = onGoToOrderTab,
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { order ->
                        val actionLabel = if (isOwnerView) {
                            when (order.parsedStatus) {
                                OrderStatus.SIAP_DIANTAR -> "Mulai Antar"
                                OrderStatus.DIANTAR -> "Tandai Terkirim"
                                else -> null
                            }
                        } else if (order.parsedStatus == OrderStatus.DIANTAR) {
                            "Cucian Diterima"
                        } else {
                            null
                        }

                        val actionHandler: (() -> Unit)? = if (isOwnerView) {
                            when (order.parsedStatus) {
                                OrderStatus.SIAP_DIANTAR -> { { onAdvanceByOwner(order, OrderStatus.DIANTAR) } }
                                OrderStatus.DIANTAR -> { { onAdvanceByOwner(order, OrderStatus.SELESAI) } }
                                else -> null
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
                            secondaryInfoLabel = "Antar: ${order.deliveryDate}, ${order.deliverySlot}",
                        )
                    }
                }
            }
        }
    }
}
