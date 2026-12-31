package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

enum class AiCategory(val label: String) {
    ALL("Semua"),
    CHAT("Chat AI"),
    SEARCH("Riset & Web"),
    CODING("Coding"),
    CUSTOM("Kustom"),
}

data class AiProvider(
    val id: String,
    val name: String,
    val shortLabel: String,
    val urlTemplate: String,
    val description: String,
    val category: AiCategory,
    val accentArgb: Int,
    val autoCopyClipboard: Boolean = true,
    val isBuiltIn: Boolean = true,
    val enabledInPanel: Boolean = false,
) {
    val badgeText: String
        get() {
            val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
                parts.size == 1 -> parts[0].uppercase()
                else -> "AI"
            }
        }

    val supportsQueryParam: Boolean
        get() = urlTemplate.contains(QUERY_PLACEHOLDER)

    companion object {
        const val QUERY_PLACEHOLDER = "{query}"
    }
}

object AiProviderCatalog {
    val defaultPanelIds: List<String> = listOf(
        "claude",
        "deepseek",
        "chatgpt",
        "perplexity",
    )

    val customAccentSwatches: List<Pair<String, Int>> = listOf(
        "Espresso" to 0xFF6F4E37.toInt(),
        "Terracotta" to 0xFFC26B45.toInt(),
        "Slate" to 0xFF4A6FA5.toInt(),
        "Forest" to 0xFF2F7D63.toInt(),
        "Teal" to 0xFF2E7D8B.toInt(),
        "Plum" to 0xFF7C538B.toInt(),
        "Amber" to 0xFFC86A28.toInt(),
        "Charcoal" to 0xFF4B4A48.toInt(),
    )

    val builtInProviders: List<AiProvider> = listOf(
        AiProvider(
            id = "claude",
            name = "Claude",
            shortLabel = "Claude",
            urlTemplate = "https://claude.ai/new?q={query}",
            description = "Analisis tajam, penulisan rapi, dan ringkasan panjang dari Anthropic.",
            category = AiCategory.CHAT,
            accentArgb = 0xFFC26B45.toInt(),
            autoCopyClipboard = true,
            enabledInPanel = true,
        ),
        AiProvider(
            id = "deepseek",
            name = "DeepSeek",
            shortLabel = "DeepSeek",
            urlTemplate = "https://chat.deepseek.com/?q={query}",
            description = "Penalaran mendalam, matematika, dan pemrograman yang cepat.",
            category = AiCategory.CODING,
            accentArgb = 0xFF4A6FA5.toInt(),
            autoCopyClipboard = true,
            enabledInPanel = true,
        ),
        AiProvider(
            id = "chatgpt",
            name = "ChatGPT",
            shortLabel = "ChatGPT",
            urlTemplate = "https://chatgpt.com/?q={query}",
            description = "Asisten serbaguna untuk ide, terjemahan, dan diskusi harian.",
            category = AiCategory.CHAT,
            accentArgb = 0xFF2F7D63.toInt(),
            autoCopyClipboard = true,
            enabledInPanel = true,
        ),
        AiProvider(
            id = "perplexity",
            name = "Perplexity",
            shortLabel = "Perplexity",
            urlTemplate = "https://www.perplexity.ai/search?q={query}",
            description = "Jawaban berbasis riset web langsung beserta sumber sitasi.",
            category = AiCategory.SEARCH,
            accentArgb = 0xFF2E7D8B.toInt(),
            autoCopyClipboard = false,
            enabledInPanel = true,
        ),
        AiProvider(
            id = "grok",
            name = "Grok",
            shortLabel = "Grok",
            urlTemplate = "https://grok.com/?q={query}",
            description = "Diskusi aktual, tren cepat, dan jawaban langsung gaya santai.",
            category = AiCategory.SEARCH,
            accentArgb = 0xFF4B4A48.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "copilot",
            name = "Microsoft Copilot",
            shortLabel = "Copilot",
            urlTemplate = "https://copilot.microsoft.com/?q={query}",
            description = "Asisten produktivitas dan pencarian terintegrasi dari Microsoft.",
            category = AiCategory.SEARCH,
            accentArgb = 0xFF3F6CB5.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "mistral",
            name = "Mistral Le Chat",
            shortLabel = "Mistral",
            urlTemplate = "https://chat.mistral.ai/chat?q={query}",
            description = "Model Eropa cepat dan ringkas untuk chat maupun bantuan kode.",
            category = AiCategory.CHAT,
            accentArgb = 0xFFC86A28.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "qwen",
            name = "Qwen",
            shortLabel = "Qwen",
            urlTemplate = "https://chat.qwen.ai/?q={query}",
            description = "Kuat untuk multibahasa, analisis dokumen, dan coding.",
            category = AiCategory.CODING,
            accentArgb = 0xFF5E54A4.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "kimi",
            name = "Kimi",
            shortLabel = "Kimi",
            urlTemplate = "https://kimi.moonshot.cn/",
            description = "Cocok untuk membaca dan merangkum konteks teks panjang.",
            category = AiCategory.SEARCH,
            accentArgb = 0xFF6D5B4F.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "poe",
            name = "Poe",
            shortLabel = "Poe",
            urlTemplate = "https://poe.com/",
            description = "Satu platform untuk berpindah antar banyak bot dan model AI.",
            category = AiCategory.CHAT,
            accentArgb = 0xFF7C538B.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "meta_ai",
            name = "Meta AI",
            shortLabel = "Meta AI",
            urlTemplate = "https://www.meta.ai/",
            description = "Asisten cepat berbasis Llama untuk tanya jawab sehari-hari.",
            category = AiCategory.CHAT,
            accentArgb = 0xFF3E7CB1.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "you",
            name = "You.com",
            shortLabel = "You.com",
            urlTemplate = "https://you.com/search?q={query}",
            description = "Mesin pencari AI dengan ringkasan cepat dan tautan referensi.",
            category = AiCategory.SEARCH,
            accentArgb = 0xFF8F4B6E.toInt(),
            autoCopyClipboard = false,
        ),
        AiProvider(
            id = "duck_ai",
            name = "Duck.ai",
            shortLabel = "Duck.ai",
            urlTemplate = "https://duck.ai/",
            description = "Obrolan AI privat dari DuckDuckGo tanpa pelacakan akun.",
            category = AiCategory.CHAT,
            accentArgb = 0xFFC96A2E.toInt(),
            autoCopyClipboard = true,
        ),
        AiProvider(
            id = "phind",
            name = "Phind",
            shortLabel = "Phind",
            urlTemplate = "https://www.phind.com/search?q={query}",
            description = "Mesin jawab khusus developer untuk debugging dan referensi kode.",
            category = AiCategory.CODING,
            accentArgb = 0xFF507255.toInt(),
            autoCopyClipboard = false,
        ),
    )

