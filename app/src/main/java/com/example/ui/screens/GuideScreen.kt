package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AppSettingsAlt
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Switch
import com.example.R
import com.example.data.AccessibilityFallbackState
import com.example.data.SettingsFallbackNavigator

private val HeroScrimBrown = Color(0xFF231710)
private val HeroTextIvory = Color(0xFFFAF7F2)
private val HeroStatusWarm = Color(0xFFF3C98B)
private val HeroStatusReady = Color(0xFFBCE3C5)

private data class TestChecklistItem(val id: Int, val label: String)

private val DEVICE_TEST_CHECKLIST = listOf(
    TestChecklistItem(1, "Aktifkan Hafid di Aksesibilitas (buka Setelan terbatas bila di Android 13+)"),
    TestChecklistItem(2, "Geser pegangan tipis di tepi layar ke dalam; pastikan panel keluar dengan halus"),
    TestChecklistItem(3, "Ubah posisi kiri/kanan, tinggi, ketebalan, dan transparansi pegangan"),
    TestChecklistItem(4, "Geser kotak scan dan tarik ke-8 titik tepi untuk mengubah ukuran"),
    TestChecklistItem(5, "Tekan Cari Tahu; pastikan overlay hilang saat screenshot diambil"),
    TestChecklistItem(6, "Periksa teks OCR ML Kit dapat diedit sebelum dikirim"),
    TestChecklistItem(7, "Scan gambar tanpa teks; pastikan tawaran kirim ke Google Lens muncul"),
    TestChecklistItem(8, "Uji layar FLAG_SECURE (aplikasi bank/incognito); pastikan muncul pesan dilindungi"),
    TestChecklistItem(9, "Uji WebView mengambang: pindah, ubah ukuran sudut, perkecil jadi gelembung, slider 30-100%"),
    TestChecklistItem(10, "Pastikan keyboard muncul saat mengetik dan sentuhan luar tembus ke aplikasi belakang"),
    TestChecklistItem(11, "Uji target AI (Claude, DeepSeek, ChatGPT, atau AI kustom): teks disalin otomatis & tombol Browser bekerja"),
    TestChecklistItem(12, "Tekan Next untuk menutup & membersihkan WebView sepenuhnya"),
    TestChecklistItem(13, "Uji rotasi layar dan kondisi tanpa internet (mode pesawat)"),
)

