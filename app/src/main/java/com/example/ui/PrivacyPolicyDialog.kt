package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Kebijakan Privasi & Syarat Layanan",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PolicySection(
                    title = "1. Data yang Dikumpulkan",
                    body = "SayyidahLaundry mengumpulkan nama dan email akun Google, nomor telepon/WhatsApp yang Anda masukkan, alamat penjemputan/pengantaran, serta riwayat pesanan laundry Anda.",
                )
                PolicySection(
                    title = "2. Tujuan Penggunaan Data",
                    body = "Data digunakan semata-mata untuk memproses penjemputan oleh kurir SIDDIQ, pencucian/penggosokan oleh AYU, pengantaran kembali, perhitungan ongkos jemput (jarak < 2 km gratis, jarak ≥ 2 km Rp 5.000), dan sinkronisasi status pesanan secara real-time antara pelanggan dan pemilik SayyidahLaundry.",
                )
                PolicySection(
                    title = "3. Penyimpanan & Keamanan",
                    body = "Seluruh data disimpan secara aman di Google Cloud Firestore dengan autentikasi Google dan aturan akses ketat. Pelanggan hanya dapat mengakses data profil, alamat, dan pesanannya sendiri.",
                )
                PolicySection(
                    title = "4. Penghapusan Akun & Data",
                    body = "Anda berhak menghapus akun dan data pribadi kapan saja melalui menu Setting → Hapus Akun & Data Saya di dalam aplikasi.",
                )
                PolicySection(
                    title = "5. Izin Perangkat",
                    body = "Aplikasi hanya menggunakan izin internet untuk sinkronisasi pesanan secara real-time dan tidak mengakses galeri, kamera, kontak, maupun lokasi latar belakang.",
                )
                PolicySection(
                    title = "6. Kontak Pengelola",
                    body = "Pertanyaan privasi atau layanan dapat ditujukan kepada pengelola SayyidahLaundry melalui kontak resmi outlet di menu Setting atau email pemilik putrasoftware89@gmail.com.",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}

@Composable
private fun PolicySection(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
