package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppearanceSettings

@Composable
fun ScanMelayangTheme(
    appearance: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(
        appearance.surfaceStyle,
        appearance.accentPalette,
        appearance.customAccentArgb,
    ) {
        val s = appearance.surfaceStyle
        val primaryArgb = appearance.resolvedPrimaryArgb
        val secondaryArgb = appearance.resolvedSecondaryArgb
        val tertiaryArgb = appearance.resolvedTertiaryArgb
        val containerBlend = if (s.isLight) 0.13f else 0.24f
        val primaryContainer = Color(AppearanceSettings.mixColors(s.surfaceHex, primaryArgb, containerBlend))
        val secondaryContainer = Color(AppearanceSettings.mixColors(s.surfaceHex, secondaryArgb, containerBlend))
        val tertiaryContainer = Color(AppearanceSettings.mixColors(s.surfaceHex, tertiaryArgb, containerBlend))
        val primaryOnContainer = if (s.isLight) Color(AppearanceSettings.mixColors(primaryArgb, 0xFF1F130C.toInt(), 0.35f)) else Color(AppearanceSettings.mixColors(primaryArgb, 0xFFFFFFFF.toInt(), 0.65f))
        val secondaryOnContainer = if (s.isLight) Color(AppearanceSettings.mixColors(secondaryArgb, 0xFF1F130C.toInt(), 0.35f)) else Color(AppearanceSettings.mixColors(secondaryArgb, 0xFFFFFFFF.toInt(), 0.65f))
        val tertiaryOnContainer = if (s.isLight) Color(AppearanceSettings.mixColors(tertiaryArgb, 0xFF1F130C.toInt(), 0.35f)) else Color(AppearanceSettings.mixColors(tertiaryArgb, 0xFFFFFFFF.toInt(), 0.65f))

        if (s.isLight) {
            lightColorScheme(
                primary = Color(primaryArgb),
                onPrimary = Color(appearance.resolvedOnPrimaryArgb),
                primaryContainer = primaryContainer,
                onPrimaryContainer = primaryOnContainer,
                secondary = Color(secondaryArgb),
                onSecondary = Color(appearance.resolvedOnSecondaryArgb),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = secondaryOnContainer,
                tertiary = Color(tertiaryArgb),
                onTertiary = Color(appearance.resolvedOnTertiaryArgb),
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = tertiaryOnContainer,
                background = Color(s.bgHex),
                onBackground = Color(s.textPrimaryHex),
                surface = Color(s.surfaceHex),
                onSurface = Color(s.textPrimaryHex),
                surfaceVariant = Color(s.surfaceElevatedHex),
                onSurfaceVariant = Color(s.textSecondaryHex),
                surfaceContainerLowest = Color(s.voidHex),
                surfaceContainerLow = Color(s.bgHex),
                surfaceContainer = Color(s.surfaceHex),
                surfaceContainerHigh = Color(s.surfaceElevatedHex),
                surfaceContainerHighest = Color(s.surfaceHighHex),
                outline = Color(s.borderHex),
                outlineVariant = Color(s.borderHex).copy(alpha = 0.6f),
                error = Color(0xFFB42318),
                onError = Color.White,
                errorContainer = Color(0xFFFEECE9),
                onErrorContainer = Color(0xFF7A1C15),
            )
        } else {
            darkColorScheme(
                primary = Color(primaryArgb),
                onPrimary = Color(appearance.resolvedOnPrimaryArgb),
                primaryContainer = primaryContainer,
                onPrimaryContainer = primaryOnContainer,
                secondary = Color(secondaryArgb),
                onSecondary = Color(appearance.resolvedOnSecondaryArgb),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = secondaryOnContainer,
                tertiary = Color(tertiaryArgb),
                onTertiary = Color(appearance.resolvedOnTertiaryArgb),
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = tertiaryOnContainer,
                background = Color(s.bgHex),
                onBackground = Color(s.textPrimaryHex),
                surface = Color(s.surfaceHex),
                onSurface = Color(s.textPrimaryHex),
                surfaceVariant = Color(s.surfaceElevatedHex),
                onSurfaceVariant = Color(s.textSecondaryHex),
                surfaceContainerLowest = Color(s.voidHex),
                surfaceContainerLow = Color(s.bgHex),
                surfaceContainer = Color(s.surfaceHex),
                surfaceContainerHigh = Color(s.surfaceElevatedHex),
                surfaceContainerHighest = Color(s.surfaceHighHex),
                outline = Color(s.borderHex),
                outlineVariant = Color(s.borderHex).copy(alpha = 0.55f),
                error = CoralError,
                onError = CoralOnError,
                errorContainer = CoralContainer,
                onErrorContainer = CoralOnContainer,
            )
        }
    }

    val shapes = remember(appearance.cornerRadiusDp) {
        val base = appearance.cornerRadiusDp.toFloat()
        Shapes(
            small = RoundedCornerShape((base * 0.6f).coerceIn(4f, 20f).dp),
            medium = RoundedCornerShape((base * 0.9f).coerceIn(6f, 28f).dp),
            large = RoundedCornerShape(base.dp),
            extraLarge = RoundedCornerShape((base * 1.2f).coerceIn(10f, 36f).dp),
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            val isLight = appearance.surfaceStyle.isLight
            insetsController.isAppearanceLightStatusBars = isLight
            insetsController.isAppearanceLightNavigationBars = isLight
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = shapes,
        content = content,
    )
}
