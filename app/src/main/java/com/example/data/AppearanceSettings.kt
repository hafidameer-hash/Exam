package com.example.data

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

enum class ThemeSurfaceStyle(
    val displayName: String,
    val isLight: Boolean,
    val voidHex: Int,
    val bgHex: Int,
    val surfaceHex: Int,
    val surfaceElevatedHex: Int,
    val surfaceHighHex: Int,
    val borderHex: Int,
    val textPrimaryHex: Int,
    val textSecondaryHex: Int,
) {
    CREAM(
        displayName = "Putih Krem",
        isLight = true,
        voidHex = 0xFFEFE9E0.toInt(),
        bgHex = 0xFFFAF7F2.toInt(),
        surfaceHex = 0xFFFFFFFF.toInt(),
        surfaceElevatedHex = 0xFFF4EEE6.toInt(),
        surfaceHighHex = 0xFFEAE0D3.toInt(),
        borderHex = 0xFFDED1C1.toInt(),
        textPrimaryHex = 0xFF2C1D14.toInt(),
        textSecondaryHex = 0xFF6E5A4C.toInt(),
    ),
    MOCHA(
        displayName = "Cokelat Tua",
        isLight = false,
        voidHex = 0xFF120C08.toInt(),
        bgHex = 0xFF1B130E.toInt(),
        surfaceHex = 0xFF241A13.toInt(),
        surfaceElevatedHex = 0xFF2F2219.toInt(),
        surfaceHighHex = 0xFF3B2C20.toInt(),
        borderHex = 0xFF513E2F.toInt(),
        textPrimaryHex = 0xFFF7F1EA.toInt(),
        textSecondaryHex = 0xFFC4B2A2.toInt(),
    ),
    LIGHT(
        displayName = "Putih Polos",
        isLight = true,
        voidHex = 0xFFE2E8F0.toInt(),
        bgHex = 0xFFF6F7F9.toInt(),
        surfaceHex = 0xFFFFFFFF.toInt(),
        surfaceElevatedHex = 0xFFF0F2F5.toInt(),
        surfaceHighHex = 0xFFE5E7EB.toInt(),
        borderHex = 0xFFD1D5DB.toInt(),
        textPrimaryHex = 0xFF1F2937.toInt(),
        textSecondaryHex = 0xFF5B6472.toInt(),
    ),
    OBSIDIAN(
        displayName = "Obsidian",
        isLight = false,
        voidHex = 0xFF070B14.toInt(),
        bgHex = 0xFF0B1120.toInt(),
        surfaceHex = 0xFF101829.toInt(),
        surfaceElevatedHex = 0xFF162036.toInt(),
        surfaceHighHex = 0xFF1E2B46.toInt(),
        borderHex = 0xFF263554.toInt(),
        textPrimaryHex = 0xFFF1F5F9.toInt(),
        textSecondaryHex = 0xFF94A3B8.toInt(),
    ),
    AMOLED(
        displayName = "AMOLED",
        isLight = false,
        voidHex = 0xFF000000.toInt(),
        bgHex = 0xFF000000.toInt(),
        surfaceHex = 0xFF0A0A0D.toInt(),
        surfaceElevatedHex = 0xFF131318.toInt(),
        surfaceHighHex = 0xFF1D1D24.toInt(),
        borderHex = 0xFF2B2B36.toInt(),
        textPrimaryHex = 0xFFF8FAFC.toInt(),
        textSecondaryHex = 0xFF9CA3AF.toInt(),
    ),
    GRAPHITE(
        displayName = "Grafit",
        isLight = false,
        voidHex = 0xFF0D0E10.toInt(),
        bgHex = 0xFF131518.toInt(),
        surfaceHex = 0xFF1B1E23.toInt(),
        surfaceElevatedHex = 0xFF23272E.toInt(),
        surfaceHighHex = 0xFF2C313A.toInt(),
        borderHex = 0xFF3A404C.toInt(),
        textPrimaryHex = 0xFFF3F4F6.toInt(),
        textSecondaryHex = 0xFFA1A7B3.toInt(),
    ),
    FOREST(
        displayName = "Rimba",
        isLight = false,
        voidHex = 0xFF040D0A.toInt(),
        bgHex = 0xFF071410.toInt(),
        surfaceHex = 0xFF0D1E19.toInt(),
        surfaceElevatedHex = 0xFF132922.toInt(),
        surfaceHighHex = 0xFF1B362D.toInt(),
        borderHex = 0xFF254A3E.toInt(),
        textPrimaryHex = 0xFFECFDF5.toInt(),
        textSecondaryHex = 0xFF8CB4A7.toInt(),
    ),
}

