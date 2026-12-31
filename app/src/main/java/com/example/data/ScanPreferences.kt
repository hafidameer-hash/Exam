package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.scanDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "scanmelayang_prefs",
)

enum class EdgeSide { LEFT, RIGHT }

data class PanelSettings(
    val handleVisible: Boolean = true,
    val side: EdgeSide = EdgeSide.RIGHT,
    /** Normalized vertical center from 0.12f (top) to 0.88f (bottom). */
    val verticalPosition: Float = 0.48f,
    /** Handle height in dp (64..220). */
    val handleHeightDp: Int = 128,
    /** Handle thickness/width in dp (6..20). */
    val handleWidthDp: Int = 10,
    /** Handle opacity (0.20f..1.0f). */
    val handleAlpha: Float = 0.78f,
)

data class FloatingWindowState(
    val xPx: Int = -1,
    val yPx: Int = -1,
    val widthDp: Int = 330,
    val heightDp: Int = 410,
    val alpha: Float = 0.96f,
)

class ScanPreferencesRepository(private val context: Context) {
    private object Keys {
        val HANDLE_VISIBLE = booleanPreferencesKey("handle_visible")
        val EDGE_SIDE = stringPreferencesKey("edge_side")
        val VERTICAL_POS = floatPreferencesKey("vertical_pos")
        val HANDLE_HEIGHT_DP = intPreferencesKey("handle_height_dp")
        val HANDLE_WIDTH_DP = intPreferencesKey("handle_width_dp")
        val HANDLE_ALPHA = floatPreferencesKey("handle_alpha")

        val WIN_X_PX = intPreferencesKey("win_x_px")
        val WIN_Y_PX = intPreferencesKey("win_y_px")
        val WIN_WIDTH_DP = intPreferencesKey("win_width_dp")
        val WIN_HEIGHT_DP = intPreferencesKey("win_height_dp")
        val WIN_ALPHA = floatPreferencesKey("win_alpha")

        val APP_SURFACE_STYLE = stringPreferencesKey("app_surface_style")
        val APP_ACCENT_PALETTE = stringPreferencesKey("app_accent_palette")
        val APP_CUSTOM_ACCENT = intPreferencesKey("app_custom_accent")
        val APP_CUSTOM_HANDLE_COLOR = intPreferencesKey("app_custom_handle_color")
        val APP_HANDLE_STYLE = stringPreferencesKey("app_handle_style")
        val APP_CORNER_RADIUS_DP = intPreferencesKey("app_corner_radius_dp")
        val APP_PANEL_OPACITY = floatPreferencesKey("app_panel_opacity")
        val APP_SCAN_DIM_OPACITY = floatPreferencesKey("app_scan_dim_opacity")
        val APP_SCAN_STROKE_DP = floatPreferencesKey("app_scan_stroke_dp")
        val APP_SCAN_SHOW_GRID = booleanPreferencesKey("app_scan_show_grid")
        val APP_SCAN_SHOW_DIMS = booleanPreferencesKey("app_scan_show_dims")

        val CUSTOM_AI_PROVIDERS_JSON = stringPreferencesKey("custom_ai_providers_json")
        val PANEL_AI_PROVIDER_IDS_JSON = stringPreferencesKey("panel_ai_provider_ids_json")
        val GAME_HIGH_SCORES_JSON = stringPreferencesKey("game_high_scores_json")
        val PREFER_FALLBACK_MODE = booleanPreferencesKey("prefer_fallback_mode")
    }

    val panelSettingsFlow: Flow<PanelSettings> = context.scanDataStore.data.map { prefs ->
        val sideName = prefs[Keys.EDGE_SIDE] ?: EdgeSide.RIGHT.name
        val side = runCatching { EdgeSide.valueOf(sideName) }.getOrDefault(EdgeSide.RIGHT)
        PanelSettings(
            handleVisible = prefs[Keys.HANDLE_VISIBLE] ?: true,
            side = side,
            verticalPosition = (prefs[Keys.VERTICAL_POS] ?: 0.48f).coerceIn(0.12f, 0.88f),
            handleHeightDp = (prefs[Keys.HANDLE_HEIGHT_DP] ?: 128).coerceIn(64, 220),
            handleWidthDp = (prefs[Keys.HANDLE_WIDTH_DP] ?: 10).coerceIn(6, 20),
            handleAlpha = (prefs[Keys.HANDLE_ALPHA] ?: 0.78f).coerceIn(0.20f, 1.0f),
        )
    }

