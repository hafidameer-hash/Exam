package com.example.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.example.service.ScanMelayangAccessibilityService
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class ScanTarget(
    open val id: String,
    open val label: String,
    open val description: String,
    open val requiresWebView: Boolean,
) {
    data object Google : ScanTarget(
        id = "google",
        label = "Scan Google",
        description = "Cari teks hasil scan di Google Search",
        requiresWebView = true,
    )

    data object CopyShare : ScanTarget(
        id = "copy_share",
        label = "Scan Teks",
        description = "Salin atau bagikan teks hasil baca",
        requiresWebView = false,
    )

    data object GoogleAi : ScanTarget(
        id = "google_ai",
        label = "Google AI",
        description = "Buka Mode AI Google (udm=50)",
        requiresWebView = true,
    )

    data class Ai(val provider: AiProvider) : ScanTarget(
        id = "ai_${provider.id}",
        label = provider.shortLabel,
        description = provider.description,
        requiresWebView = true,
    )
}

object ScanUrlBuilder {
    fun buildUrl(target: ScanTarget, rawQuery: String): String {
        val cleaned = rawQuery.trim()
        val encoded = URLEncoder.encode(cleaned, StandardCharsets.UTF_8.name())
        return when (target) {
            ScanTarget.Google -> "https://www.google.com/search?q=$encoded"
            ScanTarget.GoogleAi -> "https://www.google.com/search?udm=50&q=$encoded"
            ScanTarget.CopyShare -> "https://www.google.com/search?q=$encoded"
            is ScanTarget.Ai -> AiUrlHelper.buildUrl(target.provider, cleaned)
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

object AppBridge {
    const val EXTRA_INITIAL_PROMPT = "extra_initial_prompt"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val EXTRA_OPEN_FALLBACK_SCAN = "extra_open_fallback_scan"
    const val EXTRA_OPEN_FALLBACK_PANEL = "extra_open_fallback_panel"
    const val EXTRA_FALLBACK_REASON = "extra_fallback_reason"
    const val TAB_HOME = "home"
    const val TAB_AI = "ai"
    const val TAB_GAMES = "games"
    const val TAB_SETTINGS = "settings"
    const val TAB_GUIDE = "guide"
}