@Composable
fun GuideScreen(
    isServiceActive: Boolean,
    fallbackState: AccessibilityFallbackState,
    onOpenFallbackScan: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onSetPreferFallback: (Boolean) -> Unit,
    onShowToast: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val checkedIds = remember { mutableStateListOf<Int>() }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_accessibility_guide)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Guide Illustration Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = HeroScrimBrown),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_accessibility_guide,
                            contentDescription = "Ilustrasi izin aksesibilitas aman dan privat",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, HeroScrimBrown.copy(alpha = 0.92f)),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                        ) {
                            Text(
                                text = "Panduan Izin & Privasi",
                                style = MaterialTheme.typography.headlineMedium,
                                color = HeroTextIvory,
                            )
                            Text(
                                text = if (isServiceActive) {
                                    "Status saat ini: Layanan sudah aktif."
                                } else {
                                    "Ikuti 2 langkah singkat di bawah untuk mengaktifkan overlay."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isServiceActive) HeroStatusReady else HeroStatusWarm,
                            )
                        }
                    }
                }
            }

            // Step 1: Enable Accessibility
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Langkah 1: Aktifkan Aksesibilitas",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = "1. Tekan tombol Buka Aksesibilitas di bawah.\n" +
                                "2. Pilih menu Aplikasi yang diunduh / Layanan terinstal.\n" +
                                "3. Pilih Hafid lalu aktifkan sakelar Gunakan Hafid.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                onSetPreferFallback(false)
                                if (!SettingsFallbackNavigator.openAccessibilitySettings(context)) {
                                    onShowToast("Tidak dapat membuka setelan aksesibilitas.")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guide_open_accessibility_button"),
                        ) {
                            Text("Buka Setelan Aksesibilitas")
                        }
                    }
                }
            }

            // Fallback Mode Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Jalur Cadangan (Fallback) Aksesibilitas",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = "Jika layanan tidak aktif, ditolak, dibatasi sistem/baterai, atau layar dilindungi FLAG_SECURE:\n" +
                                "• Scan OCR memakai Android Photo Picker (tanpa izin penyimpanan).\n" +
                                "• Bagikan screenshot/teks dari aplikasi lain langsung ke Hafid.\n" +
                                "• AI & pencarian otomatis dibuka di browser + teks disalin.\n" +
                                "• Panel Cepat & 24 Mini Game tetap berjalan penuh di dalam aplikasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Jadikan Mode Cadangan Utama", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Hentikan pengingat untuk menyalakan Aksesibilitas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = fallbackState.preferFallbackMode,
                                onCheckedChange = onSetPreferFallback,
                                modifier = Modifier.testTag("guide_prefer_fallback_switch"),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FilledTonalButton(
                                onClick = onOpenFallbackScan,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guide_open_fallback_scan_button"),
                            ) {
                                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Foto", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenQuickPanel,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guide_open_quick_panel_button"),
                            ) {
                                Text("Panel Cepat", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Step 2: Android 13+ Restricted Settings & Battery Restriction
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AppSettingsAlt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Android 13+: \"Setelan Terbatas\" & Baterai",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = "Jika APK dipasang manual (sideload), tombol Aksesibilitas akan tampak terkunci abu-abu. Cara membukanya:\n" +
                                "1. Tekan Buka Info Aplikasi di bawah.\n" +
                                "2. Ketuk ikon titik tiga (⋮) di pojok kanan atas.\n" +
                                "3. Pilih \"Izinkan setelan terbatas\" lalu konfirmasi PIN/sidik jari.\n" +
                                "4. Jika sering mati sendiri, kecualikan Hafid dari pembatasan baterai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!SettingsFallbackNavigator.openAppDetailsSettings(context)) {
                                        onShowToast("Gagal membuka Info Aplikasi.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guide_open_app_info_button"),
                            ) {
                                Text("Info Aplikasi", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!SettingsFallbackNavigator.openBatteryOptimizationSettings(context)) {
                                        onShowToast("Gagal membuka setelan baterai.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("guide_open_battery_button"),
                            ) {
                                Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Baterai", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Honest Privacy Disclosure
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Penjelasan Jujur Data yang Dibaca",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        PrivacyBullet("Tidak membaca isi aplikasi lain: canRetrieveWindowContent=\"false\".")
                        PrivacyBullet("Tidak memakai izin SYSTEM_ALERT_WINDOW.")
                        PrivacyBullet("Hanya mengambil 1 tangkapan layar di memori saat Anda menekan tombol Cari Tahu.")
                        PrivacyBullet("OCR berjalan lokal di HP memakai ML Kit Text Recognition.")
                        PrivacyBullet("Bitmap layar langsung dihapus (recycle) setelah dipotong & dibaca; tidak disimpan ke galeri.")
                        PrivacyBullet("Khusus bila teks kosong dan Anda memilih Kirim ke Google Lens, potongan sementara dibuat di cache privat agar Android dapat membagikannya lalu otomatis dihapus.")
                        PrivacyBullet("Layar dilindungi (FLAG_SECURE) tidak bisa dan tidak akan dicoba ditembus.")
                    }
                }
            }

            // Interactive Device Test Checklist
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Daftar Uji di HP",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${checkedIds.size}/${DEVICE_TEST_CHECKLIST.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        DEVICE_TEST_CHECKLIST.forEach { item ->
                            val isChecked = item.id in checkedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isChecked) checkedIds.remove(item.id) else checkedIds.add(item.id)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = if (isChecked) {
                                        Icons.Rounded.CheckBox
                                    } else {
                                        Icons.Rounded.CheckBoxOutlineBlank
                                    },
                                    contentDescription = if (isChecked) "Sudah diuji" else "Belum diuji",
                                    tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isChecked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyBullet(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 3.dp)
                .size(14.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