    val appearanceSettingsFlow: Flow<AppearanceSettings> = context.scanDataStore.data.map { prefs ->
        readAppearance(prefs)
    }

    val floatingWindowFlow: Flow<FloatingWindowState> = context.scanDataStore.data.map { prefs ->
        FloatingWindowState(
            xPx = prefs[Keys.WIN_X_PX] ?: -1,
            yPx = prefs[Keys.WIN_Y_PX] ?: -1,
            widthDp = (prefs[Keys.WIN_WIDTH_DP] ?: 330).coerceIn(240, 560),
            heightDp = (prefs[Keys.WIN_HEIGHT_DP] ?: 410).coerceIn(240, 720),
            alpha = (prefs[Keys.WIN_ALPHA] ?: 0.96f).coerceIn(0.30f, 1.0f),
        )
    }

    val aiProvidersFlow: Flow<List<AiProvider>> = context.scanDataStore.data.map { prefs ->
        val custom = AiProviderSerializer.decodeCustomProviders(prefs[Keys.CUSTOM_AI_PROVIDERS_JSON])
        val panelIds = AiProviderSerializer.decodeIdList(prefs[Keys.PANEL_AI_PROVIDER_IDS_JSON])
            ?: AiProviderCatalog.defaultPanelIds
        AiProviderCatalog.mergeProviders(custom, panelIds)
    }

    val gameHighScoresFlow: Flow<Map<String, Int>> = context.scanDataStore.data.map { prefs ->
        com.example.games.GameScoreHelper.decode(prefs[Keys.GAME_HIGH_SCORES_JSON])
    }

    val preferFallbackModeFlow: Flow<Boolean> = context.scanDataStore.data.map { prefs ->
        prefs[Keys.PREFER_FALLBACK_MODE] ?: false
    }

    suspend fun setPreferFallbackMode(enabled: Boolean) {
        context.scanDataStore.edit { prefs ->
            prefs[Keys.PREFER_FALLBACK_MODE] = enabled
        }
    }

    suspend fun saveGameHighScore(gameId: String, score: Int, higherIsBetter: Boolean) {
        context.scanDataStore.edit { prefs ->
            val current = com.example.games.GameScoreHelper.decode(prefs[Keys.GAME_HIGH_SCORES_JSON]).toMutableMap()
            if (com.example.games.GameScoreHelper.isBetterScore(score, current[gameId], higherIsBetter)) {
                current[gameId] = score
                prefs[Keys.GAME_HIGH_SCORES_JSON] = com.example.games.GameScoreHelper.encode(current)
            }
        }
    }

    suspend fun saveCustomProvider(provider: AiProvider) {
        context.scanDataStore.edit { prefs ->
            val current = AiProviderSerializer
                .decodeCustomProviders(prefs[Keys.CUSTOM_AI_PROVIDERS_JSON])
                .toMutableList()
            val clean = provider.copy(isBuiltIn = false)
            val existingIdx = current.indexOfFirst { it.id == clean.id }
            if (existingIdx >= 0) {
                current[existingIdx] = clean
            } else {
                current.add(0, clean)
            }
            prefs[Keys.CUSTOM_AI_PROVIDERS_JSON] = AiProviderSerializer.encodeCustomProviders(current)

            val panelIds = (AiProviderSerializer.decodeIdList(prefs[Keys.PANEL_AI_PROVIDER_IDS_JSON])
                ?: AiProviderCatalog.defaultPanelIds).toMutableList()
            if (clean.enabledInPanel && clean.id !in panelIds) {
                panelIds.add(clean.id)
            } else if (!clean.enabledInPanel) {
                panelIds.removeAll { it == clean.id }
            }
            prefs[Keys.PANEL_AI_PROVIDER_IDS_JSON] = AiProviderSerializer.encodeIdList(panelIds)
        }
    }

