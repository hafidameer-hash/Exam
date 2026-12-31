package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AccentPalette
import com.example.data.AppearanceSettings
import com.example.data.HandleStyle
import com.example.data.ThemeSurfaceStyle
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

@Composable
fun ThemeAndColorSection(
    appearance: AppearanceSettings,
    viewModel: MainViewModel,
) {
    var showCustomPicker by remember { mutableStateOf(appearance.customAccentArgb != 0) }
    var showHandleColors by remember { mutableStateOf(appearance.customHandleColorArgb != 0) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Tema Latar (Surface Theme)
        CustomizationCard {
            Text(
                text = "Tema Latar",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Pilih suasana layar gelap, hitam AMOLED hemat baterai, atau terang.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeSurfaceStyle.entries.forEach { style ->
                    val selected = appearance.surfaceStyle == style
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(style.bgHex),
                        border = BorderStroke(
                            width = if (selected) 2.2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color(style.borderHex),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.setSurfaceStyle(style) }
                            .testTag("surface_${style.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(style.surfaceElevatedHex))
                                        .border(0.8.dp, Color(style.borderHex), CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(appearance.primaryColor),
                                )
                            }
                            Text(
                                text = style.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(style.textPrimaryHex),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Warna Aksen Preset + Kustom Hue/Saturation/Brightness
        CustomizationCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Warna Aksen Utama",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = AppearanceSettings.toHexString(appearance.resolvedPrimaryArgb),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                FilterChip(
                    selected = showCustomPicker,
                    onClick = { showCustomPicker = !showCustomPicker },
                    label = { Text("Kustom") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Colorize,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.testTag("toggle_custom_accent_btn"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AccentPalette.entries.forEach { palette ->
                    val selected = appearance.customAccentArgb == 0 && appearance.accentPalette == palette
                    ColorSwatchCircle(
                        color = Color(palette.primaryArgb),
                        label = palette.displayName,
                        selected = selected,
                        onClick = {
                            showCustomPicker = false
                            viewModel.setAccentPalette(palette)
                        },
                        testTag = "accent_${palette.name.lowercase()}",
                    )
                }
            }

            AnimatedVisibility(visible = showCustomPicker) {
                HsvColorSliders(
                    initialArgb = appearance.resolvedPrimaryArgb,
                    onColorChanged = { argb -> viewModel.setCustomAccentArgb(argb) },
                    onUsePreset = {
                        showCustomPicker = false
                        viewModel.setCustomAccentArgb(0)
                    },
                )
            }
        }

        // Warna & Gaya Pegangan Tepi
        CustomizationCard {
            Text(
                text = "Gaya Pegangan Tepi",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val styles = HandleStyle.entries
                styles.forEachIndexed { index, style ->
                    SegmentedButton(
                        selected = appearance.handleStyle == style,
                        onClick = { viewModel.setHandleStyle(style) },
                        shape = SegmentedButtonDefaults.itemShape(index, styles.size),
                        modifier = Modifier.testTag("handle_style_${style.name.lowercase()}"),
                    ) {
                        Text(style.displayName, maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Warna Pegangan Terpisah",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (appearance.customHandleColorArgb == 0) {
                            "Mengikuti warna aksen utama"
                        } else {
                            AppearanceSettings.toHexString(appearance.resolvedHandleArgb)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = showHandleColors,
                    onCheckedChange = { enabled ->
                        showHandleColors = enabled
                        if (!enabled) {
                            viewModel.setCustomHandleColorArgb(0)
                        }
                    },
                    modifier = Modifier.testTag("handle_custom_color_switch"),
                )
            }

            AnimatedVisibility(visible = showHandleColors) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val handleSwatches = listOf(
                        "Espresso" to 0xFF6F4E37.toInt(),
                        "Karamel" to 0xFF9C6644.toInt(),
                        "Krem" to 0xFFEAE0D3.toInt(),
                        "Cyan" to 0xFF0E7490.toInt(),
                        "Zamrud" to 0xFF15803D.toInt(),
                        "Ungu" to 0xFF6D28D9.toInt(),
                        "Coral" to 0xFFBE123C.toInt(),
                        "Amber" to 0xFFB45309.toInt(),
                    )
                    handleSwatches.forEach { (name, argb) ->
                        val selected = appearance.resolvedHandleArgb == argb
                        ColorSwatchCircle(
                            color = Color(argb),
                            label = name,
                            selected = selected,
                            onClick = { viewModel.setCustomHandleColorArgb(argb) },
                            testTag = "handle_color_${name.lowercase()}",
                        )
                    }
                }
            }
        }

        // Bentuk & Opasitas Panel
        CustomizationCard {
            CompactSliderRow(
                label = "Kelengkungan Sudut",
                valueText = "${appearance.cornerRadiusDp} dp",
                value = appearance.cornerRadiusDp.toFloat(),
                valueRange = 8f..32f,
                onValueChange = { viewModel.setCornerRadiusDp(it.roundToInt()) },
                testTag = "slider_corner_radius",
            )
            CompactSliderRow(
                label = "Transparansi Panel Kontrol",
                valueText = "${(appearance.panelOpacity * 100).roundToInt()}%",
                value = appearance.panelOpacity,
                valueRange = 0.45f..1.0f,
                onValueChange = viewModel::setPanelOpacity,
                testTag = "slider_panel_opacity",
            )
        }

        OutlinedButton(
            onClick = {
                showCustomPicker = false
                showHandleColors = false
                viewModel.resetAppearance()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_appearance_button"),
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Reset Semua Warna & Tampilan")
        }
    }
}

@Composable
fun ScanZoneStyleSection(
    appearance: AppearanceSettings,
    viewModel: MainViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Live mini crop-zone preview
        CustomizationCard {
            Text(
                text = "Pratinjau Zona Scan",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Dim layer
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF040810).copy(alpha = appearance.scanDimOpacity)),
                )
                // Simulated crop box
                val boxShape = RoundedCornerShape((appearance.cornerRadiusDp * 0.5f).coerceIn(4f, 18f).dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(86.dp)
                        .clip(boxShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f))
                        .border(
                            width = appearance.scanStrokeWidthDp.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = boxShape,
                        ),
                ) {
                    if (appearance.scanShowGrid) {
                        Row(modifier = Modifier.matchParentSize()) {
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(86.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            )
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(86.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            )
                            Spacer(Modifier.weight(1f))
                        }
                        Column(modifier = Modifier.matchParentSize()) {
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            )
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            )
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    if (appearance.scanShowDimensions) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp),
                        ) {
                            Text(
                                text = "780 × 360 px",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        CustomizationCard {
            CompactSliderRow(
                label = "Kegelapan Latar Saat Scan",
                valueText = "${(appearance.scanDimOpacity * 100).roundToInt()}%",
                value = appearance.scanDimOpacity,
                valueRange = 0.25f..0.85f,
                onValueChange = viewModel::setScanDimOpacity,
                testTag = "slider_scan_dim",
            )
            CompactSliderRow(
                label = "Ketebalan Garis Kotak",
                valueText = String.format("%.1f dp", appearance.scanStrokeWidthDp),
                value = appearance.scanStrokeWidthDp,
                valueRange = 1.0f..4.5f,
                onValueChange = viewModel::setScanStrokeWidthDp,
                testTag = "slider_scan_stroke",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Garis Bantu 3×3",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Muncul halus saat menggeser atau mengubah ukuran kotak",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = appearance.scanShowGrid,
                    onCheckedChange = viewModel::setScanShowGrid,
                    modifier = Modifier.testTag("switch_scan_grid"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Label Ukuran Piksel",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Tampilkan lebar × tinggi area seleksi di layar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = appearance.scanShowDimensions,
                    onCheckedChange = viewModel::setScanShowDimensions,
                    modifier = Modifier.testTag("switch_scan_dims"),
                )
            }
        }
    }
}

@Composable
private fun CustomizationCard(content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.28f),
                    shape = CircleShape,
                ),
        ) {
            if (selected) {
                val iconTint = if (AppearanceSettings.readableTextOn(
                        android.graphics.Color.rgb(
                            (color.red * 255).toInt(),
                            (color.green * 255).toInt(),
                            (color.blue * 255).toInt(),
                        ),
                    ) == 0xFF06131A.toInt()
                ) {
                    Color(0xFF06131A)
                } else {
                    Color.White
                }
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Terpilih",
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun HsvColorSliders(
    initialArgb: Int,
    onColorChanged: (Int) -> Unit,
    onUsePreset: () -> Unit,
) {
    val initHsv = remember { AppearanceSettings.argbToHsv(initialArgb) }
    var hue by remember { mutableFloatStateOf(initHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initHsv[1].coerceAtLeast(0.25f)) }
    var brightness by remember { mutableFloatStateOf(initHsv[2].coerceAtLeast(0.45f)) }
    val previewColor = Color(AppearanceSettings.hsvToArgb(hue, saturation, brightness))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                RoundedCornerShape(16.dp),
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(previewColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Pemilih Warna Bebas",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onUsePreset) {
                Text("Pakai Preset")
            }
        }

        CompactSliderRow(
            label = "Hue (Warna)",
            valueText = "${hue.roundToInt()}°",
            value = hue,
            valueRange = 0f..360f,
            onValueChange = {
                hue = it
                onColorChanged(AppearanceSettings.hsvToArgb(hue, saturation, brightness))
            },
            testTag = "slider_custom_hue",
        )
        CompactSliderRow(
            label = "Saturasi",
            valueText = "${(saturation * 100).roundToInt()}%",
            value = saturation,
            valueRange = 0.15f..1.0f,
            onValueChange = {
                saturation = it
                onColorChanged(AppearanceSettings.hsvToArgb(hue, saturation, brightness))
            },
            testTag = "slider_custom_saturation",
        )
        CompactSliderRow(
            label = "Kecerahan",
            valueText = "${(brightness * 100).roundToInt()}%",
            value = brightness,
            valueRange = 0.35f..1.0f,
            onValueChange = {
                brightness = it
                onColorChanged(AppearanceSettings.hsvToArgb(hue, saturation, brightness))
            },
            testTag = "slider_custom_brightness",
        )
    }
}

@Composable
private fun CompactSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
