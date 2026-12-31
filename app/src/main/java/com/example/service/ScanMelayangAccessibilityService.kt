package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.RectF
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.data.AiProvider
import com.example.data.AppBridge
import com.example.data.FallbackActionFailure
import com.example.data.ScanPreferencesRepository
import com.example.data.ScanTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import kotlin.math.roundToInt

private const val TAG = "ScanMelayangService"

object ServiceStateBus {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _lastActionFailure = MutableStateFlow<FallbackActionFailure?>(null)
    val lastActionFailure: StateFlow<FallbackActionFailure?> = _lastActionFailure.asStateFlow()

    private var activeServiceRef: WeakReference<ScanMelayangAccessibilityService>? = null

    fun attach(service: ScanMelayangAccessibilityService) {
        activeServiceRef = WeakReference(service)
        _isConnected.value = true
        _lastActionFailure.value = null
    }

    fun detach() {
        activeServiceRef = null
        _isConnected.value = false
    }

    fun reportActionFailure(actionName: String, reason: String, detail: String) {
        _lastActionFailure.value = FallbackActionFailure(
            actionName = actionName,
            reason = reason,
            detail = detail,
        )
    }

    fun clearActionFailure() {
        _lastActionFailure.value = null
    }

    fun openPanelPreview(): Boolean {
        val service = activeServiceRef?.get() ?: run {
            reportActionFailure("Panel Tepi", "Layanan belum terhubung", "Dialihkan ke panel cadangan di dalam aplikasi.")
            return false
        }
        return runCatching { service.showPanelPreview() }
            .onFailure {
                reportActionFailure("Panel Tepi", "Overlay gagal ditampilkan", it.localizedMessage ?: "Izin/jendela ditolak sistem.")
            }
            .isSuccess
    }

    fun openFloatingAi(provider: AiProvider, query: String): Boolean {
        val service = activeServiceRef?.get() ?: run {
            reportActionFailure("AI Melayang", "Layanan belum terhubung", "Dialihkan ke browser bawaan.")
            return false
        }
        return runCatching { service.openFloatingAi(provider, query) }
            .onFailure {
                reportActionFailure("AI Melayang", "WebView melayang gagal dibuka", it.localizedMessage ?: "Dialihkan ke browser.")
            }
            .isSuccess
    }

    fun openFloatingGame(gameId: String? = null): Boolean {
        val service = activeServiceRef?.get() ?: run {
            reportActionFailure("Game Melayang", "Layanan belum terhubung", "Dialihkan ke layar game di dalam aplikasi.")
            return false
        }
        val ok = runCatching { service.openFloatingGame(gameId) }.getOrDefault(false)
        if (!ok) {
            reportActionFailure("Game Melayang", "Overlay game gagal dibuka", "Dialihkan ke layar game di dalam aplikasi.")
        }
        return ok
    }
}

class ScanMelayangAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var preferencesRepository: ScanPreferencesRepository
    private lateinit var edgePanelController: EdgePanelController
    private lateinit var ocrOverlayController: OcrResultOverlayController
    private lateinit var floatingWebViewController: FloatingWebViewController
    private lateinit var floatingGameController: FloatingGameController

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var scanZoneView: ScanZoneOverlayContainer? = null
    private var isCapturing = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        preferencesRepository = ScanPreferencesRepository(applicationContext)
        OverlayUiHelper.clearLensShareCache(applicationContext)

        edgePanelController = EdgePanelController(
            context = this,
            windowManager = windowManager,
            onSelectTarget = { target -> startScanZone(target) },
            onOpenAiHub = { OverlayUiHelper.openMainApp(applicationContext, AppBridge.TAB_AI) },
            onOpenGames = { openFloatingGame(null) },
            onOpenSettings = { OverlayUiHelper.openMainApp(applicationContext, AppBridge.TAB_SETTINGS) },
        )

        ocrOverlayController = OcrResultOverlayController(
            context = this,
            windowManager = windowManager,
            onSendToWebView = { target, query ->
                floatingWebViewController.show(target, query)
            },
            onOpenAiHub = { query ->
                OverlayUiHelper.openMainApp(
                    context = applicationContext,
                    tab = AppBridge.TAB_AI,
                    initialPrompt = query,
                )
            },
            onScanAgain = { target -> startScanZone(target) },
            onDismissed = {
                edgePanelController.setTemporarilyHidden(false)
                floatingWebViewController.setTemporarilyHidden(false)
                floatingGameController.setTemporarilyHidden(false)
            },
        )

        floatingWebViewController = FloatingWebViewController(
            context = this,
            windowManager = windowManager,
            preferencesRepository = preferencesRepository,
            scope = serviceScope,
            onScanAgain = { target -> startScanZone(target) },
        )

        floatingGameController = FloatingGameController(
            context = this,
            windowManager = windowManager,
            preferencesRepository = preferencesRepository,
            scope = serviceScope,
        )

        serviceScope.launch {
            preferencesRepository.panelSettingsFlow.collect { panelSettings ->
                edgePanelController.applySettings(panelSettings)
            }
        }
        serviceScope.launch {
            preferencesRepository.appearanceSettingsFlow.collect { appearance ->
                OverlayUiHelper.applyAppearance(appearance)
                edgePanelController.applyAppearance()
            }
        }
        serviceScope.launch {
            preferencesRepository.floatingWindowFlow.collect { windowState ->
                floatingWebViewController.applySavedState(windowState)
            }
        }
        serviceScope.launch {
            preferencesRepository.aiProvidersFlow.collect { providers ->
                edgePanelController.applyAiProviders(providers)
                ocrOverlayController.applyAiProviders(providers)
            }
        }
        serviceScope.launch {
            preferencesRepository.gameHighScoresFlow.collect { scores ->
                floatingGameController.applyHighScores(scores)
            }
        }

        ServiceStateBus.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Hemat baterai: tidak ada pemindaian maupun pembacaan event di latar belakang.
    }

    override fun onInterrupt() {
        dismissScanZone()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!::edgePanelController.isInitialized) return
        edgePanelController.onConfigurationChanged()
        floatingWebViewController.onConfigurationChanged()
        floatingGameController.onConfigurationChanged()
        if (scanZoneView != null) {
            dismissScanZone()
            edgePanelController.setTemporarilyHidden(false)
            floatingWebViewController.setTemporarilyHidden(false)
            floatingGameController.setTemporarilyHidden(false)
        }
    }

    override fun onDestroy() {
        ServiceStateBus.detach()
        dismissScanZone()
        if (::ocrOverlayController.isInitialized) {
            ocrOverlayController.dismiss(recycleBitmap = true)
        }
        if (::floatingWebViewController.isInitialized) {
            floatingWebViewController.closeAndClearWebView()
        }
        if (::floatingGameController.isInitialized) {
            floatingGameController.close()
        }
        if (::edgePanelController.isInitialized) {
            edgePanelController.destroy()
        }
        OverlayUiHelper.clearLensShareCache(applicationContext)
        serviceScope.cancel()
        super.onDestroy()
    }

    fun showPanelPreview() {
        if (::edgePanelController.isInitialized) {
            edgePanelController.openPanelPreview()
        }
    }

    fun openFloatingAi(provider: AiProvider, query: String) {
        if (::floatingWebViewController.isInitialized) {
            floatingWebViewController.show(ScanTarget.Ai(provider), query)
        }
    }

    fun openFloatingGame(gameId: String? = null): Boolean {
        if (!::floatingGameController.isInitialized) return false
        return floatingGameController.show(gameId)
    }

    private fun startScanZone(target: ScanTarget) {
        if (isCapturing) return
        dismissScanZone()
        ocrOverlayController.dismiss(recycleBitmap = true)
        edgePanelController.setTemporarilyHidden(true)
        floatingWebViewController.setTemporarilyHidden(true)
        floatingGameController.setTemporarilyHidden(true)

        val zone = ScanZoneOverlayContainer(
            context = this,
            target = target,
            onConfirm = { cropRect, overlayW, overlayH ->
                captureAndProcess(target, cropRect, overlayW, overlayH)
            },
            onCancel = {
                dismissScanZone()
                edgePanelController.setTemporarilyHidden(false)
                floatingWebViewController.setTemporarilyHidden(false)
                floatingGameController.setTemporarilyHidden(false)
            },
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        runCatching {
            windowManager.addView(zone, params)
            scanZoneView = zone
        }.onFailure { err ->
            Log.e(TAG, "Gagal menampilkan zona scan", err)
            ServiceStateBus.reportActionFailure(
                actionName = "Zona Scan",
                reason = "Overlay zona scan ditolak sistem",
                detail = err.localizedMessage ?: "Gunakan Photo Picker OCR sebagai jalur cadangan.",
            )
            edgePanelController.setTemporarilyHidden(false)
            floatingWebViewController.setTemporarilyHidden(false)
            floatingGameController.setTemporarilyHidden(false)
            OverlayUiHelper.openFallbackScan(
                context = applicationContext,
                reason = "Overlay zona scan tidak dapat ditampilkan — silakan pilih screenshot atau gambar.",
            )
        }
    }

    private fun dismissScanZone() {
        val zone = scanZoneView ?: return
        scanZoneView = null
        runCatching { windowManager.removeView(zone) }
    }

    private fun captureAndProcess(
        target: ScanTarget,
        cropRect: RectF,
        overlayWidth: Int,
        overlayHeight: Int,
    ) {
        if (isCapturing) return
        isCapturing = true
        dismissScanZone()
        edgePanelController.setTemporarilyHidden(true)
        floatingWebViewController.setTemporarilyHidden(true)

        // Beri waktu singkat agar seluruh overlay benar-benar hilang dari frame layar.
        serviceScope.launch {
            delay(200L)
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        serviceScope.launch {
                            handleScreenshotSuccess(target, cropRect, overlayWidth, overlayHeight, screenshot)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        isCapturing = false
                        Log.w(TAG, "takeScreenshot gagal dengan kode: $errorCode")
                        val isSecure = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                            errorCode == ERROR_TAKE_SCREENSHOT_SECURE_WINDOW
                        val isTooFast = errorCode == ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT
                        val isNoAccess = errorCode == ERROR_TAKE_SCREENSHOT_NO_ACCESSIBILITY_ACCESS
                        val title = when {
                            isSecure -> "Layar Dilindungi (FLAG_SECURE)"
                            isNoAccess -> "Izin Tangkapan Layar Ditolak"
                            isTooFast -> "Tunggu Sebentar"
                            else -> "Gagal Mengambil Layar"
                        }
                        val msg = when {
                            isSecure -> "Layar ini dilindungi (FLAG_SECURE) sehingga tidak bisa di-scan langsung. Anda tetap bisa memilih gambar/screenshot tersimpan lewat Mode Cadangan."
                            isNoAccess -> "Sistem menolak aksi tangkapan layar dari aksesibilitas. Gunakan Photo Picker OCR sebagai jalur cadangan."
                            isTooFast -> "Pengambilan layar terlalu berdekatan. Tunggu 1 detik lalu tekan Scan lagi."
                            else -> "Sistem gagal mengambil layar (kode $errorCode). Coba lagi atau gunakan jalur cadangan Photo Picker OCR."
                        }
                        if (!isTooFast) {
                            ServiceStateBus.reportActionFailure(
                                actionName = "Scan Layar",
                                reason = title,
                                detail = msg,
                            )
                        }
                        ocrOverlayController.showMessage(
                            title = title,
                            message = msg,
                            isWarning = !isTooFast,
                            retryTarget = if (isSecure || isNoAccess) null else target,
                            fallbackActionLabel = "Pilih Gambar (OCR Fallback)",
                            onFallbackAction = {
                                OverlayUiHelper.openFallbackScan(
                                    context = applicationContext,
                                    reason = "$title — gunakan Photo Picker OCR.",
                                )
                            },
                        )
                    }
                },
            )
        }
    }

    private suspend fun handleScreenshotSuccess(
        target: ScanTarget,
        cropRect: RectF,
        overlayWidth: Int,
        overlayHeight: Int,
        screenshot: ScreenshotResult,
    ) {
        var croppedBitmap: Bitmap? = null
        try {
            val cropResult = withContext(Dispatchers.Default) {
                val buffer = screenshot.hardwareBuffer
                val colorSpace = screenshot.colorSpace
                val softwareBitmap = try {
                    val hardwareBitmap = Bitmap.wrapHardwareBuffer(buffer, colorSpace)
                        ?: return@withContext null
                    try {
                        hardwareBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    } finally {
                        hardwareBitmap.recycle()
                    }
                } finally {
                    buffer.close()
                }
                if (softwareBitmap == null) return@withContext null

                val cropped = try {
                    val scaleX = if (overlayWidth > 0) softwareBitmap.width.toFloat() / overlayWidth else 1f
                    val scaleY = if (overlayHeight > 0) softwareBitmap.height.toFloat() / overlayHeight else 1f
                    val left = (cropRect.left * scaleX).roundToInt().coerceIn(0, softwareBitmap.width - 1)
                    val top = (cropRect.top * scaleY).roundToInt().coerceIn(0, softwareBitmap.height - 1)
                    val right = (cropRect.right * scaleX).roundToInt().coerceIn(left + 1, softwareBitmap.width)
                    val bottom = (cropRect.bottom * scaleY).roundToInt().coerceIn(top + 1, softwareBitmap.height)
                    Bitmap.createBitmap(softwareBitmap, left, top, right - left, bottom - top)
                } finally {
                    // Hapus bitmap layar penuh segera setelah dipotong.
                    softwareBitmap.recycle()
                }
                cropped
            }

            if (cropResult == null) {
                isCapturing = false
                ocrOverlayController.showMessage(
                    title = "Gagal Memproses Gambar",
                    message = "Tidak dapat membaca buffer tangkapan layar di memori.",
                    retryTarget = target,
                )
                return
            }
            croppedBitmap = cropResult

            val isSecureBlack = withContext(Dispatchers.Default) {
                OcrProcessor.isLikelySecureBlackBitmap(cropResult)
            }
            if (isSecureBlack) {
                cropResult.recycle()
                croppedBitmap = null
                isCapturing = false
                ServiceStateBus.reportActionFailure(
                    actionName = "Scan Layar",
                    reason = "Layar Dilindungi (FLAG_SECURE)",
                    detail = "Area tampak gelap penuh. Gunakan Photo Picker OCR sebagai jalur cadangan.",
                )
                ocrOverlayController.showMessage(
                    title = "Layar Dilindungi (FLAG_SECURE)",
                    message = "Area yang dipilih tampak gelap penuh/dilindungi sistem (FLAG_SECURE) sehingga tidak bisa di-scan langsung. Gunakan Mode Cadangan bila ingin memindai gambar tersimpan.",
                    isWarning = true,
                    fallbackActionLabel = "Pilih Gambar (OCR Fallback)",
                    onFallbackAction = {
                        OverlayUiHelper.openFallbackScan(
                            context = applicationContext,
                            reason = "Layar FLAG_SECURE — gunakan Photo Picker OCR.",
                        )
                    },
                )
                return
            }

            val recognizedText = OcrProcessor.recognizeText(cropResult)
            isCapturing = false

            if (recognizedText.isBlank()) {
                // Jangan recycle dulu — serahkan sementara ke overlay Google Lens (akan direcycle saat ditutup/dikirim).
                croppedBitmap = null
                ocrOverlayController.showNoTextFound(target, cropResult)
            } else {
                // Segera hapus bitmap setelah teks berhasil dibaca.
                cropResult.recycle()
                croppedBitmap = null
                ocrOverlayController.showEditableText(target, recognizedText)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gagal memproses OCR", e)
            croppedBitmap?.let { if (!it.isRecycled) it.recycle() }
            isCapturing = false
            ServiceStateBus.reportActionFailure(
                actionName = "OCR",
                reason = "Gagal Membaca Teks",
                detail = e.localizedMessage ?: "Terjadi kesalahan saat menjalankan ML Kit OCR.",
            )
            ocrOverlayController.showMessage(
                title = "Gagal Membaca Teks",
                message = e.localizedMessage ?: "Terjadi kesalahan saat menjalankan ML Kit OCR.",
                retryTarget = target,
                fallbackActionLabel = "Buka Scan Cadangan",
                onFallbackAction = {
                    OverlayUiHelper.openFallbackScan(
                        context = applicationContext,
                        reason = "Gagal membaca layar — coba pilih gambar langsung.",
                    )
                },
            )
        }
    }

}
