package com.example.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.example.service.ScanMelayangAccessibilityService
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class ScanTarget(
    val label: String,
    val description: String,
    val requiresWebView: Boolean,
) {
    GOOGLE(
        label = "Scan Google",
        description = "Cari teks hasil scan di Google Search",
        requiresWebView = true,
    ),
    COPY_SHARE(
        label = "Scan Teks",
        description = "Salin atau bagikan teks hasil baca",
        requiresWebView = false,
    ),
    GOOGLE_AI(
        label = "Google AI",
        description = "Buka Mode AI Google (udm=50)",
        requiresWebView = true,
    ),
    CHATGPT(
        label = "Scan ChatGPT",
        description = "Kirim teks ke ChatGPT (auto salin clipboard)",
        requiresWebView = true,
    ),
    GEMINI_AI(
        label = "AI Gemini",
        description = "Search Grounding & High Thinking di aplikasi",
        requiresWebView = false,
    ),
}

object ScanUrlBuilder {
    fun buildUrl(target: ScanTarget, rawQuery: String): String {
        val cleaned = rawQuery.trim()
        val encoded = URLEncoder.encode(cleaned, StandardCharsets.UTF_8.name())
        return when (target) {
            ScanTarget.GOOGLE -> "https://www.google.com/search?q=$encoded"
            ScanTarget.GOOGLE_AI -> "https://www.google.com/search?udm=50&q=$encoded"
            ScanTarget.CHATGPT -> "https://chatgpt.com/?q=$encoded"
            ScanTarget.COPY_SHARE, ScanTarget.GEMINI_AI -> "https://www.google.com/search?q=$encoded"
        }
    }
}

object AccessibilityHelper {
    fun isServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, ScanMelayangAccessibilityService::class.java)
            .flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabledServices.split(':')
            .any { it.equals(expected, ignoreCase = true) }
    }
}

object AiBridge {
    const val EXTRA_INITIAL_PROMPT = "extra_initial_prompt"
    const val EXTRA_AI_MODE = "extra_ai_mode"
    const val MODE_SEARCH = "search"
    const val MODE_THINK = "think"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val TAB_HOME = "home"
    const val TAB_AI = "ai"
    const val TAB_SETTINGS = "settings"
    const val TAB_GUIDE = "guide"
}
