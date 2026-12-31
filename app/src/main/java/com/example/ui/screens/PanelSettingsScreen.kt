package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AppearanceSettings
import com.example.data.EdgeSide
import com.example.data.HandleStyle
import com.example.data.PanelSettings
import com.example.service.ServiceStateBus
import com.example.ui.components.ScanZoneStyleSection
import com.example.ui.components.ThemeAndColorSection
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

@Composable
fun PanelSettingsScreen(
    settings: PanelSettings,
    appearance: AppearanceSettings,
    isServiceActive: Boolean,
    viewModel: MainViewModel,
    onOpenQuickPanel: () -> Unit,
    onShowToast: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) }
    val sectionTitles = listOf("Warna", "Panel", "Scan")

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
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Kustomisasi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Atur warna tema, gaya pegangan tepi, dan tampilan zona scan secara langsung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Live Mini Screen Preview reflecting theme + handle + corner radius
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(104.dp)
                                .height(190.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                    RoundedCornerShape(appearance.cornerRadiusDp.coerceIn(10, 26).dp),
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                    RoundedCornerShape(appearance.cornerRadiusDp.coerceIn(10, 26).dp),
                                )
                                .padding(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        MaterialTheme.colorScheme.background,
                                        RoundedCornerShape((appearance.cornerRadiusDp - 3).coerceIn(8, 22).dp),
                                    ),
                            ) {
                                // Mini mock app cards inside preview phone
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.7f)
                                            .height(8.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(4.dp),
                                            ),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .background(
                                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                                RoundedCornerShape((appearance.cornerRadiusDp * 0.4f).coerceIn(4f, 12f).dp),
                                            ),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                RoundedCornerShape((appearance.cornerRadiusDp * 0.4f).coerceIn(4f, 12f).dp),
                                            ),
                                    )
                                }

                                // Simulated Edge Handle
                                if (settings.handleVisible) {
                                    val previewHeightDp = (settings.handleHeightDp * 0.48f).dp
                                    val previewWidthDp = (settings.handleWidthDp * 0.85f).coerceAtLeast(5f).dp
                                    val maxTravel = (182f - previewHeightDp.value).coerceAtLeast(0f)
                                    val yOffset = (maxTravel * settings.verticalPosition).roundToInt()
                                    val handleCorner = if (appearance.handleStyle == HandleStyle.FLAT) 2.dp else 8.dp
                                    val handleShape = if (settings.side == EdgeSide.RIGHT) {
                                        RoundedCornerShape(topStart = handleCorner, bottomStart = handleCorner)
                                    } else {
                                        RoundedCornerShape(topEnd = handleCorner, bottomEnd = handleCorner)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(
                                                if (settings.side == EdgeSide.RIGHT) {
                                                    Alignment.TopEnd
                                                } else {
                                                    Alignment.TopStart
                                                },
                                            )
                                            .offset { IntOffset(0, yOffset.dp.roundToPx()) }
                                            .width(previewWidthDp)
                                            .height(previewHeightDp)
                                            .alpha(settings.handleAlpha)
                                            .background(appearance.handleColor, handleShape)
                                            .then(
                                                if (appearance.handleStyle == HandleStyle.GLOW) {
                                                    Modifier.border(1.2.dp, Color.White.copy(alpha = 0.85f), handleShape)
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Pratinjau Langsung",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Tema: ${appearance.surfaceStyle.displayName}\n" +
                                    "Aksen: ${AppearanceSettings.toHexString(appearance.resolvedPrimaryArgb)}\n" +
                                    "Sudut: ${appearance.cornerRadiusDp} dp • ${appearance.handleStyle.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    if (!isServiceActive || !ServiceStateBus.openPanelPreview()) {
                                        onOpenQuickPanel()
                                        onShowToast("Overlay tidak aktif — dibuka sebagai Panel Cadangan.")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("preview_panel_button"),
                            ) {
                                Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isServiceActive) "Buka Panel" else "Panel Cadangan", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Segmented section switcher
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    sectionTitles.forEachIndexed { index, title ->
                        SegmentedButton(
                            selected = selectedSection == index,
                            onClick = { selectedSection = index },
                            shape = SegmentedButtonDefaults.itemShape(index, sectionTitles.size),
                            modifier = Modifier.testTag("settings_tab_${title.lowercase()}"),
                        ) {
                            Text(title)
                        }
                    }
                }
            }

            when (selectedSection) {
                0 -> item {
                    ThemeAndColorSection(
                        appearance = appearance,
                        viewModel = viewModel,
                    )
                }

                1 -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tampilkan pegangan tepi",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "Sembunyikan sementara tanpa mematikan layanan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = settings.handleVisible,
                                        onCheckedChange = viewModel::setHandleVisible,
                                        modifier = Modifier.testTag("handle_visible_switch"),
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Sisi Layar",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        val options = listOf(EdgeSide.LEFT to "Kiri", EdgeSide.RIGHT to "Kanan")
                                        options.forEachIndexed { index, (side, label) ->
                                            SegmentedButton(
                                                selected = settings.side == side,
                                                onClick = { viewModel.setEdgeSide(side) },
                                                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                                                modifier = Modifier.testTag("side_${side.name.lowercase()}_btn"),
                                            ) {
                                                Text(label)
                                            }
                                        }
                                    }
                                }
                            }
                        }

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
                                LabeledSlider(
                                    label = "Posisi Vertikal",
                                    valueText = "${(settings.verticalPosition * 100).roundToInt()}%",
                                    value = settings.verticalPosition,
                                    valueRange = 0.12f..0.88f,
                                    onValueChange = viewModel::setVerticalPosition,
                                    testTag = "slider_vertical_pos",
                                )
                                LabeledSlider(
                                    label = "Tinggi Pegangan",
                                    valueText = "${settings.handleHeightDp} dp",
                                    value = settings.handleHeightDp.toFloat(),
                                    valueRange = 64f..220f,
                                    onValueChange = { viewModel.setHandleHeightDp(it.roundToInt()) },
                                    testTag = "slider_handle_height",
                                )
                                LabeledSlider(
                                    label = "Ketebalan / Ukuran",
                                    valueText = "${settings.handleWidthDp} dp",
                                    value = settings.handleWidthDp.toFloat(),
                                    valueRange = 6f..20f,
                                    onValueChange = { viewModel.setHandleWidthDp(it.roundToInt()) },
                                    testTag = "slider_handle_width",
                                )
                                LabeledSlider(
                                    label = "Transparansi Pegangan",
                                    valueText = "${(settings.handleAlpha * 100).roundToInt()}%",
                                    value = settings.handleAlpha,
                                    valueRange = 0.20f..1.0f,
                                    onValueChange = viewModel::setHandleAlpha,
                                    testTag = "slider_handle_alpha",
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.resetFloatingWindow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("reset_webview_bounds_button"),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Reset Posisi & Ukuran Jendela WebView")
                        }
                    }
                }

                2 -> item {
                    ScanZoneStyleSection(
                        appearance = appearance,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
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
                style = MaterialTheme.typography.titleSmall,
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
            modifier = Modifier.testTag(testTag),
        )
    }
}
