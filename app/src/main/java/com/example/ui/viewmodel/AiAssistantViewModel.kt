package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAssistantVM"
private const val SEARCH_TIMEOUT_MS = 45_000L
private const val THINK_TIMEOUT_MS = 90_000L

enum class AiQueryMode(val label: String, val subtitle: String) {
    SEARCH_GROUNDING(
        label = "Cari Web",
        subtitle = "Info terbaru dengan Google Search Grounding (gemini-helium)",
    ),
    HIGH_THINKING(
        label = "Berpikir Mendalam",
        subtitle = "Analisis kompleks dengan ThinkingLevel.HIGH (gemini-4-carbon)",
    ),
}

data class GroundingSource(
    val title: String,
    val url: String,
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Loading(val mode: AiQueryMode) : AiUiState
    data class Streaming(
        val mode: AiQueryMode,
        val text: String,
        val sources: List<GroundingSource>,
    ) : AiUiState
    data class Success(
        val mode: AiQueryMode,
        val prompt: String,
        val text: String,
        val sources: List<GroundingSource>,
    ) : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiAssistantViewModel : ViewModel() {

    private val searchGroundingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-helium",
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content {
                text(
                    "Kamu adalah asisten riset ScanMelayang berbahasa Indonesia yang akurat, ringkas, dan jelas. " +
                        "Gunakan Google Search Grounding untuk memverifikasi fakta terbaru bila relevan.",
                )
            },
        )
    }

    // Dilarang mengatur maxOutputTokens pada mode High Thinking agar penalaran tidak terpotong.
    private val highThinkingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = content {
                text(
                    "Kamu adalah asisten pemecah masalah ScanMelayang berbahasa Indonesia. " +
                        "Pikirkan langkah demi langkah secara mendalam sebelum memberikan jawaban yang terstruktur dan siap pakai.",
                )
            },
        )
    }

    private val _selectedMode = MutableStateFlow(AiQueryMode.SEARCH_GROUNDING)
    val selectedMode: StateFlow<AiQueryMode> = _selectedMode.asStateFlow()

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun selectMode(mode: AiQueryMode) {
        _selectedMode.value = mode
    }

    fun updatePrompt(value: String) {
        _promptInput.value = value
    }

    fun clearResult() {
        _uiState.value = AiUiState.Idle
    }

    fun submitExternalQuery(prompt: String, mode: AiQueryMode) {
        _promptInput.value = prompt
        _selectedMode.value = mode
        submit(prompt, mode)
    }

    fun submit(
        query: String = _promptInput.value,
        mode: AiQueryMode = _selectedMode.value,
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = AiUiState.Error("Masukkan teks atau pertanyaan terlebih dahulu.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AiUiState.Loading(mode)
            val model = when (mode) {
                AiQueryMode.SEARCH_GROUNDING -> searchGroundingModel
                AiQueryMode.HIGH_THINKING -> highThinkingModel
            }
            val timeoutMs = when (mode) {
                AiQueryMode.SEARCH_GROUNDING -> SEARCH_TIMEOUT_MS
                AiQueryMode.HIGH_THINKING -> THINK_TIMEOUT_MS
            }

            try {
                val accumulatedText = StringBuilder()
                val collectedSources = LinkedHashMap<String, GroundingSource>()

                withTimeout(timeoutMs) {
                    model.generateContentStream(trimmed).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulatedText.append(delta)
                        }

                        chunk.candidates.forEach { candidate ->
                            val chunks = candidate.groundingMetadata?.groundingChunks.orEmpty()
                            chunks.forEach { gChunk ->
                                val web = gChunk.web
                                val url = web?.uri
                                if (!url.isNullOrBlank()) {
                                    val title = web.title?.takeIf { it.isNotBlank() } ?: url
                                    collectedSources.putIfAbsent(url, GroundingSource(title, url))
                                }
                            }
                        }

                        if (accumulatedText.isNotEmpty()) {
                            _uiState.value = AiUiState.Streaming(
                                mode = mode,
                                text = accumulatedText.toString(),
                                sources = collectedSources.values.toList(),
                            )
                        }
                    }
                }

                val finalText = accumulatedText.toString().trim()
                if (finalText.isNotEmpty()) {
                    _uiState.value = AiUiState.Success(
                        mode = mode,
                        prompt = trimmed,
                        text = finalText,
                        sources = collectedSources.values.toList(),
                    )
                } else {
                    _uiState.value = AiUiState.Error("Model mengembalikan jawaban kosong. Silakan coba lagi.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Permintaan AI melebihi batas waktu", e)
                _uiState.value = AiUiState.Error("Waktu permintaan habis. Periksa koneksi internet dan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menjalankan Gemini (${mode.name})", e)
                _uiState.value = AiUiState.Error(
                    e.localizedMessage ?: "Gagal menghubungi layanan Gemini AI. Pastikan koneksi internet aktif.",
                )
            }
        }
    }
}
