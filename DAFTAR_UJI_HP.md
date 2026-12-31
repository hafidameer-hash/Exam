# Daftar Uji di HP — ScanMelayang

1. **Pemasangan & Izin Aksesibilitas**
   - Pastikan aplikasi **tidak meminta** izin `SYSTEM_ALERT_WINDOW` ("Tampilkan di atas aplikasi lain").
   - Di Android 13+, bila APK dipasang manual (sideload), buka **Info Aplikasi > titik tiga (⋮) > Izinkan setelan terbatas**.
   - Aktifkan **ScanMelayang** di **Setelan > Aksesibilitas**.
   - Kembali ke aplikasi; pastikan lencana status berubah menjadi **OVERLAY SIAP**.

2. **Panel Tepi (Control Center)**
   - Geser pegangan tipis di tepi layar ke dalam; pastikan panel keluar dengan animasi halus.
   - Uji seluruh tombol: **Scan Google**, **Scan Teks**, **Google AI**, **ChatGPT**, **AI Gemini**, dan **Pengaturan**.
   - Ubah posisi **Kiri/Kanan**, posisi vertikal, tinggi, ketebalan, dan transparansi pegangan; pastikan perubahan langsung terasa di layar.

3. **Zona Scan 8 Titik**
   - Pilih salah satu mode scan; layar harus meredup dan kotak scan muncul.
   - Geser kotak dari bagian tengah dan ubah ukuran dari **ke-8 titik** (4 sudut + 4 tengah sisi).
   - Pastikan tombol **Batal** menutup zona scan dan memulihkan pegangan tepi.

4. **Pembacaan Zona (takeScreenshot + ML Kit OCR)**
   - Tekan **Cari Tahu** pada area berisi teks; pastikan seluruh overlay hilang sebelum screenshot diambil.
   - Pastikan teks hasil OCR tampil dalam kotak **dapat diedit** sebelum dikirim.
   - Cek galeri HP: **tidak ada** file tangkapan layar yang tersimpan.
   - Scan area gambar/ikon tanpa teks: pastikan muncul tawaran **Kirim ke Google Lens**.
   - Uji layar berproteksi **`FLAG_SECURE`** (mis. tab Incognito / aplikasi bank): pastikan muncul pesan bahwa layar dilindungi dan aplikasi tidak mencoba menembusnya.

5. **Jendela WebView Mengambang**
   - Pastikan WebView terbuka dalam ukuran **ringkas** (bukan layar penuh).
   - Geser jendela dari bar atas, ubah ukuran dari sudut kanan bawah, perkecil menjadi **gelembung**, dan atur **transparansi 30%–100%**.
   - Tutup dan buka lagi; pastikan posisi, ukuran, dan transparansi terakhir **tetap tersimpan**.
   - Uji URL:
     - Google: `https://www.google.com/search?q=<teks>`
     - Google AI: `https://www.google.com/search?udm=50&q=<teks>`
     - ChatGPT: `https://chatgpt.com/?q=<teks>` (teks ikut disalin ke clipboard + tersedia tombol **Buka di browser**).
   - Uji bar atas: **Kembali**, **Muat Ulang**, **Scan Lagi**, **Buka di Browser**.
   - Pastikan **keyboard muncul** saat mengetik di dalam WebView dan **sentuhan di luar jendela** tetap tembus ke aplikasi di belakang.
   - Tekan tombol **Next** di bagian bawah; pastikan jendela langsung tertutup dan WebView dibersihkan.

6. **AI Cepat & Kondisi Tepi**
   - Uji tab **AI Cepat** dengan mode **Cari Web** (`gemini-helium` + Google Search Grounding) dan **Berpikir Mendalam** (`gemini-4-carbon` + `ThinkingLevel.HIGH`).
   - Putar layar (rotasi portrait ↔ landscape): pastikan pegangan tepi dan jendela mengambang tetap berada di dalam layar.
   - Aktifkan mode pesawat (tanpa internet): pastikan muncul tampilan **Tidak ada koneksi internet** yang rapi dengan tombol **Coba Lagi**.
   - Matikan layanan aksesibilitas dari Setelan sistem: pastikan status di layar utama langsung terbarui saat kembali ke aplikasi.
