package com.example

import com.example.data.AiCategory
import com.example.data.AiProvider
import com.example.data.AiProviderCatalog
import com.example.data.AiUrlHelper
import com.example.data.ScanTarget
import com.example.data.ScanUrlBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanUrlBuilderTest {
    @Test
    fun buildsEncodedGoogleUrl() {
        val url = ScanUrlBuilder.buildUrl(ScanTarget.Google, "harga emas hari ini")
        assertEquals("https://www.google.com/search?q=harga+emas+hari+ini", url)
    }

    @Test
    fun buildsEncodedGoogleAiUrl() {
        val url = ScanUrlBuilder.buildUrl(ScanTarget.GoogleAi, "cara kerja OCR")
        assertEquals("https://www.google.com/search?udm=50&q=cara+kerja+OCR", url)
    }

    @Test
    fun buildsEncodedClaudeAndDeepSeekUrls() {
        val claude = AiProviderCatalog.builtInProviders.first { it.id == "claude" }
        val deepseek = AiProviderCatalog.builtInProviders.first { it.id == "deepseek" }
        val chatgpt = AiProviderCatalog.builtInProviders.first { it.id == "chatgpt" }

        val claudeUrl = ScanUrlBuilder.buildUrl(ScanTarget.Ai(claude), "jelaskan Kotlin & Compose")
        assertTrue(claudeUrl.startsWith("https://claude.ai/new?q="))
        assertTrue(claudeUrl.contains("%26"))

        val deepseekUrl = ScanUrlBuilder.buildUrl(ScanTarget.Ai(deepseek), "rumus phytagoras")
        assertEquals("https://chat.deepseek.com/?q=rumus+phytagoras", deepseekUrl)

        val chatGptUrl = ScanUrlBuilder.buildUrl(ScanTarget.Ai(chatgpt), "jelaskan Kotlin & Compose")
        assertTrue(chatGptUrl.startsWith("https://chatgpt.com/?q="))
        assertTrue(chatGptUrl.contains("%26"))
    }

    @Test
    fun stripsQueryPlaceholderWhenQueryBlank() {
        val claude = AiProviderCatalog.builtInProviders.first { it.id == "claude" }
        assertEquals("https://claude.ai/new", AiUrlHelper.buildUrl(claude, "   "))
    }

    @Test
    fun customProviderWithoutQueryReturnsBaseUrl() {
        val custom = AiProvider(
            id = "custom_1",
            name = "Bot Saya",
            shortLabel = "Bot Saya",
            urlTemplate = "https://contoh-ai.example.com/chat",
            description = "Custom",
            category = AiCategory.CUSTOM,
            accentArgb = 0xFF6F4E37.toInt(),
            isBuiltIn = false,
        )
        assertEquals(
            "https://contoh-ai.example.com/chat",
            ScanUrlBuilder.buildUrl(ScanTarget.Ai(custom), "apa saja"),
        )
    }

    @Test
    fun validatesHttpsOnlyUrls() {
        assertEquals(
            "https://claude.ai/new?q={query}",
            AiUrlHelper.normalizeHttpsUrl("claude.ai/new?q={query}"),
        )
        assertEquals(
            "https://chat.deepseek.com/?q={query}",
            AiUrlHelper.normalizeHttpsUrl("https://chat.deepseek.com/?q={query}"),
        )
        assertNull(AiUrlHelper.normalizeHttpsUrl("http://tidak-aman.example.com"))
        assertNull(AiUrlHelper.normalizeHttpsUrl("javascript:alert(1)"))
        assertNull(AiUrlHelper.normalizeHttpsUrl("file:///sdcard/test.html"))
        assertNull(AiUrlHelper.normalizeHttpsUrl("   "))
    }

    @Test
    fun builtInCatalogContainsManyProvidersWithoutGemini() {
        val ids = AiProviderCatalog.builtInProviders.map { it.id }
        assertTrue(ids.size >= 12)
        assertTrue("claude" in ids)
        assertTrue("deepseek" in ids)
        assertTrue("chatgpt" in ids)
        assertTrue("perplexity" in ids)
        assertTrue(ids.none { it.contains("gemini", ignoreCase = true) })
    }
}
