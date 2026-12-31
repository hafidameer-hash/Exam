package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AppSettingsAlt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AccessibilityFallbackState
import com.example.data.AccessibilityMode
import com.example.data.AiProvider
import com.example.data.AiProviderCatalog
import com.example.data.ScanTarget
import com.example.data.ScanUrlBuilder
import com.example.data.SettingsFallbackNavigator
import com.example.service.OcrProcessor
import com.example.service.OverlayUiHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Fallback OCR tanpa izin Aksesibilitas dan tanpa izin penyimpanan luas:
 * - Memakai Android Photo Picker (zero-permission) atau gambar yang dibagikan (ACTION_SEND)
 * - Mendukung tempel teks langsung dari clipboard
 * - Menjalankan ML Kit OCR lokal di memori dan menghapus bitmap saat dialog ditutup
 */
@Composable
fun FallbackScanDialog(
    initialImageUri: Uri? = null,
    initialReason: String? = null,
    aiProviders: List<AiProvider> = AiProviderCatalog.builtInProviders,
    onSendToAiHub: (String) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var ocrText by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(initialReason) }
    var hasNoTextFound by remember { mutableStateOf(false) }

    fun recycleAndClearBitmap() {
        val old = selectedBitmap
        selectedBitmap = null
        if (old != null && !old.isRecycled) {
            old.recycle()
        }
    }

    fun processImageUri(uri: Uri) {
        scope.launch {
            isProcessing = true
            hasNoTextFound = false
            statusMessage = "Membaca teks secara lokal dengan ML Kit…"
            try {
                val decoded = withContext(Dispatchers.IO) {
                    decodeScaledSoftwareBitmap(context, uri, maxDimension = 1600)
                }
                recycleAndClearBitmap()
                selectedBitmap = decoded

                val text = withContext(Dispatchers.Default) {
                    OcrProcessor.recognizeText(decoded)
                }
                ocrText = text
                if (text.isBlank()) {
                    hasNoTextFound = true
                    statusMessage = "Tidak ada teks terbaca. Anda bisa kirim gambar ke Google Lens atau ketik manual."
                } else {
                    statusMessage = "Teks berhasil dibaca secara lokal. Edit bila perlu lalu pilih aksi."
                }
            } catch (e: Exception) {
                hasNoTextFound = false
                statusMessage = "Gagal memproses gambar: ${e.localizedMessage ?: "format tidak didukung"}."
            } finally {
                isProcessing = false
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            processImageUri(uri)
        }
    }

    LaunchedEffect(initialImageUri) {
        if (initialImageUri != null) {
            processImageUri(initialImageUri)
        }
    }

    DisposableEffect(Unit) {
        onDispose { recycleAndClearBitmap() }
    }

    Dialog(
        onDismissRequest = {
            recycleAndClearBitmap()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 680.dp)
                .testTag("fallback_scan_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scan Cadangan (OCR)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Berjalan tanpa izin Aksesibilitas & Penyimpanan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            recycleAndClearBitmap()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("fallback_scan_close_btn"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup scan cadangan")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Notice / Status banner
                    statusMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isProcessing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Source Buttons: Photo Picker + Clipboard Paste
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !isProcessing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fallback_pick_image_btn"),
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih Gambar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                val clip = OverlayUiHelper.readClipboardText(context)
                                if (clip != null) {
                                    ocrText = clip
                                    statusMessage = "Teks berhasil ditempel dari clipboard."
                                    hasNoTextFound = false
                                } else {
                                    onShowToast("Clipboard masih kosong.")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fallback_paste_clipboard_btn"),
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tempel Teks", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Image preview (if chosen/shared)
                    val bmp = selectedBitmap
                    if (bmp != null && !bmp.isRecycled) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Pratinjau gambar untuk OCR",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (hasNoTextFound) {
                            FilledTonalButton(
                                onClick = {
                                    OverlayUiHelper.shareBitmapToGoogleLens(context, bmp)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("fallback_send_lens_btn"),
                            ) {
                                Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Kirim Gambar ke Google Lens")
                            }
                        }
                    }

                    // Editable OCR Result
                    OutlinedTextField(
                        value = ocrText,
                        onValueChange = { ocrText = it },
                        label = { Text("Teks hasil OCR / Manual") },
                        placeholder = { Text("Pilih screenshot, bagikan gambar ke Hafid, atau ketik/tempel teks di sini…") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fallback_ocr_text_input"),
                    )

                    val query = ocrText.trim()

                    // Primary Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (query.isNotEmpty()) {
                                    val url = ScanUrlBuilder.buildUrl(ScanTarget.Google, query)
                                    OverlayUiHelper.openUrlInBrowser(context, url)
                                } else {
                                    onShowToast("Isi atau scan teks terlebih dahulu.")
                                }
                            },
                            enabled = query.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fallback_search_google_btn"),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Google", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                if (query.isNotEmpty()) {
                                    recycleAndClearBitmap()
                                    onSendToAiHub(query)
                                } else {
                                    onShowToast("Isi atau scan teks terlebih dahulu.")
                                }
                            },
                            enabled = query.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fallback_send_ai_hub_btn"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Daftar AI", maxLines = 1)
                        }
                    }

                    // Quick AI chips (Claude, DeepSeek, ChatGPT, Perplexity, etc.)
                    if (query.isNotEmpty()) {
                        val quickProviders = remember(aiProviders) {
                            aiProviders.filter { it.enabledInPanel }.ifEmpty { aiProviders.take(4) }
                        }
                        Text(
                            text = "Kirim cepat ke AI (via Browser):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickProviders.forEach { provider ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        if (provider.autoCopyClipboard || !provider.supportsQueryParam) {
                                            OverlayUiHelper.copyToClipboard(context, query, showToast = false)
                                        }
                                        val url = ScanUrlBuilder.buildUrl(ScanTarget.Ai(provider), query)
                                        OverlayUiHelper.openUrlInBrowser(context, url)
                                        onShowToast("Dibuka di ${provider.name} (mode browser fallback).")
                                    },
                                    label = { Text(provider.shortLabel) },
                                )
                            }
                        }
                    }

                    // Copy & Share Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (query.isNotEmpty()) {
                                    OverlayUiHelper.copyToClipboard(context, query)
                                    onShowToast("Teks disalin ke clipboard.")
                                }
                            },
                            enabled = query.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fallback_copy_btn"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin")
                        }
                        OutlinedButton(
                            onClick = {
                                if (query.isNotEmpty()) {
                                    OverlayUiHelper.shareText(context, query)
                                }
                            },
                            enabled = query.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fallback_share_btn"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pengganti Panel Tepi di dalam aplikasi saat Layanan Aksesibilitas tidak aktif,
 * ditolak pengguna, dibatasi sistem, atau gagal terhubung.
 */
@Composable
fun InAppQuickPanelDialog(
    fallbackState: AccessibilityFallbackState,
    onOpenFallbackScan: () -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenGuide: () -> Unit,
    onSetPreferFallback: (Boolean) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("in_app_quick_panel_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panel Cepat (Mode Cadangan)",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = fallbackState.mode.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup panel cadangan")
                    }
                }

                Text(
                    text = fallbackState.summaryMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                fallbackState.lastActionFailure?.let { failure ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Aksi terakhir: ${failure.actionName} (${failure.reason})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = failure.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                QuickPanelActionRow(
                    icon = Icons.Rounded.DocumentScanner,
                    title = "Scan Foto / Screenshot (OCR)",
                    subtitle = "Pilih gambar lewat Photo Picker tanpa izin penyimpanan",
                    accent = MaterialTheme.colorScheme.primary,
                    testTag = "quick_panel_fallback_scan",
                    onClick = {
                        onDismiss()
                        onOpenFallbackScan()
                    },
                )
                QuickPanelActionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Daftar AI & Browser",
                    subtitle = "Buka Claude, DeepSeek, ChatGPT & AI kustom via browser",
                    accent = Color(0xFF4A6FA5),
                    testTag = "quick_panel_ai_hub",
                    onClick = {
                        onDismiss()
                        onOpenAiHub()
                    },
                )
                QuickPanelActionRow(
                    icon = Icons.Rounded.SportsEsports,
                    title = "24 Mini Game Offline",
                    subtitle = "Main penuh di dalam aplikasi tanpa overlay",
                    accent = Color(0xFF34A853),
                    testTag = "quick_panel_games",
                    onClick = {
                        onDismiss()
                        onOpenGames()
                    },
                )

                // Context-aware recovery actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            onSetPreferFallback(false)
                            if (!SettingsFallbackNavigator.openAccessibilitySettings(context)) {
                                onShowToast("Tidak dapat membuka setelan sistem.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_panel_open_accessibility"),
                    ) {
                        Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aksesibilitas", maxLines = 1)
                    }

                    if (fallbackState.mode == AccessibilityMode.ENABLED_NOT_BOUND) {
                        OutlinedButton(
                            onClick = {
                                if (!SettingsFallbackNavigator.openBatteryOptimizationSettings(context)) {
                                    onShowToast("Tidak dapat membuka pengaturan baterai.")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Baterai", maxLines = 1)
                        }
                    } else if (fallbackState.supportsRestrictedSettingsUnlock) {
                        OutlinedButton(
                            onClick = {
                                if (!SettingsFallbackNavigator.openAppDetailsSettings(context)) {
                                    onShowToast("Tidak dapat membuka Info Aplikasi.")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.AppSettingsAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Info App", maxLines = 1)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenGuide()
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Panduan Lengkap")
                    }
                    TextButton(
                        onClick = {
                            onSetPreferFallback(!fallbackState.preferFallbackMode)
                            onShowToast(
                                if (!fallbackState.preferFallbackMode) {
                                    "Mode Cadangan diaktifkan sebagai pilihan utama."
                                } else {
                                    "Pengingat Aksesibilitas diaktifkan kembali."
                                },
                            )
                            onDismiss()
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(
                            if (fallbackState.preferFallbackMode) "Coba Overlay Lagi" else "Tetap Mode Cadangan",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPanelActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun decodeScaledSoftwareBitmap(
    context: Context,
    uri: Uri,
    maxDimension: Int,
): Bitmap {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = false
        val w = info.size.width
        val h = info.size.height
        val longest = max(w, h)
        if (longest > maxDimension && longest > 0) {
            val scale = maxDimension.toFloat() / longest.toFloat()
            decoder.setTargetSize(
                (w * scale).toInt().coerceAtLeast(1),
                (h * scale).toInt().coerceAtLeast(1),
            )
        }
    }
}
