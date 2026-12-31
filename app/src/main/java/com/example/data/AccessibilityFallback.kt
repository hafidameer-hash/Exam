package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Klasifikasi status izin Layanan Aksesibilitas Hafid agar aplikasi
 * dapat memilih jalur cadangan (fallback) yang tepat.
 */
enum class AccessibilityMode(
    val badgeLabel: String,
    val title: String,
    val isOverlayReady: Boolean,
) {
    ACTIVE(
        badgeLabel = "OVERLAY SIAP",
        title = "Layanan Aksesibilitas Aktif",
        isOverlayReady = true,
    ),
    ENABLED_NOT_BOUND(
        badgeLabel = "DIBATASI SISTEM",
        title = "Aksesibilitas Belum Terhubung",
        isOverlayReady = false,
    ),
    USER_DECLINED(
        badgeLabel = "MODE FALLBACK",
        title = "Berjalan di Mode Cadangan",
        isOverlayReady = false,
    ),
    RESTRICTED_OR_DISABLED(
        badgeLabel = "BELUM AKTIF",
        title = "Aksesibilitas Belum Aktif",
        isOverlayReady = false,
    ),
}

data class FallbackActionFailure(
    val actionName: String,
    val reason: String,
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class AccessibilityFallbackState(
    val mode: AccessibilityMode = AccessibilityMode.RESTRICTED_OR_DISABLED,
    val isConnected: Boolean = false,
    val isEnabledInSettings: Boolean = false,
    val preferFallbackMode: Boolean = false,
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val lastActionFailure: FallbackActionFailure? = null,
) {
    val canUseOverlay: Boolean get() = mode.isOverlayReady
    val supportsRestrictedSettingsUnlock: Boolean get() = sdkInt >= 33

    val summaryMessage: String
        get() = when (mode) {
            AccessibilityMode.ACTIVE ->
                "Panel tepi, scan layar langsung, dan jendela mengambang siap dipakai."
            AccessibilityMode.ENABLED_NOT_BOUND ->
                "Sakelar sudah aktif tetapi layanan tidak terhubung (sering terjadi karena pembatasan baterai/sistem). Semua fitur tetap bisa dipakai lewat Mode Cadangan."
            AccessibilityMode.USER_DECLINED ->
                "Anda memilih Mode Cadangan. Gunakan Scan Foto/Screenshot (OCR), Panel Dalam Aplikasi, dan Browser tanpa izin aksesibilitas."
            AccessibilityMode.RESTRICTED_OR_DISABLED ->
                if (supportsRestrictedSettingsUnlock) {
                    "Tanpa aksesibilitas (atau terkunci Setelan Terbatas Android 13+), Hafid otomatis memakai Mode Cadangan: Photo Picker OCR, Share ke Hafid, dan Browser."
                } else {
                    "Belum aktif? Tidak masalah — Hafid otomatis memakai Mode Cadangan: Photo Picker OCR, Share ke Hafid, dan Browser."
                }
        }
}

object AccessibilityStatusResolver {
    fun resolve(
        isConnected: Boolean,
        isEnabledInSettings: Boolean,
        preferFallbackMode: Boolean,
        sdkInt: Int = Build.VERSION.SDK_INT,
        lastActionFailure: FallbackActionFailure? = null,
    ): AccessibilityFallbackState {
        val mode = when {
            isConnected -> AccessibilityMode.ACTIVE
            isEnabledInSettings -> AccessibilityMode.ENABLED_NOT_BOUND
            preferFallbackMode -> AccessibilityMode.USER_DECLINED
            else -> AccessibilityMode.RESTRICTED_OR_DISABLED
        }
        return AccessibilityFallbackState(
            mode = mode,
            isConnected = isConnected,
            isEnabledInSettings = isEnabledInSettings,
            preferFallbackMode = preferFallbackMode,
            sdkInt = sdkInt,
            lastActionFailure = lastActionFailure,
        )
    }

    /**
     * Pesan ramah saat fallback otomatis dijalankan oleh suatu aksi (scan, AI, panel, atau game).
     */
    fun fallbackNoticeFor(feature: String, mode: AccessibilityMode): String = when (mode) {
        AccessibilityMode.ENABLED_NOT_BOUND ->
            "Layanan dibatasi sistem — $feature dialihkan ke mode cadangan."
        AccessibilityMode.USER_DECLINED ->
            "Mode cadangan aktif — $feature dibuka tanpa aksesibilitas."
        AccessibilityMode.RESTRICTED_OR_DISABLED ->
            "Aksesibilitas tidak aktif — $feature dialihkan ke mode cadangan."
        AccessibilityMode.ACTIVE ->
            "Overlay tidak tersedia saat ini — $feature dialihkan ke mode cadangan."
    }
}

/**
 * Peluncur Intent pengaturan sistem dengan rantai fallback bertingkat
 * agar tidak pernah crash pada ROM/OEM yang membatasi halaman tertentu.
 */
object SettingsFallbackNavigator {
    fun openAccessibilitySettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
        )
        return launchFirstAvailable(context, candidates)
    }

    fun openAppDetailsSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
            Intent(Settings.ACTION_SETTINGS),
        )
        return launchFirstAvailable(context, candidates)
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
            Intent(Settings.ACTION_SETTINGS),
        )
        return launchFirstAvailable(context, candidates)
    }

    private fun launchFirstAvailable(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
            }.isSuccess
            if (launched) return true
        }
        return false
    }
}
