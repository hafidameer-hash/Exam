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
import com.example.data.AccessibilityFallbackState
import com.example.data.AccessibilityMode
import com.example.data.SettingsFallbackNavigator
import com.example.service.ServiceStateBus
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextButton

private val HomeHeroScrim = Color(0xFF231710)
private val HomeHeroReadyTint = Color(0xFFBCE3C5)
private val HomeHeroPendingTint = Color(0xFFF3C98B)

@Composable
fun HomeScreen(
    isServiceActive: Boolean,
    fallbackState: AccessibilityFallbackState,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiHub: (String?) -> Unit,
    onOpenFallbackScan: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onSetPreferFallback: (Boolean) -> Unit,
    onDismissFailure: () -> Unit,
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
                    colors = CardDefaults.cardColors(containerColor = HomeHeroScrim),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_scan,
                            contentDescription = "Ilustrasi Hafid overlay",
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
                                            HomeHeroScrim.copy(alpha = 0.65f),
                                            HomeHeroScrim.copy(alpha = 0.94f),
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
                                    HomeHeroReadyTint.copy(alpha = 0.18f)
                                } else {
                                    HomeHeroPendingTint.copy(alpha = 0.2f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isServiceActive) HomeHeroReadyTint else HomeHeroPendingTint,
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
                                            .background(if (isServiceActive) HomeHeroReadyTint else HomeHeroPendingTint),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = fallbackState.mode.badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isServiceActive) HomeHeroReadyTint else HomeHeroPendingTint,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Hafid",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color(0xFFFAF7F2),
                            )
                            Text(
                                text = "Geser tepi layar, pilih area teks, dan cari tahu langsung tanpa keluar aplikasi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE6DDD3),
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
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        },
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isServiceActive) {
                            MaterialTheme.colorScheme.surfaceContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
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
                                tint = if (isServiceActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fallbackState.mode.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = fallbackState.summaryMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        fallbackState.lastActionFailure?.let { failure ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${failure.actionName}: ${failure.reason}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                        Text(
                                            text = failure.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = onDismissFailure, modifier = Modifier.height(48.dp)) {
                                        Text("OK")
                                    }
                                }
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
                                            onOpenQuickPanel()
                                            onShowToast("Panel overlay gagal dibuka — dialihkan ke Panel Cadangan.")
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
                                    onClick = onOpenFallbackScan,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_fallback_scan_button"),
                                ) {
                                    Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan Foto/OCR", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenQuickPanel,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_quick_panel_fallback_button"),
                                ) {
                                    Text("Panel", maxLines = 1)
                                }
                            }
                        }

                        if (!isServiceActive) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        onSetPreferFallback(false)
                                        if (!SettingsFallbackNavigator.openAccessibilitySettings(context)) {
                                            onShowToast("Tidak dapat membuka setelan sistem.")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_accessibility_button"),
                                ) {
                                    Text("Aktifkan Aksesibilitas", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (fallbackState.mode == AccessibilityMode.ENABLED_NOT_BOUND) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!SettingsFallbackNavigator.openBatteryOptimizationSettings(context)) {
                                                onShowToast("Tidak dapat membuka setelan baterai.")
                                            }
                                        },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Baterai")
                                    }
                                } else {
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
                            subtitle = if (isServiceActive) "WebView kecil & pencarian ter-encode" else "Via Photo Picker OCR & Browser",
                            onClick = {
                                if (isServiceActive) {
                                    onShowToast("Geser pegangan tepi lalu pilih Scan Google.")
                                } else {
                                    onOpenFallbackScan()
                                }
                            },
                        )
                        FeatureTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ContentCopy,
                            accent = MaterialTheme.colorScheme.secondary,
                            title = "Scan Teks",
                            subtitle = if (isServiceActive) "Salin/bagikan hasil OCR ML Kit lokal" else "Baca foto/screenshot tanpa overlay",
                            onClick = {
                                if (isServiceActive) {
                                    onShowToast("Geser pegangan tepi lalu pilih Scan Teks.")
                                } else {
                                    onOpenFallbackScan()
                                }
                            },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FeatureTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_claude_card"),
                            icon = Icons.Rounded.Forum,
                            accent = Color(0xFFC26B45),
                            title = "Claude",
                            subtitle = "Analisis tajam & penulisan rapi",
                            onClick = { onOpenAiHub("Claude") },
                        )
                        FeatureTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_deepseek_card"),
                            icon = Icons.Rounded.Psychology,
                            accent = Color(0xFF4A6FA5),
                            title = "DeepSeek",
                            subtitle = "Penalaran mendalam & coding cepat",
                            onClick = { onOpenAiHub("DeepSeek") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FeatureTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_perplexity_card"),
                            icon = Icons.Rounded.Language,
                            accent = Color(0xFF2E7D8B),
                            title = "Perplexity",
                            subtitle = "Riset web langsung + sumber sitasi",
                            onClick = { onOpenAiHub("Perplexity") },
                        )
                        FeatureTile(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_all_ai_card"),
                            icon = Icons.Rounded.AutoAwesome,
                            accent = MaterialTheme.colorScheme.primary,
                            title = "14+ AI & Kustom",
                            subtitle = "ChatGPT, Grok, Qwen, atau tambah sendiri",
                            onClick = { onOpenAiHub(null) },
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
