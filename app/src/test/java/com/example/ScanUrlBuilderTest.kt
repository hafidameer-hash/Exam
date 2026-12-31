package com.example

import com.example.data.ScanTarget
import com.example.data.ScanUrlBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanUrlBuilderTest {
    @Test
    fun buildsEncodedGoogleUrl() {
        val url = ScanUrlBuilder.buildUrl(ScanTarget.GOOGLE, "harga emas hari ini")
        assertEquals("https://www.google.com/search?q=harga+emas+hari+ini", url)
    }

    @Test
    fun buildsEncodedGoogleAiUrl() {
        val url = ScanUrlBuilder.buildUrl(ScanTarget.GOOGLE_AI, "cara kerja OCR")
        assertEquals("https://www.google.com/search?udm=50&q=cara+kerja+OCR", url)
    }

    @Test
    fun buildsEncodedChatGptUrl() {
        val url = ScanUrlBuilder.buildUrl(ScanTarget.CHATGPT, "jelaskan Kotlin & Compose")
        assertTrue(url.startsWith("https://chatgpt.com/?q="))
        assertTrue(url.contains("%26"))
    }
}
