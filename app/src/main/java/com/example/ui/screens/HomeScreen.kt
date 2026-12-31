package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.service.ServiceStateBus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.VioletTertiary
import com.example.ui.viewmodel.AiQueryMode

@Composable
fun HomeScreen(
    isServiceActive: Boolean,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiMode: (AiQueryMode) -> Unit,
    onShowToast: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_scan)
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
            // Hero Banner Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_scan,
                            contentDescription = "Ilustrasi ScanMelayang overlay",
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
                                        colors = listOf(
                                            Color.Transparent,
                                            ObsidianVoid.copy(alpha = 0.72f),
                                            ObsidianVoid.copy(alpha = 0.96f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isServiceActive) {
                                    MintSecondary.copy(alpha = 0.18f)
                                } else {
                                    AmberWarning.copy(alpha = 0.18f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isServiceActive) MintSecondary else AmberWarning,
                                ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isServiceActive) MintSecondary else AmberWarning),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isServiceActive) "OVERLAY SIAP" else "BELUM AKTIF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isServiceActive) MintSecondary else AmberWarning,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "ScanMelayang",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Geser tepi layar, pilih area 8 titik, baca teks lokal, dan cari tahu langsung tanpa keluar aplikasi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Status & Quick CTA Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isServiceActive) {
                            MintSecondary.copy(alpha = 0.45f)
                        } else {
                            AmberWarning.copy(alpha = 0.55f)
                        },
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isServiceActive) {
                            MaterialTheme.colorScheme.surfaceContainer
                        } else {
                            AmberContainer.copy(alpha = 0.35f)
                        },
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isServiceActive) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.WarningAmber
                                },
                                contentDescription = null,
                                tint = if (isServiceActive) MintSecondary else AmberWarning,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isServiceActive) {
                                        "Layanan Aksesibilitas Aktif"
                                    } else {
                                        "Aktifkan Aksesibilitas Dulu"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (isServiceActive) {
                                        "Pegangan panel tepi siap dipakai memakai TYPE_ACCESSIBILITY_OVERLAY."
                                    } else {
                                        "Diperlukan agar panel tepi, zona scan, dan jendela WebView dapat melayang tanpa SYSTEM_ALERT_WINDOW."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (isServiceActive) {
                                Button(
                                    onClick = {
                                        val ok = ServiceStateBus.openPanelPreview()
                                        if (!ok) {
                                            onShowToast("Buka ulang toggle ScanMelayang di Setelan Aksesibilitas.")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("test_edge_panel_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Uji Panel Tepi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_panel_settings_button"),
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Atur")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                        }.onFailure {
                                            onShowToast("Tidak dapat membuka setelan aksesibilitas.")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_accessibility_button"),
                                ) {
                                    Text("Buka Aksesibilitas", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenGuide,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_guide_button"),
                                ) {
                                    Text("Panduan")
                                }
                            }
                        }
                    }
                }
            }

            // Section Title
            item {
                Text(
                    text = "Mode Pencarian & Panel Tepi",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Feature Grid (2 columns)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FeatureTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Search,
                            accent = MaterialTheme.colorScheme.primary,
                            title = "Scan Google",
                            subtitle = "WebView kecil & pencarian ter-encode",
                            onClick = { onShowToast("Geser pegangan tepi lalu pilih Scan Google.") },
                        )
                        FeatureTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ContentCopy,
                            accent = MintSecondary,
                            title = "Scan Teks",
                            subtitle = "Salin/bagikan hasil OCR ML Kit lokal",
                            onClick = { onShowToast("Geser pegangan tepi lalu pilih Scan Teks.") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FeatureTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.AutoAwesome,
                            accent = VioletTertiary,
                            title = "Google AI",
                            subtitle = "Buka Google Mode AI (udm=50)",
                            onClick = { onShowToast("Geser pegangan tepi lalu pilih Google AI.") },
                        )
                        FeatureTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Forum,
                            accent = MintSecondary,
                            title = "Scan ChatGPT",
                            subtitle = "Auto salin clipboard + fallback browser",
                            onClick = { onShowToast("Geser pegangan tepi lalu pilih ChatGPT.") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FeatureTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_ai_search_card"),
                            icon = Icons.Rounded.Language,
                            accent = MaterialTheme.colorScheme.primary,
                            title = "Gemini Search",
                            subtitle = "Search Grounding info terbaru",
                            onClick = { onOpenAiMode(AiQueryMode.SEARCH_GROUNDING) },
                        )
                        FeatureTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_ai_think_card"),
                            icon = Icons.Rounded.Psychology,
                            accent = VioletTertiary,
                            title = "Berpikir Dalam",
                            subtitle = "Analisis kompleks High Thinking",
                            onClick = { onOpenAiMode(AiQueryMode.HIGH_THINKING) },
                        )
                    }
                }
            }

            // Privacy Highlight Footer
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hemat Baterai & Privasi Ketat",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Tanpa pemindaian latar belakang. Tanpa SYSTEM_ALERT_WINDOW. Bitmap layar langsung dihapus setelah OCR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