    fun createCustomId(): String = "custom_${UUID.randomUUID().toString().take(8)}"

    fun mergeProviders(
        customProviders: List<AiProvider>,
        panelProviderIds: List<String>,
    ): List<AiProvider> {
        val pinnedSet = panelProviderIds.toSet()
        return (builtInProviders + customProviders).map { provider ->
            provider.copy(enabledInPanel = provider.id in pinnedSet)
        }
    }
}

object AiUrlHelper {
    /**
     * Memvalidasi & menormalkan URL AI agar wajib menggunakan skema https://.
     * Mengembalikan null jika URL kosong, tidak valid, atau memakai skema berisiko (mis. http/javascript/file).
     */
    fun normalizeHttpsUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val candidate = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains("://") -> return null
            trimmed.startsWith("javascript:", ignoreCase = true) -> return null
            trimmed.startsWith("data:", ignoreCase = true) -> return null
            trimmed.startsWith("file:", ignoreCase = true) -> return null
            else -> "https://$trimmed"
        }

        val sanitizedForParse = candidate.replace(AiProvider.QUERY_PLACEHOLDER, "QUERY_PLACEHOLDER")
        return runCatching {
            val uri = URI(sanitizedForParse)
            val host = uri.host
            if (!uri.scheme.equals("https", ignoreCase = true) || host.isNullOrBlank() || !host.contains('.')) {
                null
            } else {
                candidate
            }
        }.getOrNull()
    }

    fun buildUrl(provider: AiProvider, rawQuery: String): String {
        val cleaned = rawQuery.trim()
        val template = provider.urlTemplate.trim()
        if (!template.contains(AiProvider.QUERY_PLACEHOLDER)) {
            return template
        }
        if (cleaned.isEmpty()) {
            val base = template
                .replace(Regex("[?&][^=&]+=\\{query\\}"), "")
                .replace(AiProvider.QUERY_PLACEHOLDER, "")
                .trimEnd('?', '&')
            return base.ifBlank { template.replace(AiProvider.QUERY_PLACEHOLDER, "") }
        }
        val encoded = URLEncoder.encode(cleaned, StandardCharsets.UTF_8.name())
        return template.replace(AiProvider.QUERY_PLACEHOLDER, encoded)
    }
}

object AiProviderSerializer {
    fun encodeCustomProviders(providers: List<AiProvider>): String {
        val array = JSONArray()
        providers.filter { !it.isBuiltIn }.forEach { p ->
            val obj = JSONObject()
                .put("id", p.id)
                .put("name", p.name)
                .put("shortLabel", p.shortLabel)
                .put("urlTemplate", p.urlTemplate)
                .put("description", p.description)
                .put("category", p.category.name)
                .put("accentArgb", p.accentArgb)
                .put("autoCopyClipboard", p.autoCopyClipboard)
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeCustomProviders(json: String?): List<AiProvider> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val rawUrl = obj.optString("urlTemplate")
                    val normalizedUrl = AiUrlHelper.normalizeHttpsUrl(rawUrl) ?: continue
                    val category = runCatching {
                        AiCategory.valueOf(obj.optString("category", AiCategory.CUSTOM.name))
                    }.getOrDefault(AiCategory.CUSTOM)
                    add(
                        AiProvider(
                            id = id,
                            name = name,
                            shortLabel = obj.optString("shortLabel").ifBlank { name.take(12) },
                            urlTemplate = normalizedUrl,
                            description = obj.optString("description").ifBlank { "AI kustom yang Anda tambahkan sendiri." },
                            category = category,
                            accentArgb = obj.optInt("accentArgb", 0xFF6F4E37.toInt()),
                            autoCopyClipboard = obj.optBoolean("autoCopyClipboard", true),
                            isBuiltIn = false,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeIdList(ids: List<String>): String {
        val array = JSONArray()
        ids.distinct().forEach { array.put(it) }
        return array.toString()
    }

    fun decodeIdList(json: String?): List<String>? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }.getOrNull()
    }
}
