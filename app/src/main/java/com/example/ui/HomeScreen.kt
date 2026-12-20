package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DryCleaning
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Iron
import androidx.compose.material.icons.rounded.KingBed
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppRole
import com.example.data.AppTab
import com.example.data.LaundryOrder
import com.example.data.LaundryServiceType
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.SavedAddress
import com.example.data.StoreConfig
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.data.formatRupiah
import com.example.ui.theme.StatusDoneFg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusWaitingFg
import com.example.ui.theme.StatusWashingFg

@Composable
fun HomeScreen(
    isOwnerAccount: Boolean,
    activeRole: AppRole,
    storeConfig: StoreConfig,
    ordersState: UiState<List<LaundryOrder>>,
    addresses: List<SavedAddress>,
    settings: UserSettings?,
    userDisplayName: String,
    onSwitchRole: (AppRole) -> Unit,
    onToggleStoreOpen: (Boolean) -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onStartOrder: (LaundryServiceType) -> Unit,
    onOpenOrderDetail: (LaundryOrder) -> Unit,
    onAdvanceOrderByOwner: (LaundryOrder, OrderStatus) -> Unit,
) {
    val isOwnerView = isOwnerAccount && activeRole == AppRole.OWNER
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val waitingPickup = orders.count { it.parsedStatus == OrderStatus.MENUNGGU_JEMPUT || it.parsedStatus == OrderStatus.DIJEMPUT }
    val washingCount = orders.count { it.parsedStatus == OrderStatus.PROSES_CUCI }
    val deliveringCount = orders.count { it.parsedStatus == OrderStatus.SIAP_DIANTAR || it.parsedStatus == OrderStatus.DIANTAR }
    val doneCount = orders.count { it.parsedStatus == OrderStatus.SELESAI }
    val paidRevenue = orders.filter { it.parsedPaymentStatus == PaymentStatus.LUNAS && it.parsedStatus != OrderStatus.DIBATALKAN }.sumOf { it.totalPrice }
    val unpaidCount = orders.count { it.parsedPaymentStatus == PaymentStatus.BELUM_BAYAR && it.parsedStatus != OrderStatus.DIBATALKAN }
    val activeOrder = orders.firstOrNull { !it.parsedStatus.isTerminal }

    val greetingName = (settings?.displayName?.ifBlank { userDisplayName } ?: userDisplayName)
        .substringBefore(" ")
        .ifBlank { if (isOwnerView) "Pemilik" else "Pelanggan" }

    val primaryAddress = addresses.firstOrNull { it.primaryAddress } ?: addresses.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Role switcher visible ONLY for the verified store owner
        if (isOwnerAccount) {
            item {
                RoleSwitcherBar(
                    activeRole = activeRole,
                    onSelectRole = onSwitchRole,
                )
            }
        }

        // Greeting Header + Live Store Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isOwnerView) "Dashboard Pemilik" else "Halo, $greetingName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTab(AppTab.SETTING) }
                            .padding(vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isOwnerView) {
                                "${storeConfig.outletName} · ${storeConfig.openHours}"
                            } else {
                                primaryAddress?.let { "${it.label}: ${it.fullAddress}" }
                                    ?: "Atur alamat jemput di Setting"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                StoreLiveStatusBadge(isOpen = storeConfig.storeOpen)
            }
        }

        if (isOwnerView) {
            // OWNER LIVE CONTROL CARD: Open/Close Store + Revenue
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Omzet Lunas (Live)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                Text(
                                    text = formatRupiah(paidRevenue),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (storeConfig.storeOpen) "Outlet Sedang Buka" else "Outlet Sedang Tutup",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "$unpaidCount pesanan belum lunas · ${orders.size} total order",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                                Switch(
                                    checked = storeConfig.storeOpen,
                                    onCheckedChange = onToggleStoreOpen,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // CUSTOMER HERO BANNER
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_laundry_hero_1797689668336),
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xF0082F49),
                                            Color(0xCC0369A1),
                                            Color(0x220284C7),
                                        )
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth(0.76f)) {
                                Text(
                                    text = storeConfig.outletName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Jemput < 2 km gratis · Jarak ≥ 2 km ${formatRupiah(storeConfig.deliveryFee)}. Kurir: SIDDIQ · Cuci/Gosok: AYU.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                            }
                            Button(
                                onClick = { onStartOrder(LaundryServiceType.CUCI_KOMPLIT) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF0369A1),
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("home_quick_order_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (storeConfig.storeOpen) "Pesan Jemput" else "Outlet Tutup",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Live announcement banner from owner
            if (storeConfig.announcement.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = storeConfig.announcement,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        // Real-time Status Summary Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isOwnerView) "Antrean Outlet Real-Time" else "Ringkasan Status Cucian Saya",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryStatCard(
                        label = "Menunggu Jemput",
                        count = waitingPickup,
                        accent = StatusWaitingFg,
                        icon = Icons.Rounded.Inventory2,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(AppTab.JEMPUT) },
                    )
                    SummaryStatCard(
                        label = "Sedang Dicuci",
                        count = washingCount,
                        accent = StatusWashingFg,
                        icon = Icons.Rounded.LocalLaundryService,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(AppTab.ORDER) },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryStatCard(
                        label = "Siap / Diantar",
                        count = deliveringCount,
                        accent = StatusReadyFg,
                        icon = Icons.Rounded.LocalShipping,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(AppTab.ANTAR) },
                    )
                    SummaryStatCard(
                        label = "Selesai",
                        count = doneCount,
                        accent = StatusDoneFg,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(AppTab.ORDER) },
                    )
                }
            }
        }

        if (isOwnerView) {
            val pendingIncoming = orders.filter { it.parsedStatus == OrderStatus.MENUNGGU_JEMPUT }.take(5)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Order Masuk Perlu Dijemput (${pendingIncoming.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = { onSelectTab(AppTab.JEMPUT) }) { Text("Semua") }
                }
            }
            if (pendingIncoming.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "Belum ada antrean jemput baru",
                        subtitle = "Pesanan baru dari pelanggan SayyidahLaundry akan otomatis muncul di sini secara real-time.",
                    )
                }
            } else {
                items(pendingIncoming, key = { it.id }) { order ->
                    LaundryOrderCard(
                        order = order,
                        showCustomerName = true,
                        onClick = { onOpenOrderDetail(order) },
                        primaryActionLabel = "Konfirmasi Dijemput",
                        onPrimaryAction = { onAdvanceOrderByOwner(order, OrderStatus.DIJEMPUT) },
                    )
                }
            }
        } else {
            // Customer Active Order Spotlight + Service Catalog
            if (activeOrder != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Pesanan Aktif Terbaru", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { onSelectTab(AppTab.ORDER) }) { Text("Lihat Semua") }
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                                .clickable { onOpenOrderDetail(activeOrder) },
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = activeOrder.orderCode,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${activeOrder.serviceName} · ${activeOrder.quantity} ${activeOrder.unitLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                    }
                                    OrderStatusBadge(status = activeOrder.parsedStatus)
                                }
                                OrderProgressStepper(status = activeOrder.parsedStatus)
                                Text(
                                    text = "Kurir Penjemput: ${activeOrder.displayCourierName} · Pencuci/Penggosok: ${activeOrder.displayWasherName} · ${activeOrder.pickupDistanceKm} km",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (activeOrder.staffNote.isNotBlank()) {
                                    Text(
                                        text = "Outlet: ${activeOrder.staffNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Belum ada cucian aktif",
                        subtitle = "Pilih layanan di bawah untuk memesan dan langsung terhubung ke SayyidahLaundry.",
                        actionLabel = "Buat Order Baru",
                        onAction = { onStartOrder(LaundryServiceType.CUCI_KOMPLIT) },
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Layanan Laundry",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LaundryServiceType.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { service ->
                                ServiceCatalogCard(
                                    service = service,
                                    icon = serviceIcon(service),
                                    onClick = { onStartOrder(service) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceCatalogCard(
    service: LaundryServiceType,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("service_card_${service.name.lowercase()}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = service.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = service.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = service.shortDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${formatRupiah(service.unitPrice)}/${service.unitLabel}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun serviceIcon(service: LaundryServiceType): ImageVector = when (service) {
    LaundryServiceType.CUCI_KOMPLIT -> Icons.Rounded.LocalLaundryService
    LaundryServiceType.CUCI_KERING -> Icons.Rounded.CleaningServices
    LaundryServiceType.SETRIKA_SAJA -> Icons.Rounded.Iron
    LaundryServiceType.EXPRESS_6_JAM -> Icons.Rounded.ElectricBolt
    LaundryServiceType.BED_COVER -> Icons.Rounded.KingBed
    LaundryServiceType.DRY_CLEAN -> Icons.Rounded.DryCleaning
}
