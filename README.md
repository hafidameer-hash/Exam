# ScanMelayang

Aplikasi Android (Kotlin + Jetpack Compose + Material 3) untuk memilih area layar dengan overlay aksesibilitas, membaca teks secara on-device menggunakan ML Kit, lalu membukanya di jendela mengambang ringkas (Google Search, Google AI, ChatGPT, atau AI Gemini).

## Fitur Utama

- **Overlay via `AccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`)** — tanpa izin `SYSTEM_ALERT_WINDOW`.
- **Panel tepi gaya Control Center** — pegangan tipis yang dapat digeser masuk; posisi kiri/kanan, tinggi, ukuran, dan transparansi dapat diatur.
- **Zona scan interaktif 8 titik** — geser dan ubah ukuran kotak seleksi dari 4 sudut dan 4 sisi sebelum menekan **Cari Tahu**.
- **Pembacaan teks on-device (ML Kit)** — mengambil screenshot sementara di memori via `AccessibilityService.takeScreenshot()`, tidak menyimpan gambar ke galeri, dan menghapus bitmap segera setelah dipakai.
- **Fallback Google Lens & layar aman** — jika tidak ada teks, tawarkan kirim potongan ke Google Lens; jika layar memakai `FLAG_SECURE`, tampilkan pesan jujur tanpa mencoba menembusnya.
- **Jendela WebView mengambang** — bisa dipindah, diubah ukuran dari sudut, diperkecil menjadi gelembung, diatur transparansinya (30–100%), mendukung keyboard dan sentuhan di luar jendela tetap diteruskan ke aplikasi belakang.
- **Target cepat**:
  - Scan Google (`https://www.google.com/search?q=...`)
  - Scan Teks (edit, salin, atau bagikan)
  - Google AI (`https://www.google.com/search?udm=50&q=...`)
  - Scan ChatGPT (`https://chatgpt.com/?q=...` + fallback salin clipboard & buka di browser)
  - AI Gemini via Firebase AI Logic (mode Search Grounding dan High Thinking)

## Privasi & Izin

- Tidak meminta `SYSTEM_ALERT_WINDOW`.
- `canTakeScreenshot="true"` dan `canRetrieveWindowContent="false"` di konfigurasi aksesibilitas.
- Tidak ada pemindaian di latar belakang; screenshot hanya diambil saat pengguna menekan tombol.
- Panduan lengkap aktivasi aksesibilitas dan membuka **Setelan terbatas** pada Android 13+ tersedia langsung di dalam aplikasi.

## Build Lokal

### Prasyarat
- JDK 21 (diperlukan oleh Robolectric 4.16.1 untuk menjalankan unit test Android API 36)
- Android SDK (API 37 untuk `compileSdk`/`targetSdk`, `minSdk 30`)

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

Workflow tersedia di `.github/workflows/build-apk.yml` dan otomatis berjalan pada `push`/`pull_request` ke branch `main` atau `master`, serta bisa dijalankan manual lewat **Actions → Build ScanMelayang APK → Run workflow**.

- Secara default, workflow membuat `debug.keystore` sementara jika file belum ada, sehingga APK debug langsung dapat di-build dan diunduh dari tab **Artifacts** (`ScanMelayang-debug-apk`).
- Jika fitur Firebase App Check memerlukan SHA-1 debug yang sama dengan lingkungan AI Studio, tambahkan GitHub Secret bernama `DEBUG_KEYSTORE_BASE64` berisi isi base64 dari `debug.keystore` yang sesuai.

## Daftar Uji Perangkat

Lihat [DAFTAR_UJI_HP.md](DAFTAR_UJI_HP.md) untuk daftar pengujian manual di perangkat Android fisik.

## Catatan & Keterbatasan

- `app/google-services.json` dan `app/src/main/res/values/firebase_applet_config.xml` berisi konfigurasi proyek Firebase AI Logic aplikasi ini. Jika memindahkan ke proyek Firebase baru, perbarui kedua file tersebut sesuai SHA-1/SHA-256 keystore Anda.
- Untuk publikasi Play Store / build rilis (`assembleRelease`), siapkan keystore rilis sendiri dan atur variabel lingkungan `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`.