enum class AccentPalette(
    val displayName: String,
    val primaryArgb: Int,
    val secondaryArgb: Int,
    val tertiaryArgb: Int,
) {
    ESPRESSO("Espresso", 0xFF6F4E37.toInt(), 0xFF9C6644.toInt(), 0xFFB08968.toInt()),
    CARAMEL("Karamel", 0xFF8C5835.toInt(), 0xFF5D6F4B.toInt(), 0xFFB67C4D.toInt()),
    CYAN("Cyan", 0xFF0E7490.toInt(), 0xFF0F766E.toInt(), 0xFF6D28D9.toInt()),
    EMERALD("Zamrud", 0xFF15803D.toInt(), 0xFF0E7490.toInt(), 0xFFB45309.toInt()),
    VIOLET("Ungu", 0xFF6D28D9.toInt(), 0xFF0284C7.toInt(), 0xFFBE185D.toInt()),
    ROSE("Coral", 0xFFBE123C.toInt(), 0xFFB45309.toInt(), 0xFF7E22CE.toInt()),
    AMBER("Amber", 0xFFB45309.toInt(), 0xFF15803D.toInt(), 0xFFBE123C.toInt()),
    BLUE("Safir", 0xFF1D4ED8.toInt(), 0xFF0F766E.toInt(), 0xFF6D28D9.toInt()),
}

enum class HandleStyle(val displayName: String) {
    PILL("Kapsul"),
    FLAT("Garis"),
    GLOW("Cahaya"),
}

data class AppearanceSettings(
    val surfaceStyle: ThemeSurfaceStyle = ThemeSurfaceStyle.CREAM,
    val accentPalette: AccentPalette = AccentPalette.ESPRESSO,
    /** Non-zero ARGB overrides accentPalette.primaryArgb when user picks a custom color. */
    val customAccentArgb: Int = 0,
    /** Non-zero ARGB overrides edge handle color independently of main accent. */
    val customHandleColorArgb: Int = 0,
    val handleStyle: HandleStyle = HandleStyle.PILL,
    /** Corner radius base in dp (8..32) applied across app cards and overlays. */
    val cornerRadiusDp: Int = 20,
    /** Opacity of Control Center panel card (0.45f..1.0f). */
    val panelOpacity: Float = 0.96f,
    /** Opacity of dark backdrop scrim outside the scan crop zone (0.25f..0.85f). */
    val scanDimOpacity: Float = 0.56f,
    /** Border stroke width of scan crop box in dp (1.0f..4.5f). */
    val scanStrokeWidthDp: Float = 2.2f,
    /** Show 3x3 rule-of-thirds grid while dragging crop zone. */
    val scanShowGrid: Boolean = true,
    /** Show live width × height px badge on crop zone. */
    val scanShowDimensions: Boolean = true,
) {
    val resolvedPrimaryArgb: Int
        get() = if (customAccentArgb != 0) (customAccentArgb or 0xFF000000.toInt()) else accentPalette.primaryArgb

    val resolvedSecondaryArgb: Int
        get() = accentPalette.secondaryArgb

    val resolvedTertiaryArgb: Int
        get() = accentPalette.tertiaryArgb

    val resolvedHandleArgb: Int
        get() = if (customHandleColorArgb != 0) {
            customHandleColorArgb or 0xFF000000.toInt()
        } else {
            resolvedPrimaryArgb
        }

    val resolvedOnPrimaryArgb: Int
        get() = readableTextOn(resolvedPrimaryArgb)

    val resolvedOnSecondaryArgb: Int
        get() = readableTextOn(resolvedSecondaryArgb)

    val resolvedOnTertiaryArgb: Int
        get() = readableTextOn(resolvedTertiaryArgb)

    val primaryColor: Color get() = Color(resolvedPrimaryArgb)
    val secondaryColor: Color get() = Color(resolvedSecondaryArgb)
    val tertiaryColor: Color get() = Color(resolvedTertiaryArgb)
    val handleColor: Color get() = Color(resolvedHandleArgb)

    companion object {
        fun readableTextOn(bgArgb: Int): Int {
            val r = AndroidColor.red(bgArgb) / 255.0
            val g = AndroidColor.green(bgArgb) / 255.0
            val b = AndroidColor.blue(bgArgb) / 255.0
            val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
            return if (luminance > 0.56) 0xFF231710.toInt() else 0xFFFAF7F2.toInt()
        }

        fun mixColors(baseArgb: Int, overlayArgb: Int, ratio: Float): Int {
            val t = ratio.coerceIn(0f, 1f)
            val inv = 1f - t
            val r = (AndroidColor.red(baseArgb) * inv + AndroidColor.red(overlayArgb) * t).roundToInt()
            val g = (AndroidColor.green(baseArgb) * inv + AndroidColor.green(overlayArgb) * t).roundToInt()
            val b = (AndroidColor.blue(baseArgb) * inv + AndroidColor.blue(overlayArgb) * t).roundToInt()
            return AndroidColor.rgb(r, g, b)
        }

        fun withAlpha(argb: Int, alphaFraction: Float): Int {
            val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
            return AndroidColor.argb(a, AndroidColor.red(argb), AndroidColor.green(argb), AndroidColor.blue(argb))
        }

        fun toHexString(argb: Int): String =
            String.format("#%06X", argb and 0xFFFFFF)

        fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int =
            AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))

        fun argbToHsv(argb: Int): FloatArray {
            val hsv = FloatArray(3)
            AndroidColor.colorToHSV(argb, hsv)
            return hsv
        }
    }
}
