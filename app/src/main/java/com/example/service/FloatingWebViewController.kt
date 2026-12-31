package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.data.FloatingWindowState
import com.example.data.ScanPreferencesRepository
import com.example.data.ScanTarget
import com.example.data.ScanUrlBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TAG = "FloatingWebView"

/**
 * Jendela WebView mengambang berukuran ringkas (bukan layar penuh) dengan:
 * - Pindah bebas via drag bar atas
 * - Ubah ukuran dari sudut kanan bawah
 * - Perkecil menjadi gelembung mengambang (draggable bubble)
 * - Slider transparansi 30%–100% yang tersimpan ke DataStore
 * - Dukungan keyboard (IME) + sentuhan luar tetap diteruskan ke aplikasi di belakang
 * - Tombol "Next" yang langsung menutup dan membersihkan WebView
 */
class FloatingWebViewController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val preferencesRepository: ScanPreferencesRepository,
    private val scope: CoroutineScope,
    private val onScanAgain: (ScanTarget) -> Unit,
) {
    private var rootWindow: FrameLayout? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var bubbleView: FrameLayout? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var middleContainer: FrameLayout? = null
    private var webView: WebView? = null
    private var progressBar: ProgressBar? = null
    private var statusBanner: LinearLayout? = null
    private var statusText: TextView? = null
    private var offlineBox: LinearLayout? = null
    private var offlineTitleView: TextView? = null
    private var offlineDescView: TextView? = null
    private var opacityRow: LinearLayout? = null

    private var currentTarget: ScanTarget = ScanTarget.Google
    private var currentQuery: String = ""
    private var currentUrl: String = ""
    private var savedState = FloatingWindowState()
    private var isMinimized = false
    private var isWindowVisible = false
    private var hasKeyboardFocus = false
    private var rendererCrashCount = 0
    private var useSoftwareLayer = false

    fun applySavedState(state: FloatingWindowState) {
        savedState = state
        rootWindow?.alpha = savedState.alpha
    }

    fun show(target: ScanTarget, query: String) {
        currentTarget = target
        currentQuery = query.trim()
        currentUrl = ScanUrlBuilder.buildUrl(target, currentQuery)

        // Jika AI membutuhkan auto-salin (atau URL tanpa placeholder {query}), salin otomatis ke clipboard.
        val aiProvider = (target as? ScanTarget.Ai)?.provider
        if (aiProvider != null && currentQuery.isNotEmpty() &&
            (aiProvider.autoCopyClipboard || !aiProvider.supportsQueryParam)
        ) {
            OverlayUiHelper.copyToClipboard(context, currentQuery, showToast = false)
        }

        if (isMinimized) {
            removeBubble()
            isMinimized = false
        }

        if (rootWindow == null) {
            rendererCrashCount = 0
            buildWindow()
        } else {
            rendererCrashCount = 0
            rootWindow?.visibility = View.VISIBLE
            rootWindow?.alpha = savedState.alpha
            updateStatusBanner()
            loadTargetUrl()
        }
        isWindowVisible = true
    }

    fun setTemporarilyHidden(hidden: Boolean) {
        if (!isWindowVisible && !isMinimized) return
        rootWindow?.visibility = if (hidden || isMinimized) View.GONE else View.VISIBLE
        bubbleView?.visibility = if (hidden || !isMinimized) View.GONE else View.VISIBLE
        if (hidden) {
            runCatching { webView?.onPause() }
        } else if (!isMinimized) {
            runCatching { webView?.onResume() }
        }
    }

    fun onConfigurationChanged() {
        val win = rootWindow ?: return
        val params = windowParams ?: return
        val screen = OverlayUiHelper.screenSize(windowManager)
        val maxW = (screen.x * 0.94f).toInt()
        val maxH = (screen.y * 0.80f).toInt()
        params.width = params.width.coerceIn(OverlayUiHelper.dp(context, 240f), maxW)
        params.height = params.height.coerceIn(OverlayUiHelper.dp(context, 240f), maxH)
        params.x = params.x.coerceIn(0, (screen.x - params.width).coerceAtLeast(0))
        params.y = params.y.coerceIn(
            OverlayUiHelper.dp(context, 24f),
            (screen.y - params.height - OverlayUiHelper.dp(context, 24f)).coerceAtLeast(24),
        )
        runCatching { windowManager.updateViewLayout(win, params) }
    }

    /** Tutup jendela secara penuh dan bersihkan seluruh sumber daya WebView tanpa memicu race IPC renderer. */
    fun closeAndClearWebView() {
        isWindowVisible = false
        isMinimized = false
        hasKeyboardFocus = false
        rendererCrashCount = 0
        removeBubble()

        val wv = webView
        webView = null

        val winToRemove = rootWindow
        rootWindow = null
        windowParams = null
        middleContainer = null
        progressBar = null
        statusBanner = null
        statusText = null
        offlineBox = null
        offlineTitleView = null
        offlineDescView = null
        opacityRow = null

        // Hentikan loading terlebih dahulu lalu lepas window sebelum destroy() WebView agar tidak memicu race kompositor/renderer.
        destroyWebViewSafely(wv, rendererAlreadyDead = false, deferDestroy = true)
        winToRemove?.let { win ->
            runCatching { windowManager.removeView(win) }
        }
    }

    private fun destroyWebViewSafely(
        target: WebView?,
        rendererAlreadyDead: Boolean = false,
        deferDestroy: Boolean = false,
    ) {
        target ?: return
        runCatching {
            target.webChromeClient = null
            target.webViewClient = WebViewClient()
            if (!rendererAlreadyDead) {
                target.stopLoading()
                target.clearHistory()
                target.clearFormData()
                target.onPause()
            }
            (target.parent as? android.view.ViewGroup)?.removeView(target)
            target.removeAllViews()
            if (rendererAlreadyDead || deferDestroy) {
                // Pakai Handler main looper (bukan View.post) agar tetap berjalan walau View sudah dilepas dari parent.
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    runCatching { target.destroy() }
                }
            } else {
                target.destroy()
            }
        }.onFailure { err ->
            Log.w(TAG, "Pembersihan WebView menemui kendala", err)
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    private fun buildWindow() {
        val screen = OverlayUiHelper.screenSize(windowManager)
        val widthPx = OverlayUiHelper.dp(context, savedState.widthDp.toFloat())
            .coerceIn(OverlayUiHelper.dp(context, 240f), (screen.x * 0.94f).toInt())
        val heightPx = OverlayUiHelper.dp(context, savedState.heightDp.toFloat())
            .coerceIn(OverlayUiHelper.dp(context, 240f), (screen.y * 0.80f).toInt())

        val initialX = if (savedState.xPx >= 0) {
            savedState.xPx.coerceIn(0, (screen.x - widthPx).coerceAtLeast(0))
        } else {
            (screen.x - widthPx - OverlayUiHelper.dp(context, 12f)).coerceAtLeast(0)
        }
        val initialY = if (savedState.yPx >= 0) {
            savedState.yPx.coerceIn(
                OverlayUiHelper.dp(context, 36f),
                (screen.y - heightPx - OverlayUiHelper.dp(context, 36f)).coerceAtLeast(36),
            )
        } else {
            ((screen.y - heightPx) / 2).coerceAtLeast(OverlayUiHelper.dp(context, 36f))
        }

        val cornerPx = OverlayUiHelper.dpF(
            context,
            OverlayUiHelper.CURRENT_APPEARANCE.cornerRadiusDp.toFloat().coerceIn(8f, 32f),
        )
        val frame = FrameLayout(context).apply {
            alpha = savedState.alpha
            elevation = OverlayUiHelper.dpF(context, 16f)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE_SOLID,
                cornerRadiusPx = cornerPx,
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 1.2f),
            )
            // Jangan pakai clipToOutline=true di atas WebView agar tidak memicu masalah kompositor GPU.
        }

        val contentCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        // === BAR ATAS (Drag handle + tombol Kembali, Muat Ulang, Scan Lagi, Browser, Opacity, Bubble) ===
        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = OverlayUiHelper.roundedRadiiBox(
                fillColor = OverlayUiHelper.COLOR_CARD,
                topLeft = cornerPx,
                topRight = cornerPx,
                bottomRight = 0f,
                bottomLeft = 0f,
            )
            val padH = OverlayUiHelper.dp(context, 6f)
            setPadding(padH, OverlayUiHelper.dp(context, 4f), padH, OverlayUiHelper.dp(context, 4f))
        }

        // Drag grip + judul singkat
        val titleArea = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(OverlayUiHelper.dp(context, 6f), 0, OverlayUiHelper.dp(context, 4f), 0)
            addView(
                View(context).apply {
                    background = OverlayUiHelper.roundedBox(
                        fillColor = OverlayUiHelper.COLOR_CYAN,
                        cornerRadiusPx = OverlayUiHelper.dpF(context, 3f),
                    )
                },
                LinearLayout.LayoutParams(
                    OverlayUiHelper.dp(context, 4f),
                    OverlayUiHelper.dp(context, 22f),
                ).apply { marginEnd = OverlayUiHelper.dp(context, 8f) },
            )
            addView(
                TextView(context).apply {
                    text = currentTarget.label.replace("Scan ", "")
                    setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
                    textSize = 12f
                    paint.isFakeBoldText = true
                    maxLines = 1
                },
            )
        }
        topBar.addView(titleArea, LinearLayout.LayoutParams(0, OverlayUiHelper.dp(context, 40f), 1f))

        topBar.addView(makeTopIcon(android.R.drawable.ic_media_previous, "Kembali") {
            val wv = webView ?: return@makeTopIcon
            if (wv.canGoBack()) wv.goBack()
        })
        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_rotate, "Muat ulang") {
            loadTargetUrl()
        })
        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_crop, "Scan lagi") {
            val target = currentTarget
            closeAndClearWebView()
            onScanAgain(target)
        })
        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_share, "Buka di browser") {
            val urlToOpen = webView?.url?.takeIf { it.startsWith("http") } ?: currentUrl
            OverlayUiHelper.openUrlInBrowser(context, urlToOpen)
        })
        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_view, "Atur transparansi") {
            opacityRow?.let { row ->
                row.isVisible = !row.isVisible
            }
        })
        topBar.addView(makeTopIcon(android.R.drawable.arrow_down_float, "Perkecil ke gelembung") {
            minimizeToBubble()
        })

        // Drag bar atas untuk memindah jendela
        attachWindowDrag(topBar)
        contentCol.addView(topBar)

        // === SLIDER TRANSPARANSI (30–100%) ===
        opacityRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setBackgroundColor(OverlayUiHelper.COLOR_CARD_HIGH)
            val padH = OverlayUiHelper.dp(context, 12f)
            val padV = OverlayUiHelper.dp(context, 6f)
            setPadding(padH, padV, padH, padV)

            val label = TextView(context).apply {
                text = "${(savedState.alpha * 100).toInt()}%"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 11.5f
                paint.isFakeBoldText = true
                minWidth = OverlayUiHelper.dp(context, 38f)
            }
            val seek = SeekBar(context).apply {
                max = 70 // 30..100
                progress = ((savedState.alpha * 100).toInt() - 30).coerceIn(0, 70)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                        val alpha = (30 + progress) / 100f
                        frame.alpha = alpha
                        label.text = "${30 + progress}%"
                        savedState = savedState.copy(alpha = alpha)
                    }

                    override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                    override fun onStopTrackingTouch(sb: SeekBar?) {
                        scope.launch { preferencesRepository.saveFloatingWindowAlpha(savedState.alpha) }
                    }
                })
            }
            addView(
                TextView(context).apply {
                    text = "Transparansi"
                    setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                    textSize = 11.5f
                    setPadding(0, 0, OverlayUiHelper.dp(context, 8f), 0)
                },
            )
            addView(seek, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(label)
        }
        contentCol.addView(opacityRow)

        // === BANNER INFO CHATGPT (Salin & Buka di Browser) ===
        statusBanner = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setBackgroundColor(OverlayUiHelper.COLOR_CARD_HIGH)
            val pH = OverlayUiHelper.dp(context, 10f)
            val pV = OverlayUiHelper.dp(context, 6f)
            setPadding(pH, pV, pH, pV)

            statusText = TextView(context).apply {
                text = "Teks disalin ke clipboard. Jika login ditolak, buka di browser."
                setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
                textSize = 10.5f
            }
            val copyChip = TextView(context).apply {
                text = "Salin"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 11f
                paint.isFakeBoldText = true
                setPadding(
                    OverlayUiHelper.dp(context, 8f),
                    OverlayUiHelper.dp(context, 4f),
                    OverlayUiHelper.dp(context, 4f),
                    OverlayUiHelper.dp(context, 4f),
                )
                setOnClickListener {
                    OverlayUiHelper.copyToClipboard(context, currentQuery)
                }
            }
            addView(statusText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(copyChip)
        }
        contentCol.addView(statusBanner)

        // === PROGRESS BAR ===
        progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        contentCol.addView(
            progressBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                OverlayUiHelper.dp(context, 3f),
            ),
        )

        // === AREA TENGAH: WebView + Offline / Crash Recovery Fallback ===
        val middleBox = FrameLayout(context)
        middleContainer = middleBox

        offlineBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setBackgroundColor(OverlayUiHelper.COLOR_SURFACE_SOLID)
            val p = OverlayUiHelper.dp(context, 20f)
            setPadding(p, p, p, p)
            offlineTitleView = TextView(context).apply {
                text = "Tidak ada koneksi internet"
                setTextColor(OverlayUiHelper.COLOR_AMBER)
                textSize = 15f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
            }
            offlineDescView = TextView(context).apply {
                text = "Sambungkan Wi-Fi atau data seluler untuk memuat halaman."
                setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                textSize = 12.5f
                gravity = Gravity.CENTER
                setPadding(0, OverlayUiHelper.dp(context, 6f), 0, OverlayUiHelper.dp(context, 14f))
            }
            addView(offlineTitleView)
            addView(offlineDescView)
            addView(
                TextView(context).apply {
                    text = "Coba Lagi"
                    setTextColor(OverlayUiHelper.COLOR_DARK_TEXT)
                    textSize = 13f
                    paint.isFakeBoldText = true
                    gravity = Gravity.CENTER
                    minHeight = OverlayUiHelper.dp(context, 48f)
                    val ph = OverlayUiHelper.dp(context, 24f)
                    setPadding(ph, 0, ph, 0)
                    background = OverlayUiHelper.roundedBox(
                        fillColor = OverlayUiHelper.COLOR_CYAN,
                        cornerRadiusPx = OverlayUiHelper.dpF(context, 16f),
                    )
                    setOnClickListener {
                        rendererCrashCount = 0
                        loadTargetUrl()
                    }
                },
            )
            addView(
                TextView(context).apply {
                    text = "Buka di browser"
                    setTextColor(OverlayUiHelper.COLOR_CYAN)
                    textSize = 12.5f
                    paint.isFakeBoldText = true
                    gravity = Gravity.CENTER
                    minHeight = OverlayUiHelper.dp(context, 48f)
                    val ph = OverlayUiHelper.dp(context, 20f)
                    setPadding(ph, OverlayUiHelper.dp(context, 6f), ph, 0)
                    setOnClickListener {
                        OverlayUiHelper.openUrlInBrowser(context, currentUrl)
                    }
                },
            )
        }
        // WebView dibuat secara lazy di loadTargetUrl() hanya saat koneksi tersedia.
        middleBox.addView(
            offlineBox,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        contentCol.addView(
            middleBox,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )

        // === BAR BAWAH: Tombol "Next" jelas + grip ubah ukuran sudut kanan bawah ===
        val bottomBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = OverlayUiHelper.roundedRadiiBox(
                fillColor = OverlayUiHelper.COLOR_CARD,
                topLeft = 0f,
                topRight = 0f,
                bottomRight = cornerPx,
                bottomLeft = cornerPx,
            )
            val padH = OverlayUiHelper.dp(context, 10f)
            val padV = OverlayUiHelper.dp(context, 6f)
            setPadding(padH, padV, OverlayUiHelper.dp(context, 2f), padV)
        }

        val nextButton = TextView(context).apply {
            text = "Next"
            setTextColor(OverlayUiHelper.COLOR_DARK_TEXT)
            textSize = 14f
            paint.isFakeBoldText = true
            gravity = Gravity.CENTER
            minHeight = OverlayUiHelper.dp(context, 48f)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_MINT,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 14f),
            )
            setOnClickListener { closeAndClearWebView() }
        }
        bottomBar.addView(
            nextButton,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )

        // Corner Resize Grip
        val resizeHandle = FrameLayout(context).apply {
            contentDescription = "Ubah ukuran jendela"
            addView(
                View(context).apply {
                    background = OverlayUiHelper.roundedBox(
                        fillColor = OverlayUiHelper.COLOR_CYAN,
                        cornerRadiusPx = OverlayUiHelper.dpF(context, 4f),
                    )
                    rotation = -45f
                },
                FrameLayout.LayoutParams(
                    OverlayUiHelper.dp(context, 16f),
                    OverlayUiHelper.dp(context, 4f),
                    Gravity.CENTER,
                ),
            )
        }
        attachResizeDrag(resizeHandle)
        bottomBar.addView(
            resizeHandle,
            LinearLayout.LayoutParams(
                OverlayUiHelper.dp(context, 44f),
                OverlayUiHelper.dp(context, 44f),
            ),
        )
        contentCol.addView(bottomBar)

        frame.addView(
            contentCol,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        // Sentuhan di luar jendela: lepaskan fokus keyboard agar aplikasi belakang kembali aktif
        // (FLAG_NOT_TOUCH_MODAL tetap meneruskan semua sentuhan ke aplikasi di belakang).
        frame.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                setKeyboardFocusable(false)
            }
            false
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }

        runCatching {
            windowManager.addView(frame, params)
            rootWindow = frame
            windowParams = params
            hasKeyboardFocus = false
            updateStatusBanner()
            loadTargetUrl()
        }
    }

    private fun setKeyboardFocusable(focusable: Boolean) {
        if (hasKeyboardFocus == focusable) return
        val win = rootWindow ?: return
        val params = windowParams ?: return
        hasKeyboardFocus = focusable
        params.flags = if (focusable) {
            (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        runCatching { windowManager.updateViewLayout(win, params) }
    }

    private fun updateStatusBanner() {
        val banner = statusBanner ?: return
        val aiProvider = (currentTarget as? ScanTarget.Ai)?.provider
        if (aiProvider != null && (aiProvider.autoCopyClipboard || !aiProvider.supportsQueryParam) &&
            currentQuery.isNotEmpty()
        ) {
            statusText?.text = "Teks disalin. Jika tidak otomatis terisi di ${aiProvider.shortLabel}, cukup tempel atau buka Browser."
            banner.visibility = View.VISIBLE
        } else {
            banner.visibility = View.GONE
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    private fun createAndAttachWebView(container: FrameLayout) {
        val old = webView
        webView = null
        destroyWebViewSafely(old, deferDestroy = true)

        val newWebView = runCatching {
            WebView(context).apply {
                setBackgroundColor(OverlayUiHelper.COLOR_SURFACE_SOLID)
                // Biarkan Chromium memakai permukaan bawaannya (LAYER_TYPE_NONE), dan beralih ke SOFTWARE bila pernah gagal.
                setLayerType(
                    if (useSoftwareLayer) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_NONE,
                    null,
                )
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)

                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.setSupportMultipleWindows(false)
                runCatching {
                    val cookies = CookieManager.getInstance()
                    cookies.setAcceptCookie(true)
                    cookies.setAcceptThirdPartyCookies(this, true)
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        if (webView !== view) return
                        progressBar?.progress = newProgress
                        progressBar?.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val uri = request?.url ?: return false
                        return if (uri.scheme == "http" || uri.scheme == "https") {
                            false
                        } else {
                            OverlayUiHelper.openUrlInBrowser(context, uri.toString())
                            true
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (webView !== view) return
                        val aiProvider = (currentTarget as? ScanTarget.Ai)?.provider
                        if (aiProvider != null && !url.isNullOrBlank()) {
                            if (url.contains("auth", ignoreCase = true) || url.contains("login", ignoreCase = true)) {
                                statusText?.text = "Login ${aiProvider.shortLabel} mungkin perlu browser penuh. Teks sudah disalin — ketuk Browser."
                                statusBanner?.visibility = View.VISIBLE
                            }
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (webView !== view) return
                        if (request?.isForMainFrame == true) {
                            val aiProvider = (currentTarget as? ScanTarget.Ai)?.provider
                            if (!OverlayUiHelper.isOnline(context)) {
                                showFallbackState(
                                    title = "Tidak ada koneksi internet",
                                    description = "Sambungkan Wi-Fi atau data seluler untuk memuat halaman.",
                                )
                            } else if (aiProvider != null) {
                                statusText?.text = "Gagal memuat ${aiProvider.shortLabel} di WebView. Gunakan tombol Browser."
                                statusBanner?.visibility = View.VISIBLE
                            }
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?,
                    ): Boolean {
                        val didCrash = detail?.didCrash() == true
                        Log.w(
                            TAG,
                            "WebView renderer berhenti (didCrash=$didCrash); menampilkan pemulihan aman.",
                        )
                        if (webView === view) {
                            webView = null
                        }
                        destroyWebViewSafely(view, rendererAlreadyDead = true)
                        useSoftwareLayer = true

                        if (!isWindowVisible) {
                            return true
                        }

                        rendererCrashCount++
                        // Jangan langsung spawn ulang WebView secara otomatis agar tidak memicu loop crash renderer (code -1).
                        showFallbackState(
                            title = if (didCrash) {
                                "Tampilan web berhenti sementara"
                            } else {
                                "Tampilan web dihentikan sistem"
                            },
                            description = "Proses WebView ditutup untuk menjaga stabilitas. Ketuk Coba Lagi atau buka di browser.",
                        )
                        return true
                    }
                }

                // Saat disentuh di dalam WebView, izinkan fokus agar keyboard muncul!
                setOnTouchListener { v, event ->
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                        setKeyboardFocusable(true)
                        v.requestFocus()
                    }
                    false
                }
            }
        }.onFailure { err ->
            Log.e(TAG, "Gagal menginisialisasi WebView", err)
            showFallbackState(
                title = "WebView tidak tersedia",
                description = "Gunakan tombol Buka di browser untuk melihat hasil pencarian.",
            )
        }.getOrNull() ?: return

        webView = newWebView
        container.addView(
            newWebView,
            0,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
    }

    private fun loadTargetUrl() {
        if (!OverlayUiHelper.isOnline(context)) {
            showFallbackState(
                title = "Tidak ada koneksi internet",
                description = "Sambungkan Wi-Fi atau data seluler untuk memuat halaman.",
            )
            return
        }
        val container = middleContainer
        if (webView == null && container != null) {
            createAndAttachWebView(container)
        }
        hideFallbackState()
        runCatching { webView?.onResume() }
        webView?.loadUrl(currentUrl)
    }

    private fun showFallbackState(title: String, description: String) {
        offlineTitleView?.text = title
        offlineDescView?.text = description
        offlineBox?.visibility = View.VISIBLE
        webView?.visibility = View.INVISIBLE
        progressBar?.visibility = View.GONE
    }

    private fun hideFallbackState() {
        offlineBox?.visibility = View.GONE
        webView?.visibility = View.VISIBLE
    }

    private fun makeTopIcon(iconRes: Int, description: String, onClick: () -> Unit): ImageButton =
        ImageButton(context).apply {
            setImageResource(iconRes)
            contentDescription = description
            setColorFilter(OverlayUiHelper.COLOR_TEXT_PRIMARY)
            background = null
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val pad = OverlayUiHelper.dp(context, 7f)
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams(
                OverlayUiHelper.dp(context, 34f),
                OverlayUiHelper.dp(context, 36f),
            )
            setOnClickListener { onClick() }
        }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachWindowDrag(handle: View) {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        handle.setOnTouchListener { _, event ->
            val win = rootWindow ?: return@setOnTouchListener false
            val params = windowParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val screen = OverlayUiHelper.screenSize(windowManager)
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    params.x = (startX + dx).coerceIn(0, (screen.x - params.width).coerceAtLeast(0))
                    params.y = (startY + dy).coerceIn(
                        OverlayUiHelper.dp(context, 24f),
                        (screen.y - params.height - OverlayUiHelper.dp(context, 24f)).coerceAtLeast(24),
                    )
                    runCatching { windowManager.updateViewLayout(win, params) }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    persistBounds()
                    true
                }

                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachResizeDrag(handle: View) {
        var downRawX = 0f
        var downRawY = 0f
        var startW = 0
        var startH = 0
        handle.setOnTouchListener { _, event ->
            val win = rootWindow ?: return@setOnTouchListener false
            val params = windowParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startW = params.width
                    startH = params.height
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val screen = OverlayUiHelper.screenSize(windowManager)
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    val maxW = (screen.x - params.x).coerceAtLeast(OverlayUiHelper.dp(context, 240f))
                    val maxH = (screen.y - params.y - OverlayUiHelper.dp(context, 24f))
                        .coerceAtLeast(OverlayUiHelper.dp(context, 240f))
                    params.width = (startW + dx).coerceIn(OverlayUiHelper.dp(context, 240f), maxW)
                    params.height = (startH + dy).coerceIn(OverlayUiHelper.dp(context, 240f), maxH)
                    runCatching { windowManager.updateViewLayout(win, params) }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    persistBounds()
                    true
                }

                else -> false
            }
        }
    }

    private fun persistBounds() {
        val params = windowParams ?: return
        val density = context.resources.displayMetrics.density
        val widthDp = (params.width / density).toInt()
        val heightDp = (params.height / density).toInt()
        savedState = savedState.copy(
            xPx = params.x,
            yPx = params.y,
            widthDp = widthDp,
            heightDp = heightDp,
        )
        scope.launch {
            preferencesRepository.saveFloatingWindowBounds(
                xPx = params.x,
                yPx = params.y,
                widthDp = widthDp,
                heightDp = heightDp,
            )
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun minimizeToBubble() {
        if (isMinimized) return
        setKeyboardFocusable(false)
        runCatching { webView?.onPause() }
        rootWindow?.visibility = View.GONE
        isMinimized = true

        val bubbleSize = OverlayUiHelper.dp(context, 52f)
        val bubble = FrameLayout(context).apply {
            contentDescription = "Buka kembali jendela Hafid"
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE_SOLID,
                cornerRadiusPx = bubbleSize / 2f,
                strokeColor = OverlayUiHelper.COLOR_CYAN,
                strokeWidthPx = OverlayUiHelper.dp(context, 2.2f),
            )
            elevation = OverlayUiHelper.dpF(context, 12f)
            addView(
                ImageView(context).apply {
                    setImageResource(android.R.drawable.ic_menu_search)
                    setColorFilter(OverlayUiHelper.COLOR_CYAN)
                    contentDescription = "Ikon Gelembung Hafid"
                },
                FrameLayout.LayoutParams(
                    OverlayUiHelper.dp(context, 24f),
                    OverlayUiHelper.dp(context, 24f),
                    Gravity.CENTER,
                ),
            )
        }

        val screen = OverlayUiHelper.screenSize(windowManager)
        val params = WindowManager.LayoutParams(
            bubbleSize,
            bubbleSize,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screen.x - bubbleSize - OverlayUiHelper.dp(context, 14f)).coerceAtLeast(0)
            y = (screen.y * 0.45f).toInt()
        }

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        val tapSlop = OverlayUiHelper.dpF(context, 10f)

        bubble.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val curScreen = OverlayUiHelper.screenSize(windowManager)
                    params.x = (startX + (event.rawX - downRawX).toInt())
                        .coerceIn(0, (curScreen.x - bubbleSize).coerceAtLeast(0))
                    params.y = (startY + (event.rawY - downRawY).toInt())
                        .coerceIn(
                            OverlayUiHelper.dp(context, 24f),
                            (curScreen.y - bubbleSize - OverlayUiHelper.dp(context, 24f)).coerceAtLeast(24),
                        )
                    runCatching { windowManager.updateViewLayout(bubble, params) }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val moved = abs(event.rawX - downRawX) + abs(event.rawY - downRawY)
                    if (moved < tapSlop) {
                        removeBubble()
                        isMinimized = false
                        rootWindow?.visibility = View.VISIBLE
                        runCatching { webView?.onResume() }
                    }
                    true
                }

                else -> false
            }
        }

        runCatching {
            windowManager.addView(bubble, params)
            bubbleView = bubble
            bubbleParams = params
        }
    }

    private fun removeBubble() {
        val view = bubbleView ?: return
        runCatching { windowManager.removeView(view) }
        bubbleView = null
        bubbleParams = null
    }
}
