# Hafid

Aplikasi Android (Kotlin + Jetpack Compose + Material 3) untuk memilih area layar dengan overlay aksesibilitas, membaca teks secara on-device menggunakan ML Kit, lalu mengirimnya ke jendela mengambang ringkas (Google Search, Google AI, Claude, DeepSeek, ChatGPT, Perplexity, dan banyak AI lainnya — termasuk AI kustom buatan sendiri).

## Fitur Utama

- **Overlay via `AccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`)** — tanpa izin `SYSTEM_ALERT_WINDOW`.
- **Panel tepi gaya Control Center** — pegangan tipis yang dapat digeser masuk; posisi kiri/kanan, tinggi, ukuran, dan transparansi dapat diatur.
- **Zona scan interaktif 8 titik** — geser dan ubah ukuran kotak seleksi dari 4 sudut dan 4 sisi sebelum menekan **Cari Tahu**.
- **Pembacaan teks on-device (ML Kit)** — mengambil screenshot sementara di memori via `AccessibilityService.takeScreenshot()`, tidak menyimpan gambar ke galeri, dan menghapus bitmap segera setelah dipakai.
- **Fallback Google Lens & layar aman** — jika tidak ada teks, tawarkan kirim potongan ke Google Lens; jika layar memakai `FLAG_SECURE`, tampilkan pesan jujur tanpa mencoba menembusnya.
- **Jendela WebView mengambang** — bisa dipindah, diubah ukuran dari sudut, diperkecil menjadi gelembung, diatur transparansinya (30–100%), mendukung keyboard dan sentuhan di luar jendela tetap diteruskan ke aplikasi belakang.
- **Target cepat & Daftar AI (14+ bawaan + kustom)**:
  - Scan Google (`https://www.google.com/search?q=...`)
  - Scan Teks (edit, salin, atau bagikan)
  - Google AI (`https://www.google.com/search?udm=50&q=...`)
  - AI bawaan: **Claude, DeepSeek, ChatGPT, Perplexity, Grok, Microsoft Copilot, Mistral Le Chat, Qwen, Kimi, Poe, Meta AI, You.com, Duck.ai, Phind**
  - **Tambah AI sendiri** dengan URL HTTPS kustom (mendukung placeholder `{query}`), warna label, auto-salin clipboard, dan sematkan ke Panel Tepi
- **24 Mini Game offline** — kategori Arcade, Puzzle, Refleks, dan Klasik, bisa dimainkan di tab **Game** atau di jendela mengambang (`TYPE_ACCESSIBILITY_OVERLAY`) dengan skor terbaik tersimpan lokal.
- **Fallback izin aksesibilitas** — jika layanan tidak aktif, ditolak, dibatasi sistem/baterai, atau layar `FLAG_SECURE`, gunakan **Scan Cadangan (OCR)** lewat Android Photo Picker / menu **Bagikan → Hafid**, **Panel Cepat Cadangan**, browser, dan game di dalam aplikasi.

## Privasi & Izin

- Tidak meminta `SYSTEM_ALERT_WINDOW`.
- `canTakeScreenshot="true"` dan `canRetrieveWindowContent="false"` di konfigurasi aksesibilitas.
- Tidak ada pemindaian di latar belakang; screenshot hanya diambil saat pengguna menekan tombol.
- Panduan lengkap aktivasi aksesibilitas dan membuka **Setelan terbatas** pada Android 13+ tersedia langsung di dalam aplikasi.

## Build Lokal

### Prasyarat
- **JDK 21 (Temurin)** — wajib untuk Gradle 9.3.1, AGP 9.1.1, dan Robolectric 4.16.1 (unit test Android API 36). Bytecode Java tetap ditargetkan ke Java 11 agar kompatibel luas.
- **Android SDK 37 (`platforms;android-37.0`) & Build Tools `37.0.0`** (`minSdk 30`, jadi APK tetap dapat dipasang di HP Android 11 ke atas).
  - *Catatan tentang SDK 33:* `compileSdk`/`targetSdk` tidak diturunkan ke 33 karena dependensi bawaan (`androidx.core:core-ktx:1.18.0`, Compose BOM `2026.06.01`, AGP `9.1.1`) dan deteksi `FLAG_SECURE` (`ERROR_TAKE_SCREENSHOT_SECURE_WINDOW`, API 34) membutuhkan SDK yang lebih baru.

### Siapkan `debug.keystore`
File `debug.keystore` tidak disimpan di Git. Pada build lokal, buat satu kali di root proyek (jika belum ada):

```bash
keytool -genkeypair -noprompt \
  -keystore debug.keystore \
  -storepass android \
  -alias androiddebugkey \
  -keypass android \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

### Build APK & Jalankan Unit Test

```bash
chmod +x gradlew
./gradlew assembleDebug --no-daemon
./gradlew testDebugUnitTest --no-daemon
```

APK debug berada di: `app/build/outputs/apk/debug/app-debug.apk`.

## Build Otomatis via GitHub Actions

Workflow tersedia di `.github/workflows/build-apk.yml` dan otomatis berjalan pada `push`/`pull_request` ke branch `main` atau `master`, serta bisa dijalankan manual lewat **Actions → Build Hafid APK → Run workflow**.

- Workflow menyiapkan **JDK 21 (Temurin)** dan **Android SDK 37.0** secara otomatis sehingga kompatibel langsung di runner `ubuntu-latest`.
- Secara default, workflow membuat `debug.keystore` sementara jika file belum ada, lalu mengunggah APK debug ke tab **Artifacts** (`Hafid-debug-apk`).
- Jika Anda ingin tanda tangan debug konsisten, tambahkan GitHub Secret opsional `DEBUG_KEYSTORE_BASE64`.
- Untuk APK rilis bertanda tangan otomatis (`Hafid-release-apk`), tambahkan GitHub Secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, dan `KEY_PASSWORD`.

## Daftar Uji Perangkat

Lihat [DAFTAR_UJI_HP.md](DAFTAR_UJI_HP.md) untuk daftar pengujian manual di perangkat Android fisik.

## Catatan & Keterbatasan

- Untuk publikasi Play Store / build rilis (`assembleRelease`), siapkan keystore rilis sendiri dan atur variabel lingkungan `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`.
