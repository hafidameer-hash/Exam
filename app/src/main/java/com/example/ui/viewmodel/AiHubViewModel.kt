package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCategory
import com.example.data.AiProvider
import com.example.data.AiProviderCatalog
import com.example.data.AiUrlHelper
import com.example.data.ScanPreferencesRepository
import com.example.service.OverlayUiHelper
import com.example.service.ServiceStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AiHubViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ScanPreferencesRepository(application.applicationContext)

    val providers: StateFlow<List<AiProvider>> = repository.aiProvidersFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            AiProviderCatalog.builtInProviders,
        )

    private val _selectedCategory = MutableStateFlow(AiCategory.ALL)
    val selectedCategory: StateFlow<AiCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val filteredProviders: StateFlow<List<AiProvider>> = combine(
        providers,
        _selectedCategory,
        _searchQuery,
    ) { all, category, query ->
        val trimmed = query.trim()
        all.filter { provider ->
            val matchesCategory = when (category) {
                AiCategory.ALL -> true
                AiCategory.CUSTOM -> !provider.isBuiltIn
                else -> provider.category == category
            }
            val matchesQuery = trimmed.isEmpty() ||
                provider.name.contains(trimmed, ignoreCase = true) ||
                provider.description.contains(trimmed, ignoreCase = true) ||
                provider.urlTemplate.contains(trimmed, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AiProviderCatalog.builtInProviders,
    )

    fun selectCategory(category: AiCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(value: String) {
        _searchQuery.value = value
    }

    fun updatePrompt(value: String) {
        _promptInput.value = value
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun saveCustomProvider(
        existingId: String?,
        name: String,
        urlTemplate: String,
        description: String,
        category: AiCategory,
        accentArgb: Int,
        autoCopyClipboard: Boolean,
        enabledInPanel: Boolean,
    ): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return "Nama AI wajib diisi."
        val normalizedUrl = AiUrlHelper.normalizeHttpsUrl(urlTemplate)
            ?: return "Masukkan URL https:// yang valid (contoh: https://claude.ai/new?q={query})."

        val provider = AiProvider(
            id = existingId ?: AiProviderCatalog.createCustomId(),
            name = cleanName,
            shortLabel = cleanName.take(12).trim(),
            urlTemplate = normalizedUrl,
            description = description.trim().ifBlank { "AI kustom yang Anda tambahkan sendiri." },
            category = category,
            accentArgb = accentArgb,
            autoCopyClipboard = autoCopyClipboard,
            isBuiltIn = false,
            enabledInPanel = enabledInPanel,
        )

        viewModelScope.launch {
            repository.saveCustomProvider(provider)
            _statusMessage.value = if (existingId == null) {
                "${provider.name} ditambahkan ke daftar AI."
            } else {
                "${provider.name} berhasil diperbarui."
            }
        }
        return null
    }

    fun deleteCustomProvider(provider: AiProvider) {
        if (provider.isBuiltIn) return
        viewModelScope.launch {
            repository.deleteCustomProvider(provider.id)
            _statusMessage.value = "${provider.name} dihapus."
        }
    }

    fun toggleInPanel(provider: AiProvider) {
        val nextEnabled = !provider.enabledInPanel
        viewModelScope.launch {
            repository.setProviderEnabledInPanel(provider.id, nextEnabled)
            _statusMessage.value = if (nextEnabled) {
                "${provider.name} ditampilkan di Panel Tepi."
            } else {
                "${provider.name} disembunyikan dari Panel Tepi."
            }
        }
    }

    fun openProvider(context: Context, provider: AiProvider, preferBrowser: Boolean) {
        val query = _promptInput.value.trim()
        if (query.isNotEmpty() && (provider.autoCopyClipboard || !provider.supportsQueryParam)) {
            OverlayUiHelper.copyToClipboard(context, query, showToast = false)
        }

        if (!preferBrowser && ServiceStateBus.openFloatingAi(provider, query)) {
            _statusMessage.value = if (query.isNotEmpty() && (provider.autoCopyClipboard || !provider.supportsQueryParam)) {
                "Membuka ${provider.name} melayang (teks disalin ke clipboard)."
            } else {
                "Membuka ${provider.name} melayang."
            }
            return
        }

        val url = AiUrlHelper.buildUrl(provider, query)
        OverlayUiHelper.openUrlInBrowser(context, url)
        _statusMessage.value = when {
            !preferBrowser && query.isNotEmpty() && (provider.autoCopyClipboard || !provider.supportsQueryParam) ->
                "Overlay tidak aktif — ${provider.name} dibuka di browser & teks disalin."
            !preferBrowser ->
                "Overlay tidak aktif — ${provider.name} dibuka di browser (mode cadangan)."
            query.isNotEmpty() && (provider.autoCopyClipboard || !provider.supportsQueryParam) ->
                "Teks disalin — tempel bila belum terisi di ${provider.name}."
            else ->
                "Membuka ${provider.name} di browser."
        }
    }
}