    suspend fun deleteCustomProvider(providerId: String) {
        context.scanDataStore.edit { prefs ->
            val current = AiProviderSerializer
                .decodeCustomProviders(prefs[Keys.CUSTOM_AI_PROVIDERS_JSON])
                .filterNot { it.id == providerId }
            prefs[Keys.CUSTOM_AI_PROVIDERS_JSON] = AiProviderSerializer.encodeCustomProviders(current)

            val panelIds = (AiProviderSerializer.decodeIdList(prefs[Keys.PANEL_AI_PROVIDER_IDS_JSON])
                ?: AiProviderCatalog.defaultPanelIds).filterNot { it == providerId }
            prefs[Keys.PANEL_AI_PROVIDER_IDS_JSON] = AiProviderSerializer.encodeIdList(panelIds)
        }
    }

    suspend fun setProviderEnabledInPanel(providerId: String, enabled: Boolean) {
        context.scanDataStore.edit { prefs ->
            val panelIds = (AiProviderSerializer.decodeIdList(prefs[Keys.PANEL_AI_PROVIDER_IDS_JSON])
                ?: AiProviderCatalog.defaultPanelIds).toMutableList()
            if (enabled) {
                if (providerId !in panelIds) panelIds.add(providerId)
            } else {
                panelIds.removeAll { it == providerId }
            }
            prefs[Keys.PANEL_AI_PROVIDER_IDS_JSON] = AiProviderSerializer.encodeIdList(panelIds)
        }
    }

    private fun readAppearance(prefs: Preferences): AppearanceSettings {
        val surface = runCatching {
            ThemeSurfaceStyle.valueOf(prefs[Keys.APP_SURFACE_STYLE] ?: ThemeSurfaceStyle.CREAM.name)
        }.getOrDefault(ThemeSurfaceStyle.CREAM)
        val palette = runCatching {
            AccentPalette.valueOf(prefs[Keys.APP_ACCENT_PALETTE] ?: AccentPalette.ESPRESSO.name)
        }.getOrDefault(AccentPalette.ESPRESSO)
        val handleStyle = runCatching {
            HandleStyle.valueOf(prefs[Keys.APP_HANDLE_STYLE] ?: HandleStyle.PILL.name)
        }.getOrDefault(HandleStyle.PILL)
        return AppearanceSettings(
            surfaceStyle = surface,
            accentPalette = palette,
            customAccentArgb = prefs[Keys.APP_CUSTOM_ACCENT] ?: 0,
            customHandleColorArgb = prefs[Keys.APP_CUSTOM_HANDLE_COLOR] ?: 0,
            handleStyle = handleStyle,
            cornerRadiusDp = (prefs[Keys.APP_CORNER_RADIUS_DP] ?: 20).coerceIn(8, 32),
            panelOpacity = (prefs[Keys.APP_PANEL_OPACITY] ?: 0.96f).coerceIn(0.45f, 1.0f),
            scanDimOpacity = (prefs[Keys.APP_SCAN_DIM_OPACITY] ?: 0.56f).coerceIn(0.25f, 0.85f),
            scanStrokeWidthDp = (prefs[Keys.APP_SCAN_STROKE_DP] ?: 2.2f).coerceIn(1.0f, 4.5f),
            scanShowGrid = prefs[Keys.APP_SCAN_SHOW_GRID] ?: true,
            scanShowDimensions = prefs[Keys.APP_SCAN_SHOW_DIMS] ?: true,
        )
    }

