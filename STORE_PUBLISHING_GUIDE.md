# Panduan Publikasi SayyidahLaundry ke Google Play Store & Apple App Store

Dokumen ini merangkum kesiapan teknis aplikasi **SayyidahLaundry** dan langkah eksternal yang masih diperlukan agar aplikasi bisa diunduh oleh semua pengguna Android dan iPhone.

## 1. Identitas Aplikasi & Backend
- **Nama Aplikasi:** `SayyidahLaundry` (15 karakter, sesuai batas ≤ 30 karakter Google Play)
- **Android Application ID:** `com.aistudio.klinexpress.vwkptn`
- **Versi Rilis Saat Ini:** `1.2.0` (`versionCode = 3`)
- **Izin Android:** Hanya `android.permission.INTERNET` (tanpa izin kamera, lokasi, kontak, atau penyimpanan luas)
- **Firebase Project ID:** `gen-lang-client-0991457929`
- **Firestore Database ID:** `ai-studio-android-klinexpr-f4a74583-d4eb-4654-adad-9060c5f958de`
- **Akun Pemilik Outlet:** `putrasoftware89@gmail.com`

---

## 2. Kesiapan yang Sudah Dipasang di Aplikasi Android
- Ikon adaptif kustom (`mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml`)
- Kebijakan Privasi & Syarat Layanan di dalam aplikasi (layar login & menu **Setting**)
- Fitur **Hapus Akun & Data Saya** di menu **Setting** (wajib untuk kebijakan Google Play & Apple App Store 5.1.1(v))
- Aturan ProGuard/R8 untuk menjaga model Firestore (`app/proguard-rules.pro`)
- Aturan keamanan Firestore (`firestore.rules`) sudah diuji dan di-deploy

---

## 3. Langkah Publikasi ke Google Play Store (Android)
1. **Siapkan Akun Google Play Console** (biaya registrasi satu kali US$25).
2. **Ekspor Android App Bundle (`.aab`)** bertanda tangan rilis dari menu ekspor AI Studio atau build dengan keystore rilis Anda di Android Studio / GitHub.
3. **Daftarkan SHA-1 & SHA-256 Rilis ke Firebase Console (WAJIB):**
   - Ambil SHA-1 dan SHA-256 dari **Play App Signing** (di Play Console → *App Integrity*) dan keystore upload Anda.
   - Tambahkan keduanya ke Firebase Console → *Project Settings* → Android app `com.aistudio.klinexpress.vwkptn`.
   - Tanpa langkah ini, tombol **Masuk dengan Google** tidak akan berfungsi pada versi Play Store!
4. **Sediakan URL Kebijakan Privasi publik** (misal di Google Sites / GitHub Pages) yang memuat isi yang sama dengan dialog *Kebijakan Privasi* di dalam aplikasi, lalu masukkan URL tersebut ke Play Console (*App Content → Privacy Policy*).
5. **Lengkapi Formulir Data Safety & Account Deletion URL** di Play Console:
   - Data yang dikumpulkan: Nama, Email, No. Telepon, Alamat Pengantaran/Penjemputan, Riwayat Pesanan.
   - Tandai bahwa pengguna bisa menghapus akun langsung di dalam aplikasi (**Setting → Hapus Akun & Data Saya**).
6. **Siapkan Aset Listing Play Store:**
   - Ikon aplikasi `512 × 512 px`
   - Feature Graphic `1024 × 500 px`
   - Minimal 2 screenshot HP (Home, Order, Antar, Jemput, Setting)
7. **Lakukan Closed Testing** (jika akun developer personal baru, Google mewajibkan minimal 12 penguji aktif selama 14 hari sebelum mengajukan rilis Produksi).

---

## 4. Langkah untuk Apple App Store (iPhone / iOS)
Penting: Proyek ini dibangun sebagai aplikasi **Android native (Kotlin & Jetpack Compose)**, sehingga file `.apk` / `.aab` **tidak dapat** diunggah langsung ke Apple App Store.

Agar pengguna iPhone juga bisa mengunduh SayyidahLaundry dan **tersinkronisasi real-time dengan pemilik & pengguna Android yang sama**:
1. **Buat proyek iOS pendamping** menggunakan **Flutter**, **Kotlin Multiplatform**, atau **Swift/SwiftUI** di Mac (Xcode).
2. **Hubungkan ke Firebase project yang sama** (`gen-lang-client-0991457929`) dan database Firestore yang sama (`ai-studio-android-klinexpr-f4a74583-d4eb-4654-adad-9060c5f958de`), dengan skema koleksi `/orders`, `/store_config/main`, `/users/{uid}/profile/main`, dan `/users/{uid}/addresses`.
3. **Tambahkan Sign in with Apple** (wajib berdasarkan *App Store Guideline 4.8* apabila aplikasi menyediakan *Sign in with Google*).
4. **Pertahankan fitur Hapus Akun & Kebijakan Privasi** (wajib berdasarkan *App Store Guideline 5.1.1(v)*).
5. **Daftar Apple Developer Program** (US$99/tahun), lalu unggah build `.ipa` melalui Xcode / Transporter ke **App Store Connect** untuk review.
