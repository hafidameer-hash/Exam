package com.example.service

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Point
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import com.example.data.AppBridge
import com.example.data.AppearanceSettings
import com.example.MainActivity
import java.io.File
import java.io.FileOutputStream

object OverlayUiHelper {
    @Volatile var COLOR_VOID = "#EFE9E0".toColorInt()
    @Volatile var COLOR_SURFACE = "#F5FFFFFF".toColorInt()
    @Volatile var COLOR_SURFACE_SOLID = "#FFFFFF".toColorInt()
    @Volatile var COLOR_CARD = "#F4EEE6".toColorInt()
    @Volatile var COLOR_CARD_HIGH = "#EAE0D3".toColorInt()
    @Volatile var COLOR_BORDER = "#DED1C1".toColorInt()
    @Volatile var COLOR_CYAN = "#6F4E37".toColorInt()
    @Volatile var COLOR_MINT = "#9C6644".toColorInt()
    @Volatile var COLOR_VIOLET = "#B08968".toColorInt()
    @Volatile var COLOR_AMBER = "#B45309".toColorInt()
    @Volatile var COLOR_ERROR = "#B42318".toColorInt()
    @Volatile var COLOR_TEXT_PRIMARY = "#2C1D14".toColorInt()
    @Volatile var COLOR_TEXT_SECONDARY = "#6E5A4C".toColorInt()
    @Volatile var COLOR_DARK_TEXT = "#FAF7F2".toColorInt()
    @Volatile var COLOR_HANDLE = "#6F4E37".toColorInt()
    @Volatile var CURRENT_APPEARANCE = AppearanceSettings()

    fun applyAppearance(settings: AppearanceSettings) {
        CURRENT_APPEARANCE = settings
        val s = settings.surfaceStyle
        COLOR_VOID = s.voidHex
        COLOR_SURFACE_SOLID = s.surfaceHex
        COLOR_SURFACE = AppearanceSettings.withAlpha(s.surfaceHex, settings.panelOpacity)
        COLOR_CARD = s.surfaceElevatedHex
        COLOR_CARD_HIGH = s.surfaceHighHex
        COLOR_BORDER = s.borderHex
        COLOR_CYAN = settings.resolvedPrimaryArgb
        COLOR_MINT = settings.resolvedSecondaryArgb
        COLOR_VIOLET = settings.resolvedTertiaryArgb
        COLOR_HANDLE = settings.resolvedHandleArgb
        COLOR_TEXT_PRIMARY = s.textPrimaryHex
        COLOR_TEXT_SECONDARY = s.textSecondaryHex
        COLOR_DARK_TEXT = settings.resolvedOnPrimaryArgb
        COLOR_ERROR = if (s.isLight) "#B42318".toColorInt() else "#FB7185".toColorInt()
        COLOR_AMBER = if (s.isLight) "#B45309".toColorInt() else "#FBBF24".toColorInt()
    }

    private val cleanupHandler = Handler(Looper.getMainLooper())

    fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics,
        ).toInt()

    fun dpF(context: Context, value: Float): Float =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics,
        )

    fun screenSize(windowManager: WindowManager): Point {
        val bounds = windowManager.currentWindowMetrics.bounds
        return Point(bounds.width(), bounds.height())
    }

    fun roundedBox(
        fillColor: Int,
        cornerRadiusPx: Float,
        strokeColor: Int? = null,
        strokeWidthPx: Int = 0,
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(fillColor)
        cornerRadius = cornerRadiusPx
        if (strokeColor != null && strokeWidthPx > 0) {
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    fun roundedRadiiBox(
        fillColor: Int,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
        strokeColor: Int? = null,
        strokeWidthPx: Int = 0,
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(fillColor)
        cornerRadii = floatArrayOf(
            topLeft, topLeft,
            topRight, topRight,
            bottomRight, bottomRight,
            bottomLeft, bottomLeft,
        )
        if (strokeColor != null && strokeWidthPx > 0) {
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    fun copyToClipboard(context: Context, text: String, showToast: Boolean = true) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Hafid", text))
        if (showToast) {
            Toast.makeText(context, "Teks disalin ke clipboard", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Bagikan teks hasil scan").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
            .onFailure {
                Toast.makeText(context, "Tidak ada aplikasi berbagi tersedia", Toast.LENGTH_SHORT).show()
            }
    }

    fun openUrlInBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                Toast.makeText(context, "Tidak ada browser untuk membuka tautan", Toast.LENGTH_SHORT).show()
            }
    }

    fun openMainApp(
        context: Context,
        tab: String = AppBridge.TAB_HOME,
        initialPrompt: String? = null,
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AppBridge.EXTRA_OPEN_TAB, tab)
            if (!initialPrompt.isNullOrBlank()) {
                putExtra(AppBridge.EXTRA_INITIAL_PROMPT, initialPrompt)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun openFallbackScan(context: Context, reason: String? = null) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AppBridge.EXTRA_OPEN_TAB, AppBridge.TAB_HOME)
            putExtra(AppBridge.EXTRA_OPEN_FALLBACK_SCAN, true)
            if (!reason.isNullOrBlank()) {
                putExtra(AppBridge.EXTRA_FALLBACK_REASON, reason)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun readClipboardText(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun clearLensShareCache(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "lens_share")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    /**
     * Membuat berkas sementara di cache privat hanya untuk Intent berbagi gambar ke Google Lens
     * (Android mewajibkan content:// URI lintas aplikasi) lalu menghapus otomatis setelah 90 detik.
     */
    fun shareBitmapToGoogleLens(context: Context, bitmap: Bitmap) {
        clearLensShareCache(context)
        val dir = File(context.cacheDir, "lens_share").apply { mkdirs() }
        val tempFile = File(dir, "scan_${System.currentTimeMillis()}.png")
        try {
            FileOutputStream(tempFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile,
            )

            val lensIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage("com.google.ar.lens")
            }

            val googleSearchLensIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage("com.google.android.googlequicksearchbox")
            }

            val pm = context.packageManager
            val targetIntent = when {
                lensIntent.resolveActivity(pm) != null -> lensIntent.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                googleSearchLensIntent.resolveActivity(pm) != null -> googleSearchLensIntent.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                else -> Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    "Kirim potongan ke Google Lens / Aplikasi lain",
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

            context.startActivity(targetIntent)

            // Hapus otomatis berkas sementara di cache setelah proses share selesai.
            cleanupHandler.postDelayed({ runCatching { tempFile.delete() } }, 90_000L)
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            Toast.makeText(
                context,
                "Gagal mengirim gambar ke Google Lens: ${e.localizedMessage ?: "error"}",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}