    suspend fun updateAppearanceSettings(transform: (AppearanceSettings) -> AppearanceSettings) {
        context.scanDataStore.edit { prefs ->
            val updated = transform(readAppearance(prefs))
            prefs[Keys.APP_SURFACE_STYLE] = updated.surfaceStyle.name
            prefs[Keys.APP_ACCENT_PALETTE] = updated.accentPalette.name
            prefs[Keys.APP_CUSTOM_ACCENT] = updated.customAccentArgb
            prefs[Keys.APP_CUSTOM_HANDLE_COLOR] = updated.customHandleColorArgb
            prefs[Keys.APP_HANDLE_STYLE] = updated.handleStyle.name
            prefs[Keys.APP_CORNER_RADIUS_DP] = updated.cornerRadiusDp.coerceIn(8, 32)
            prefs[Keys.APP_PANEL_OPACITY] = updated.panelOpacity.coerceIn(0.45f, 1.0f)
            prefs[Keys.APP_SCAN_DIM_OPACITY] = updated.scanDimOpacity.coerceIn(0.25f, 0.85f)
            prefs[Keys.APP_SCAN_STROKE_DP] = updated.scanStrokeWidthDp.coerceIn(1.0f, 4.5f)
            prefs[Keys.APP_SCAN_SHOW_GRID] = updated.scanShowGrid
            prefs[Keys.APP_SCAN_SHOW_DIMS] = updated.scanShowDimensions
        }
    }

    suspend fun resetAppearanceSettings() {
        updateAppearanceSettings { AppearanceSettings() }
    }

    suspend fun updatePanelSettings(transform: (PanelSettings) -> PanelSettings) {
        context.scanDataStore.edit { prefs ->
            val currentSide = runCatching {
                EdgeSide.valueOf(prefs[Keys.EDGE_SIDE] ?: EdgeSide.RIGHT.name)
            }.getOrDefault(EdgeSide.RIGHT)
            val current = PanelSettings(
                handleVisible = prefs[Keys.HANDLE_VISIBLE] ?: true,
                side = currentSide,
                verticalPosition = prefs[Keys.VERTICAL_POS] ?: 0.48f,
                handleHeightDp = prefs[Keys.HANDLE_HEIGHT_DP] ?: 128,
                handleWidthDp = prefs[Keys.HANDLE_WIDTH_DP] ?: 10,
                handleAlpha = prefs[Keys.HANDLE_ALPHA] ?: 0.78f,
            )
            val updated = transform(current)
            prefs[Keys.HANDLE_VISIBLE] = updated.handleVisible
            prefs[Keys.EDGE_SIDE] = updated.side.name
            prefs[Keys.VERTICAL_POS] = updated.verticalPosition.coerceIn(0.12f, 0.88f)
            prefs[Keys.HANDLE_HEIGHT_DP] = updated.handleHeightDp.coerceIn(64, 220)
            prefs[Keys.HANDLE_WIDTH_DP] = updated.handleWidthDp.coerceIn(6, 20)
            prefs[Keys.HANDLE_ALPHA] = updated.handleAlpha.coerceIn(0.20f, 1.0f)
        }
    }

    suspend fun saveFloatingWindowBounds(xPx: Int, yPx: Int, widthDp: Int, heightDp: Int) {
        context.scanDataStore.edit { prefs ->
            prefs[Keys.WIN_X_PX] = xPx
            prefs[Keys.WIN_Y_PX] = yPx
            prefs[Keys.WIN_WIDTH_DP] = widthDp.coerceIn(240, 560)
            prefs[Keys.WIN_HEIGHT_DP] = heightDp.coerceIn(240, 720)
        }
    }

    suspend fun saveFloatingWindowAlpha(alpha: Float) {
        context.scanDataStore.edit { prefs ->
            prefs[Keys.WIN_ALPHA] = alpha.coerceIn(0.30f, 1.0f)
        }
    }

    suspend fun resetFloatingWindowBounds() {
        context.scanDataStore.edit { prefs ->
            prefs[Keys.WIN_X_PX] = -1
            prefs[Keys.WIN_Y_PX] = -1
            prefs[Keys.WIN_WIDTH_DP] = 330
            prefs[Keys.WIN_HEIGHT_DP] = 410
            prefs[Keys.WIN_ALPHA] = 0.96f
        }
    }
}
