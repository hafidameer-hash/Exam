package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiCategory
import com.example.data.AiProvider
import com.example.data.AiProviderCatalog
import com.example.data.AppearanceSettings

@Composable
fun AddCustomAiDialog(
    editingProvider: AiProvider?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        urlTemplate: String,
        description: String,
        category: AiCategory,
        accentArgb: Int,
        autoCopyClipboard: Boolean,
        enabledInPanel: Boolean,
    ) -> String?,
) {
    var name by remember(editingProvider) { mutableStateOf(editingProvider?.name.orEmpty()) }
    var urlTemplate by remember(editingProvider) { mutableStateOf(editingProvider?.urlTemplate.orEmpty()) }
    var description by remember(editingProvider) { mutableStateOf(editingProvider?.description.orEmpty()) }
    var category by remember(editingProvider) {
        mutableStateOf(editingProvider?.category ?: AiCategory.CUSTOM)
    }
    var accentArgb by remember(editingProvider) {
        mutableIntStateOf(editingProvider?.accentArgb ?: AiProviderCatalog.customAccentSwatches.first().second)
    }
    var autoCopy by remember(editingProvider) { mutableStateOf(editingProvider?.autoCopyClipboard ?: true) }
    var enabledInPanel by remember(editingProvider) { mutableStateOf(editingProvider?.enabledInPanel ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val selectableCategories = listOf(
        AiCategory.CHAT,
        AiCategory.SEARCH,
        AiCategory.CODING,
        AiCategory.CUSTOM,
    )

    val previewBadge = remember(name) {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
            parts.size == 1 -> parts[0].uppercase()
            else -> "AI"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(accentArgb).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(accentArgb).copy(alpha = 0.45f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = previewBadge,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(accentArgb),
                        )
                    }
                }
                Text(
                    text = if (editingProvider == null) "Tambah AI Sendiri" else "Edit AI Kustom",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Nama AI") },
                    placeholder = { Text("Contoh: DeepSeek Kerja / Bot Pribadi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_ai_name_input"),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = urlTemplate,
                        onValueChange = {
                            urlTemplate = it
                            errorText = null
                        },
                        label = { Text("URL HTTPS") },
                        placeholder = { Text("https://contoh-ai.com/?q={query}") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_ai_url_input"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AssistChip(
                            onClick = {
                                if (!urlTemplate.contains(AiProvider.QUERY_PLACEHOLDER)) {
                                    urlTemplate = when {
                                        urlTemplate.isBlank() -> "https://?q={query}"
                                        urlTemplate.contains("?") -> "$urlTemplate&q={query}"
                                        else -> "${urlTemplate.trimEnd('/')}/?q={query}"
                                    }
                                }
                            },
                            label = { Text("Sisipkan {query}") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AddLink,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                    Text(
                        text = "Opsional: pakai {query} agar teks hasil scan otomatis masuk ke URL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Catatan singkat (opsional)") },
                    placeholder = { Text("Misalnya: untuk merangkum artikel & coding") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_ai_desc_input"),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        selectableCategories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Warna Label",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AiProviderCatalog.customAccentSwatches.forEach { (label, argb) ->
                            val selected = accentArgb == argb
                            val checkColor = Color(AppearanceSettings.readableTextOn(argb))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                2.5.dp,
                                                MaterialTheme.colorScheme.onSurface,
                                                CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { accentArgb = argb },
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = label,
                                        tint = checkColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Salin teks otomatis", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Memudahkan tempel jika situs tidak mengisi otomatis",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = autoCopy, onCheckedChange = { autoCopy = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tampilkan di Panel Tepi", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Muncul sebagai tombol cepat saat menggeser tepi layar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = enabledInPanel, onCheckedChange = { enabledInPanel = it })
                }

                errorText?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onSave(
                        editingProvider?.id,
                        name,
                        urlTemplate,
                        description,
                        category,
                        accentArgb,
                        autoCopy,
                        enabledInPanel,
                    )
                    if (err == null) {
                        onDismiss()
                    } else {
                        errorText = err
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("custom_ai_save_button"),
            ) {
                Text("Simpan")
            }
        },
    )
}
