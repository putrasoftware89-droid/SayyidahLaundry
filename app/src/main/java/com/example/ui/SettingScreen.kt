package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppRole
import com.example.data.FragranceOption
import com.example.data.LaundryDefaults
import com.example.data.SavedAddress
import com.example.data.StoreConfig
import com.example.data.UserSettings
import com.example.data.formatRupiah

@Composable
fun SettingScreen(
    isOwnerAccount: Boolean,
    activeRole: AppRole,
    storeConfig: StoreConfig,
    userDisplayName: String,
    userEmail: String,
    addresses: List<SavedAddress>,
    settings: UserSettings?,
    isMutating: Boolean,
    onSwitchRole: (AppRole) -> Unit,
    onSaveStoreConfig: (
        outletName: String,
        whatsappNumber: String,
        openHours: String,
        storeOpen: Boolean,
        deliveryFee: Int,
        freeDeliveryMinKg: Int,
        announcement: String,
        showToast: Boolean,
    ) -> Unit,
    onSaveAddress: (
        existingId: String?,
        label: String,
        recipientName: String,
        phoneNumber: String,
        fullAddress: String,
        landmark: String,
        primaryAddress: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onSetPrimaryAddress: (SavedAddress) -> Unit,
    onDeleteAddress: (SavedAddress) -> Unit,
    onSaveSettings: (
        displayName: String,
        phoneNumber: String,
        defaultFragrance: FragranceOption,
        defaultNotes: String,
        outletName: String,
        notificationsEnabled: Boolean,
        pickupReminderEnabled: Boolean,
        darkModeEnabled: Boolean,
        showToast: Boolean,
    ) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    var showAddressDialog by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf<SavedAddress?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    val activeName = settings?.displayName?.ifBlank { userDisplayName } ?: userDisplayName.ifBlank { "Pelanggan" }
    val activePhone = settings?.phoneNumber.orEmpty()
    val activeOutlet = settings?.outletName?.ifBlank { storeConfig.outletName } ?: storeConfig.outletName
    val activeFragrance = settings?.parsedFragrance ?: FragranceOption.OCEAN_BREEZE
    val activeNotes = settings?.defaultNotes.orEmpty()
    val notificationsEnabled = settings?.notificationsEnabled ?: true
    val pickupReminderEnabled = settings?.pickupReminderEnabled ?: true
    val darkModeEnabled = settings?.darkModeEnabled ?: false

    var formName by remember(activeName) { mutableStateOf(activeName) }
    var formPhone by remember(activePhone) { mutableStateOf(activePhone) }
    var formFragrance by remember(activeFragrance) { mutableStateOf(activeFragrance) }
    var formNotes by remember(activeNotes) { mutableStateOf(activeNotes) }

    // Store config editable state (Owner only)
    var scOutlet by remember(storeConfig.outletName) { mutableStateOf(storeConfig.outletName) }
    var scWhatsapp by remember(storeConfig.whatsappNumber) { mutableStateOf(storeConfig.whatsappNumber) }
    var scHours by remember(storeConfig.openHours) { mutableStateOf(storeConfig.openHours) }
    var scDeliveryFee by remember(storeConfig.deliveryFee) { mutableStateOf(storeConfig.deliveryFee.toString()) }
    var scFreeMinKg by remember(storeConfig.freeDeliveryMinKg) { mutableStateOf(storeConfig.freeDeliveryMinKg.toString()) }
    var scAnnouncement by remember(storeConfig.announcement) { mutableStateOf(storeConfig.announcement) }

    if (showAddressDialog) {
        AddressEditorDialog(
            initial = editingAddress,
            defaultName = activeName,
            defaultPhone = activePhone,
            isFirstAddress = addresses.isEmpty(),
            onDismiss = {
                showAddressDialog = false
                editingAddress = null
            },
            onSave = { label, recipient, phone, fullAddr, landmark, primary ->
                onSaveAddress(
                    editingAddress?.id,
                    label,
                    recipient,
                    phone,
                    fullAddr,
                    landmark,
                    primary,
                ) {
                    showAddressDialog = false
                    editingAddress = null
                }
            },
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Keluar dari Akun?") },
            text = { Text("Anda perlu masuk kembali dengan akun Google untuk mengakses pesanan dan alamat Anda.") },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutConfirm = false
                    onSignOut()
                }) {
                    Text("Keluar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showSignOutConfirm = false }) { Text("Batal") } },
        )
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            title = { Text("Hapus Akun & Data Saya?") },
            text = {
                Text(
                    "Profil, alamat tersimpan, riwayat pesanan yang telah selesai/batal, serta akun login Anda akan dihapus permanen. Pesanan yang masih berjalan tetap disimpan sementara untuk penyelesaian layanan. Tindakan ini tidak dapat dibatalkan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAccountConfirm = false
                    onDeleteAccount()
                }) {
                    Text("Ya, Hapus Permanen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) {
                    Text("Batal")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("setting_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Pengaturan (Setting)",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (isOwnerAccount) "Kelola toko live, peran akun, alamat & preferensi" else "Profil akun, buku alamat & info toko live",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (isOwnerAccount) {
            item {
                RoleSwitcherBar(
                    activeRole = activeRole,
                    onSelectRole = onSwitchRole,
                )
            }
        }

        // Profile Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(
                            imageVector = if (isOwnerAccount) Icons.Rounded.Storefront else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = userEmail.ifBlank { "Akun Google terhubung" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isOwnerAccount) "Pemilik SayyidahLaundry · Live Sync" else "Pelanggan · Live Sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // OWNER-ONLY LIVE STORE SETTINGS
        if (isOwnerAccount) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("Pengaturan Toko Live", style = MaterialTheme.typography.titleMedium)
                            }
                            StoreLiveStatusBadge(isOpen = storeConfig.storeOpen)
                        }
                        Text(
                            text = "Perubahan di bawah langsung terlihat oleh seluruh pelanggan secara real-time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SettingSwitchRow(
                            icon = Icons.Rounded.Storefront,
                            title = "Status Outlet Buka",
                            subtitle = "Matikan jika sementara tidak menerima order baru",
                            checked = storeConfig.storeOpen,
                            onCheckedChange = { open ->
                                onSaveStoreConfig(
                                    scOutlet,
                                    scWhatsapp,
                                    scHours,
                                    open,
                                    scDeliveryFee.toIntOrNull() ?: 5000,
                                    scFreeMinKg.toIntOrNull() ?: 5,
                                    scAnnouncement,
                                    true,
                                )
                            },
                        )
                        OutlinedTextField(
                            value = scOutlet,
                            onValueChange = { if (it.length <= 80) scOutlet = it },
                            label = { Text("Nama Outlet") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = scWhatsapp,
                                onValueChange = { if (it.length <= 25) scWhatsapp = it },
                                label = { Text("WA / Hotline Toko") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = scHours,
                                onValueChange = { if (it.length <= 60) scHours = it },
                                label = { Text("Jam Operasional") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = scDeliveryFee,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) scDeliveryFee = it },
                            label = { Text("Ongkos Jemput Jarak ≥ 2 km (Rp)") },
                            supportingText = { Text("Jarak < 2 km gratis · Kurir: SIDDIQ · Cuci/Gosok: AYU") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = scAnnouncement,
                            onValueChange = { if (it.length <= 200) scAnnouncement = it },
                            label = { Text("Pengumuman untuk Pelanggan") },
                            maxLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                onSaveStoreConfig(
                                    scOutlet,
                                    scWhatsapp,
                                    scHours,
                                    storeConfig.storeOpen,
                                    scDeliveryFee.toIntOrNull() ?: 5000,
                                    scFreeMinKg.toIntOrNull() ?: 5,
                                    scAnnouncement,
                                    true,
                                )
                            },
                            enabled = !isMutating,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_store_config_button"),
                        ) {
                            Text("Simpan Pengaturan Toko")
                        }
                    }
                }
            }
        }

        // Saved Addresses Section
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Buku Alamat", style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton(
                            onClick = {
                                editingAddress = null
                                showAddressDialog = true
                            },
                            modifier = Modifier.testTag("add_address_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }

                    if (addresses.isEmpty()) {
                        Text(
                            text = "Belum ada alamat tersimpan. Tambahkan alamat agar pemesanan antar jemput lebih cepat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        addresses.forEach { addr ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (addr.primaryAddress) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    )
                                    .clickable { if (!addr.primaryAddress) onSetPrimaryAddress(addr) }
                                    .padding(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Text(addr.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (addr.primaryAddress) {
                                            Spacer(Modifier.width(8.dp))
                                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primary) {
                                                Text(
                                                    text = "Utama",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingAddress = addr
                                            showAddressDialog = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit alamat", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteAddress(addr) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus alamat", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(addr.fullAddress, style = MaterialTheme.typography.bodySmall)
                                if (addr.landmark.isNotBlank()) {
                                    Text("Patokan: ${addr.landmark}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personal Preferences
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Preferensi Akun Saya", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = formName,
                        onValueChange = { if (it.length <= 80) formName = it },
                        label = { Text("Nama Default") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = formPhone,
                        onValueChange = { if (it.length <= 20) formPhone = it },
                        label = { Text("No. WhatsApp / Telepon Default") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Pewangi Favorit", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FragranceOption.entries.forEach { option ->
                            FilterChip(
                                selected = formFragrance == option,
                                onClick = { formFragrance = option },
                                label = { Text(option.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = formNotes,
                        onValueChange = { if (it.length <= 200) formNotes = it },
                        label = { Text("Catatan Standar Cucian") },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onSaveSettings(
                                formName,
                                formPhone,
                                formFragrance,
                                formNotes,
                                activeOutlet,
                                notificationsEnabled,
                                pickupReminderEnabled,
                                darkModeEnabled,
                                true,
                            )
                        },
                        enabled = !isMutating,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_settings_button"),
                    ) {
                        Text(if (isMutating) "Menyimpan..." else "Simpan Preferensi")
                    }
                }
            }
        }

        // App Toggles
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Notifikasi Status Pesanan",
                        subtitle = "Info live saat order masuk atau status berubah",
                        checked = notificationsEnabled,
                        onCheckedChange = { checked ->
                            onSaveSettings(formName, formPhone, formFragrance, formNotes, activeOutlet, checked, pickupReminderEnabled, darkModeEnabled, false)
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        icon = Icons.Rounded.Schedule,
                        title = "Pengingat Jadwal Jemput",
                        subtitle = "Ingatkan sebelum kurir menuju lokasi",
                        checked = pickupReminderEnabled,
                        onCheckedChange = { checked ->
                            onSaveSettings(formName, formPhone, formFragrance, formNotes, activeOutlet, notificationsEnabled, checked, darkModeEnabled, false)
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Mode Gelap",
                        subtitle = "Tampilan nyaman untuk kondisi minim cahaya",
                        checked = darkModeEnabled,
                        onCheckedChange = { checked ->
                            onSaveSettings(formName, formPhone, formFragrance, formNotes, activeOutlet, notificationsEnabled, pickupReminderEnabled, checked, false)
                        },
                    )
                }
            }
        }

        // Live Service Information Card (synced from StoreConfig)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Informasi Layanan ${storeConfig.outletName}", style = MaterialTheme.typography.titleMedium)
                    InfoLine("Status Toko", if (storeConfig.storeOpen) "Buka" else "Tutup Sementara")
                    InfoLine("Jam Operasional", storeConfig.openHours)
                    if (storeConfig.whatsappNumber.isNotBlank()) InfoLine("WhatsApp Outlet", storeConfig.whatsappNumber)
                    InfoLine("Ongkos Penjemputan", "Jarak ≥ 2 km: ${formatRupiah(storeConfig.deliveryFee)} (< 2 km Gratis)")
                    InfoLine("Kurir Penjemput", LaundryDefaults.DEFAULT_COURIER_NAME)
                    InfoLine("Pencuci / Penggosok", LaundryDefaults.DEFAULT_WASHER_NAME)
                    InfoLine("Versi Aplikasi", BuildConfig.VERSION_NAME)
                }
            }
        }

        // Legal, Privacy & Account Deletion (Play Store & App Store compliance)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Privasi & Keamanan Akun", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("privacy_policy_button"),
                    ) {
                        Text("Kebijakan Privasi & Syarat Layanan")
                    }
                    TextButton(
                        onClick = { showDeleteAccountConfirm = true },
                        enabled = !isMutating,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_account_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus Akun & Data Saya")
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showSignOutConfirm = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddressEditorDialog(
    initial: SavedAddress?,
    defaultName: String,
    defaultPhone: String,
    isFirstAddress: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        label: String,
        recipientName: String,
        phoneNumber: String,
        fullAddress: String,
        landmark: String,
        primaryAddress: Boolean,
    ) -> Unit,
) {
    var label by remember(initial) { mutableStateOf(initial?.label ?: "Rumah") }
    var recipient by remember(initial) { mutableStateOf(initial?.recipientName ?: defaultName) }
    var phone by remember(initial) { mutableStateOf(initial?.phoneNumber ?: defaultPhone) }
    var fullAddress by remember(initial) { mutableStateOf(initial?.fullAddress.orEmpty()) }
    var landmark by remember(initial) { mutableStateOf(initial?.landmark.orEmpty()) }
    var isPrimary by remember(initial) { mutableStateOf(initial?.primaryAddress ?: isFirstAddress) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Alamat Baru" else "Edit Alamat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LaundryDefaults.addressLabels.forEach { preset ->
                        FilterChip(selected = label == preset, onClick = { label = preset }, label = { Text(preset) })
                    }
                }
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { if (it.length <= 80) recipient = it },
                    label = { Text("Nama Penerima") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 20) phone = it },
                    label = { Text("No. HP / WA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = fullAddress,
                    onValueChange = { if (it.length <= 250) fullAddress = it },
                    label = { Text("Alamat Lengkap *") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { if (it.length <= 120) landmark = it },
                    label = { Text("Patokan (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { isPrimary = !isPrimary },
                ) {
                    Checkbox(checked = isPrimary, onCheckedChange = { isPrimary = it })
                    Text("Jadikan alamat utama", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(label, recipient, phone, fullAddress, landmark, isPrimary) }, enabled = fullAddress.trim().length >= 5) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
