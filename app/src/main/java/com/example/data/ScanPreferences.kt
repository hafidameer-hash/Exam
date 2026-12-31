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

    val floatingWindowFlow: Flow<FloatingWindowState> = context.scanDataStore.data.map { prefs ->
        FloatingWindowState(
            xPx = prefs[Keys.WIN_X_PX] ?: -1,
            yPx = prefs[Keys.WIN_Y_PX] ?: -1,
            widthDp = (prefs[Keys.WIN_WIDTH_DP] ?: 330).coerceIn(240, 560),
            heightDp = (prefs[Keys.WIN_HEIGHT_DP] ?: 410).coerceIn(240, 720),
            alpha = (prefs[Keys.WIN_ALPHA] ?: 0.96f).coerceIn(0.30f, 1.0f),
        )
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
