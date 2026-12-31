package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccentPalette
import com.example.data.AccessibilityFallbackState
import com.example.data.AccessibilityHelper
import com.example.data.AccessibilityStatusResolver
import com.example.data.AppearanceSettings
import com.example.data.EdgeSide
import com.example.data.HandleStyle
import com.example.data.PanelSettings
import com.example.data.ScanPreferencesRepository
import com.example.data.ThemeSurfaceStyle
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

    private val preferFallbackMode: StateFlow<Boolean> = preferencesRepository.preferFallbackModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val fallbackState: StateFlow<AccessibilityFallbackState> = combine(
        ServiceStateBus.isConnected,
        _settingsEnabledInSystem,
        preferFallbackMode,
        ServiceStateBus.lastActionFailure,
    ) { connected, enabledInSettings, preferFallback, lastFailure ->
        AccessibilityStatusResolver.resolve(
            isConnected = connected,
            isEnabledInSettings = enabledInSettings,
            preferFallbackMode = preferFallback,
            lastActionFailure = lastFailure,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AccessibilityStatusResolver.resolve(
            isConnected = ServiceStateBus.isConnected.value,
            isEnabledInSettings = _settingsEnabledInSystem.value,
            preferFallbackMode = false,
            lastActionFailure = ServiceStateBus.lastActionFailure.value,
        ),
    )

    val isServiceActive: StateFlow<Boolean> = combine(
        ServiceStateBus.isConnected,
        _settingsEnabledInSystem,
    ) { connected, _ ->
        connected
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val panelSettings: StateFlow<PanelSettings> = preferencesRepository.panelSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PanelSettings())

    val appearanceSettings: StateFlow<AppearanceSettings> = preferencesRepository.appearanceSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppearanceSettings())

    val gameHighScores: StateFlow<Map<String, Int>> = preferencesRepository.gameHighScoresFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun refreshAccessibilityStatus() {
        _settingsEnabledInSystem.value =
            AccessibilityHelper.isServiceEnabled(getApplication<Application>().applicationContext)
    }

    fun setPreferFallbackMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPreferFallbackMode(enabled)
        }
    }

    fun clearLastActionFailure() {
        ServiceStateBus.clearActionFailure()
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

    fun setSurfaceStyle(style: ThemeSurfaceStyle) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(surfaceStyle = style) }
        }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings {
                it.copy(accentPalette = palette, customAccentArgb = 0)
            }
        }
    }

    fun setCustomAccentArgb(argb: Int) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(customAccentArgb = argb) }
        }
    }

    fun setCustomHandleColorArgb(argb: Int) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(customHandleColorArgb = argb) }
        }
    }

    fun setHandleStyle(style: HandleStyle) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(handleStyle = style) }
        }
    }

    fun setCornerRadiusDp(radiusDp: Int) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(cornerRadiusDp = radiusDp) }
        }
    }

    fun setPanelOpacity(opacity: Float) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(panelOpacity = opacity) }
        }
    }

    fun setScanDimOpacity(opacity: Float) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(scanDimOpacity = opacity) }
        }
    }

    fun setScanStrokeWidthDp(widthDp: Float) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(scanStrokeWidthDp = widthDp) }
        }
    }

    fun setScanShowGrid(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(scanShowGrid = show) }
        }
    }

    fun setScanShowDimensions(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceSettings { it.copy(scanShowDimensions = show) }
        }
    }

    fun resetAppearance() {
        viewModelScope.launch {
            preferencesRepository.resetAppearanceSettings()
            _statusMessage.value = "Tema warna dan tampilan dikembalikan ke bawaan."
        }
    }

    fun resetFloatingWindow() {
        viewModelScope.launch {
            preferencesRepository.resetFloatingWindowBounds()
            _statusMessage.value = "Posisi dan ukuran jendela mengambang direset ke bawaan."
        }
    }

    fun saveGameHighScore(gameId: String, score: Int, higherIsBetter: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveGameHighScore(gameId, score, higherIsBetter)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
