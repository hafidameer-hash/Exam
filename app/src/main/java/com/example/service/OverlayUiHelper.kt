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
import com.example.data.AiBridge
import com.example.MainActivity
import java.io.File
import java.io.FileOutputStream

object OverlayUiHelper {
    val COLOR_VOID = "#070B14".toColorInt()
    val COLOR_SURFACE = "#F00F172A".toColorInt()
    val COLOR_SURFACE_SOLID = "#0F172A".toColorInt()
    val COLOR_CARD = "#162036".toColorInt()
    val COLOR_CARD_HIGH = "#1E2B46".toColorInt()
    val COLOR_BORDER = "#334155".toColorInt()
    val COLOR_CYAN = "#22D3EE".toColorInt()
    val COLOR_MINT = "#34D399".toColorInt()
    val COLOR_VIOLET = "#A78BFA".toColorInt()
    val COLOR_AMBER = "#FBBF24".toColorInt()
    val COLOR_ERROR = "#FB7185".toColorInt()
    val COLOR_TEXT_PRIMARY = "#F1F5F9".toColorInt()
    val COLOR_TEXT_SECONDARY = "#94A3B8".toColorInt()
    val COLOR_DARK_TEXT = "#00242D".toColorInt()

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
        cm.setPrimaryClip(ClipData.newPlainText("ScanMelayang", text))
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
        tab: String = AiBridge.TAB_HOME,
        initialPrompt: String? = null,
        aiMode: String? = null,
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AiBridge.EXTRA_OPEN_TAB, tab)
            if (!initialPrompt.isNullOrBlank()) {
                putExtra(AiBridge.EXTRA_INITIAL_PROMPT, initialPrompt)
            }
            if (!aiMode.isNullOrBlank()) {
                putExtra(AiBridge.EXTRA_AI_MODE, aiMode)
            }
        }
        context.startActivity(intent)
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
