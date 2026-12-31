package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessibilityHelper
import com.example.data.EdgeSide
import com.example.data.PanelSettings
import com.example.data.ScanPreferencesRepository
import com.example.service.ServiceStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val preferencesRepository = ScanPreferencesRepository(application.applicationContext)

    private val _settingsEnabledInSystem = MutableStateFlow(
        AccessibilityHelper.isServiceEnabled(application.applicationContext),
    )

    val isServiceActive: StateFlow<Boolean> = combine(
        ServiceStateBus.isConnected,
        _settingsEnabledInSystem,
    ) { connected, enabledInSettings ->
        connected || enabledInSettings
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val panelSettings: StateFlow<PanelSettings> = preferencesRepository.panelSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PanelSettings())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun refreshAccessibilityStatus() {
        _settingsEnabledInSystem.value =
            AccessibilityHelper.isServiceEnabled(getApplication<Application>().applicationContext)
    }

    fun setHandleVisible(visible: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePanelSettings { it.copy(handleVisible = visible) }
        }
    }

    fun setEdgeSide(side: EdgeSide) {
        viewModelScope.launch {
            preferencesRepository.updatePanelSettings { it.copy(side = side) }
        }
    }

    fun setVerticalPosition(position: Float) {
        viewModelScope.launch {
            preferencesRepository.updatePanelSettings { it.copy(verticalPosition = position) }
        }
    }

    fun setHandleHeightDp(heightDp: Int) {
        viewModelScope.launch {
            preferencesRepository.updatePanelSettings { it.copy(handleHeightDp = heightDp) }
        }
    }

    fun setHandleWidthDp(widthDp: Int) {
        viewModelScope.launch {
            preferencesRepository.updatePanelSettings { it.copy(handleWidthDp = widthDp) }
        }
    }

    fun setHandleAlpha(alpha: Float) {
        viewModelScope.launch {
            preferencesRepository.updatePanelSettings { it.copy(handleAlpha = alpha) }
        }
    }

    fun resetFloatingWindow() {
        viewModelScope.launch {
            preferencesRepository.resetFloatingWindowBounds()
            _statusMessage.value = "Posisi dan ukuran jendela mengambang direset ke bawaan."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
