package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.data.AiProvider
import com.example.data.AiProviderCatalog
import com.example.data.AppearanceSettings
import com.example.data.ScanTarget

/**
 * Menampilkan kartu overlay untuk:
 * 1) Meninjau & mengedit teks hasil OCR sebelum dikirim ke Google atau daftar AI (Claude, DeepSeek, dll. + kustom),
 * 2) Menawarkan kirim potongan gambar sementara ke Google Lens saat teks kosong,
 * 3) Menampilkan pesan ramah untuk layar dilindungi FLAG_SECURE atau error.
 */
class OcrResultOverlayController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onSendToWebView: (ScanTarget, String) -> Unit,
    private val onOpenAiHub: (String) -> Unit,
    private val onScanAgain: (ScanTarget) -> Unit,
    private val onDismissed: () -> Unit,
) {
    private var currentOverlay: FrameLayout? = null
    private var heldLensBitmap: Bitmap? = null
    private var aiProviders: List<AiProvider> = AiProviderCatalog.builtInProviders

    fun applyAiProviders(providers: List<AiProvider>) {
        aiProviders = providers
    }

    fun showEditableText(target: ScanTarget, initialText: String) {
        dismiss(recycleBitmap = true)

        val root = createScrimContainer()
        val card = createCardContainer()

        // Header
        card.addView(
            TextView(context).apply {
                text = "Periksa Teks Hasil Scan"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 15.5f
                paint.isFakeBoldText = true
            },
        )
        card.addView(
            TextView(context).apply {
                text = "Teks dibaca di perangkat (ML Kit). Edit bila perlu lalu pilih tujuan."
                setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                textSize = 12f
                setPadding(0, OverlayUiHelper.dp(context, 4f), 0, OverlayUiHelper.dp(context, 12f))
            },
        )

        // Editable Text
        val editText = EditText(context).apply {
            setText(initialText)
            setSelection(initialText.length)
            hint = "Ketik atau perbaiki teks hasil scan…"
            setHintTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
            setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
            textSize = 14f
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
            maxLines = 7
            val p = OverlayUiHelper.dp(context, 12f)
            setPadding(p, p, p, p)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_CARD,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 14f),
                strokeColor = OverlayUiHelper.COLOR_CYAN,
                strokeWidthPx = OverlayUiHelper.dp(context, 1f),
            )
            setOnClickListener {
                requestFocus()
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(this, 0)
            }
        }
        card.addView(
            editText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val currentQuery: () -> String = { editText.text?.toString()?.trim().orEmpty() }

        // Baris tombol aksi utama sesuai target
        val primaryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, OverlayUiHelper.dp(context, 12f), 0, 0)
        }

        when (target) {
            ScanTarget.CopyShare -> {
                primaryRow.addView(
                    makeButton("Salin", OverlayUiHelper.COLOR_CYAN, OverlayUiHelper.COLOR_DARK_TEXT) {
                        val q = currentQuery()
                        if (q.isNotEmpty()) OverlayUiHelper.copyToClipboard(context, q)
                    },
                    weightParams(marginEndDp = 8f),
                )
                primaryRow.addView(
                    makeButton("Bagikan", OverlayUiHelper.COLOR_MINT, OverlayUiHelper.COLOR_DARK_TEXT) {
                        val q = currentQuery()
                        if (q.isNotEmpty()) {
                            dismiss(recycleBitmap = true)
                            OverlayUiHelper.shareText(context, q)
                        }
                    },
                    weightParams(),
                )
            }

            ScanTarget.Google, ScanTarget.GoogleAi, is ScanTarget.Ai -> {
                val btnBg = if (target is ScanTarget.Ai) target.provider.accentArgb else OverlayUiHelper.COLOR_CYAN
                val btnText = AppearanceSettings.readableTextOn(btnBg)
                primaryRow.addView(
                    makeButton(
                        label = "Kirim ke ${target.label.replace("Scan ", "")}",
                        bgColor = btnBg,
                        textColor = btnText,
                    ) {
                        val q = currentQuery()
                        if (q.isNotEmpty()) {
                            dismiss(recycleBitmap = true)
                            onSendToWebView(target, q)
                        }
                    },
                    weightParams(),
                )
            }
        }
        card.addView(primaryRow)

        // Baris pintasan horizontal untuk kirim langsung ke Claude, DeepSeek, ChatGPT, Perplexity, & AI kustom
        val quickAiList = aiProviders
            .filter { it.enabledInPanel }
            .ifEmpty { aiProviders.take(4) }
            .filter { (target as? ScanTarget.Ai)?.provider?.id != it.id }

        if (quickAiList.isNotEmpty()) {
            card.addView(
                TextView(context).apply {
                    text = "Kirim ke AI lain:"
                    setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                    textSize = 11f
                    setPadding(0, OverlayUiHelper.dp(context, 10f), 0, OverlayUiHelper.dp(context, 5f))
                },
            )
            val chipRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            quickAiList.forEachIndexed { index, provider ->
                val chipBg = Color.argb(
                    38,
                    Color.red(provider.accentArgb),
                    Color.green(provider.accentArgb),
                    Color.blue(provider.accentArgb),
                )
                val chip = TextView(context).apply {
                    text = provider.shortLabel
                    setTextColor(provider.accentArgb)
                    textSize = 12f
                    paint.isFakeBoldText = true
                    gravity = Gravity.CENTER
                    minHeight = OverlayUiHelper.dp(context, 40f)
                    val pH = OverlayUiHelper.dp(context, 12f)
                    setPadding(pH, 0, pH, 0)
                    background = OverlayUiHelper.roundedBox(
                        fillColor = chipBg,
                        cornerRadiusPx = OverlayUiHelper.dpF(context, 14f),
                        strokeColor = provider.accentArgb,
                        strokeWidthPx = OverlayUiHelper.dp(context, 1f),
                    )
                    setOnClickListener {
                        val q = currentQuery()
                        if (q.isNotEmpty()) {
                            dismiss(recycleBitmap = true)
                            onSendToWebView(ScanTarget.Ai(provider), q)
                        }
                    }
                }
                chipRow.addView(
                    chip,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        if (index < quickAiList.lastIndex) {
                            marginEnd = OverlayUiHelper.dp(context, 6f)
                        }
                    },
                )
            }
            val scrollChips = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(chipRow)
            }
            card.addView(scrollChips)
        }

        // Baris tombol pintasan sekunder
        val secondaryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, OverlayUiHelper.dp(context, 10f), 0, 0)
        }
        if (target != ScanTarget.CopyShare) {
            secondaryRow.addView(
                makeButton("Salin", OverlayUiHelper.COLOR_CARD_HIGH, OverlayUiHelper.COLOR_TEXT_PRIMARY) {
                    val q = currentQuery()
                    if (q.isNotEmpty()) OverlayUiHelper.copyToClipboard(context, q)
                },
                weightParams(marginEndDp = 8f),
            )
        }
        secondaryRow.addView(
            makeButton("Daftar AI", OverlayUiHelper.COLOR_CARD_HIGH, OverlayUiHelper.COLOR_CYAN) {
                val q = currentQuery()
                dismiss(recycleBitmap = true)
                onOpenAiHub(q)
            },
            weightParams(marginEndDp = 8f),
        )
        secondaryRow.addView(
            makeButton("Batal", OverlayUiHelper.COLOR_CARD_HIGH, OverlayUiHelper.COLOR_TEXT_SECONDARY) {
                dismiss(recycleBitmap = true)
            },
            weightParams(),
        )
        card.addView(secondaryRow)

        val scrollWrapper = ScrollView(context).apply {
            addView(card)
        }
        root.addView(
            scrollWrapper,
            FrameLayout.LayoutParams(
                OverlayUiHelper.dp(context, 338f),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )

        attachOverlay(root, focusable = true)
    }

    fun showNoTextFound(target: ScanTarget, croppedBitmap: Bitmap) {
        dismiss(recycleBitmap = true)
        heldLensBitmap = croppedBitmap

        val root = createScrimContainer()
        val card = createCardContainer()

        card.addView(
            TextView(context).apply {
                text = "Tidak ada teks terdeteksi"
                setTextColor(OverlayUiHelper.COLOR_AMBER)
                textSize = 15.5f
                paint.isFakeBoldText = true
            },
        )
        card.addView(
            TextView(context).apply {
                text = "Potongan zona ini tampaknya berisi gambar, ikon, atau tulisan yang kurang jelas. Anda bisa mengirim potongan sementara ini ke Google Lens. Tidak disimpan ke galeri."
                setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                textSize = 13f
                setPadding(0, OverlayUiHelper.dp(context, 6f), 0, OverlayUiHelper.dp(context, 14f))
            },
        )

        card.addView(
            makeButton("Kirim ke Google Lens", OverlayUiHelper.COLOR_CYAN, OverlayUiHelper.COLOR_DARK_TEXT) {
                val bmp = heldLensBitmap
                heldLensBitmap = null
                dismiss(recycleBitmap = false)
                if (bmp != null && !bmp.isRecycled) {
                    OverlayUiHelper.shareBitmapToGoogleLens(context, bmp)
                    bmp.recycle()
                }
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = OverlayUiHelper.dp(context, 8f) },
        )

        val bottomRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        bottomRow.addView(
            makeButton("Scan Lagi", OverlayUiHelper.COLOR_CARD_HIGH, OverlayUiHelper.COLOR_TEXT_PRIMARY) {
                dismiss(recycleBitmap = true)
                onScanAgain(target)
            },
            weightParams(marginEndDp = 8f),
        )
        bottomRow.addView(
            makeButton("Tutup", OverlayUiHelper.COLOR_CARD_HIGH, OverlayUiHelper.COLOR_TEXT_SECONDARY) {
                dismiss(recycleBitmap = true)
            },
            weightParams(),
        )
        card.addView(bottomRow)

        root.addView(
            card,
            FrameLayout.LayoutParams(
                OverlayUiHelper.dp(context, 320f),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )
        attachOverlay(root, focusable = false)
    }

    fun showMessage(
        title: String,
        message: String,
        isWarning: Boolean = true,
        retryTarget: ScanTarget? = null,
        fallbackActionLabel: String? = null,
        onFallbackAction: (() -> Unit)? = null,
    ) {
        dismiss(recycleBitmap = true)
        val root = createScrimContainer()
        val card = createCardContainer()

        card.addView(
            TextView(context).apply {
                text = title
                setTextColor(if (isWarning) OverlayUiHelper.COLOR_ERROR else OverlayUiHelper.COLOR_CYAN)
                textSize = 15.5f
                paint.isFakeBoldText = true
            },
        )
        card.addView(
            TextView(context).apply {
                text = message
                setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                textSize = 13f
                setPadding(0, OverlayUiHelper.dp(context, 6f), 0, OverlayUiHelper.dp(context, 14f))
            },
        )

        if (fallbackActionLabel != null && onFallbackAction != null) {
            card.addView(
                makeButton(fallbackActionLabel, OverlayUiHelper.COLOR_CYAN, OverlayUiHelper.COLOR_DARK_TEXT) {
                    dismiss(recycleBitmap = true)
                    onFallbackAction()
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = OverlayUiHelper.dp(context, 8f) },
            )
        }

        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        if (retryTarget != null) {
            row.addView(
                makeButton("Coba Lagi", OverlayUiHelper.COLOR_CARD_HIGH, OverlayUiHelper.COLOR_CYAN) {
                    dismiss(recycleBitmap = true)
                    onScanAgain(retryTarget)
                },
                weightParams(marginEndDp = 8f),
            )
        }
        val closeBg = if (fallbackActionLabel != null && onFallbackAction != null) {
            OverlayUiHelper.COLOR_CARD_HIGH
        } else {
            OverlayUiHelper.COLOR_CYAN
        }
        val closeText = if (fallbackActionLabel != null && onFallbackAction != null) {
            OverlayUiHelper.COLOR_TEXT_SECONDARY
        } else {
            OverlayUiHelper.COLOR_DARK_TEXT
        }
        row.addView(
            makeButton("Tutup", closeBg, closeText) {
                dismiss(recycleBitmap = true)
            },
            weightParams(),
        )
        card.addView(row)

        root.addView(
            card,
            FrameLayout.LayoutParams(
                OverlayUiHelper.dp(context, 320f),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )
        attachOverlay(root, focusable = false)
    }

    fun dismiss(recycleBitmap: Boolean = true) {
        if (recycleBitmap) {
            heldLensBitmap?.let { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            heldLensBitmap = null
        }
        val overlay = currentOverlay ?: return
        currentOverlay = null
        runCatching { windowManager.removeView(overlay) }
        onDismissed()
    }

    private fun attachOverlay(view: FrameLayout, focusable: Boolean) {
        val flags = if (focusable) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }
        runCatching {
            windowManager.addView(view, params)
            currentOverlay = view
        }
    }

    private fun createScrimContainer(): FrameLayout =
        FrameLayout(context).apply {
            setBackgroundColor(Color.argb(145, 3, 7, 15))
            setOnClickListener { dismiss(recycleBitmap = true) }
        }

    private fun createCardContainer(): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            val p = OverlayUiHelper.dp(context, 18f)
            setPadding(p, p, p, p)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE_SOLID,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 24f),
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 1.2f),
            )
            elevation = OverlayUiHelper.dpF(context, 14f)
        }

    private fun makeButton(
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit,
    ): TextView = TextView(context).apply {
        text = label
        setTextColor(textColor)
        textSize = 13f
        paint.isFakeBoldText = true
        gravity = Gravity.CENTER
        minHeight = OverlayUiHelper.dp(context, 48f)
        val padH = OverlayUiHelper.dp(context, 12f)
        setPadding(padH, 0, padH, 0)
        background = OverlayUiHelper.roundedBox(
            fillColor = bgColor,
            cornerRadiusPx = OverlayUiHelper.dpF(context, 16f),
        )
        setOnClickListener { onClick() }
    }

    private fun weightParams(marginEndDp: Float = 0f): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            if (marginEndDp > 0f) {
                marginEnd = OverlayUiHelper.dp(context, marginEndDp)
            }
        }
}
