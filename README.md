# Kasir Toko Android (Kotlin + Jetpack Compose + CameraX + ML Kit)

Aplikasi kasir (Point of Sale) native Android dengan pemindai barcode real-time menggunakan **CameraX** dan **Google ML Kit Barcode Scanning**, serta penyimpanan lokal menggunakan **Room Database**.

## Fitur Utama
- **Scan Barcode Kamera HP**: Mendukung EAN-13, EAN-8, UPC-A, Code-128, dan QR Code secara real-time.
- **Keranjang & Checkout**: Tambah/kurang jumlah barang otomatis saat barcode dipindai berulang, hitung total, diskon, dan kembalian tunai.
- **Manajemen Produk**: Tambah, edit, dan pantau stok produk beserta kode barcodenya.
- **Database Lokal Offline**: Menggunakan Room (SQLite) sehingga tetap berjalan lancar tanpa koneksi internet.

## Cara Menjalankan di Android Studio
1. Ekstrak file ZIP ini dan buka folder `KasirTokoAndroid` di **Android Studio** (Jellyfish / Koala / terbaru).
2. Tunggu proses **Gradle Sync** selesai.
3. Hubungkan HP Android (aktifkan *USB Debugging*) atau gunakan Emulator dengan kamera aktif.
4. Klik **Run ▶** untuk menginstal APK ke perangkat.

## Cara Build APK Otomatis via GitHub Actions (Tanpa Android Studio)
1. Buat repositori baru di **GitHub**, lalu unggah seluruh isi folder `KasirTokoAndroid` (pastikan folder `.github/workflows/build-apk.yml` ikut terunggah).
2. Buka tab **Actions** di repositori GitHub Anda.
3. Workflow **Build Android APK** akan berjalan otomatis (atau klik **Run workflow**).
4. Setelah selesai (centang hijau), klik workflow tersebut dan unduh file APK pada bagian **Artifacts** (`kasir-toko-debug-apk`).
