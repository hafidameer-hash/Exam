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
import com.example.data.AiBridge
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

    private var activeServiceRef: WeakReference<ScanMelayangAccessibilityService>? = null

    fun attach(service: ScanMelayangAccessibilityService) {
        activeServiceRef = WeakReference(service)
        _isConnected.value = true
    }

    fun detach() {
        activeServiceRef = null
        _isConnected.value = false
    }

    fun openPanelPreview(): Boolean {
        val service = activeServiceRef?.get() ?: return false
        service.showPanelPreview()
        return true
    }
}

class ScanMelayangAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var preferencesRepository: ScanPreferencesRepository
    private lateinit var edgePanelController: EdgePanelController
    private lateinit var ocrOverlayController: OcrResultOverlayController
    private lateinit var floatingWebViewController: FloatingWebViewController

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
            onOpenSettings = { OverlayUiHelper.openMainApp(applicationContext, AiBridge.TAB_SETTINGS) },
        )

        ocrOverlayController = OcrResultOverlayController(
            context = this,
            windowManager = windowManager,
            onSendToWebView = { target, query ->
                floatingWebViewController.show(target, query)
            },
            onSendToGemini = { query, mode ->
                OverlayUiHelper.openMainApp(
                    context = applicationContext,
                    tab = AiBridge.TAB_AI,
                    initialPrompt = query,
                    aiMode = mode,
                )
            },
            onScanAgain = { target -> startScanZone(target) },
            onDismissed = {
                edgePanelController.setTemporarilyHidden(false)
                floatingWebViewController.setTemporarilyHidden(false)
            },
        )

        floatingWebViewController = FloatingWebViewController(
            context = this,
            windowManager = windowManager,
            preferencesRepository = preferencesRepository,
            scope = serviceScope,
            onScanAgain = { target -> startScanZone(target) },
        )

        serviceScope.launch {
            preferencesRepository.panelSettingsFlow.collect { panelSettings ->
                edgePanelController.applySettings(panelSettings)
            }
        }
        serviceScope.launch {
            preferencesRepository.floatingWindowFlow.collect { windowState ->
                floatingWebViewController.applySavedState(windowState)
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
        if (scanZoneView != null) {
            dismissScanZone()
            edgePanelController.setTemporarilyHidden(false)
            floatingWebViewController.setTemporarilyHidden(false)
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

    private fun startScanZone(target: ScanTarget) {
        if (isCapturing) return
        dismissScanZone()
        ocrOverlayController.dismiss(recycleBitmap = true)
        edgePanelController.setTemporarilyHidden(true)
        floatingWebViewController.setTemporarilyHidden(true)

        val zone = ScanZoneOverlayContainer(
            context = this,
            target = target,
            onConfirm = { cropRect -> captureAndProcess(target, cropRect) },
            onCancel = {
                dismissScanZone()
                edgePanelController.setTemporarilyHidden(false)
                floatingWebViewController.setTemporarilyHidden(false)
            },
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        runCatching {
            windowManager.addView(zone, params)
            scanZoneView = zone
        }.onFailure { err ->
            Log.e(TAG, "Gagal menampilkan zona scan", err)
            edgePanelController.setTemporarilyHidden(false)
            floatingWebViewController.setTemporarilyHidden(false)
        }
    }

    private fun dismissScanZone() {
        val zone = scanZoneView ?: return
        scanZoneView = null
        runCatching { windowManager.removeView(zone) }
    }

    private fun captureAndProcess(target: ScanTarget, cropRect: RectF) {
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
                            handleScreenshotSuccess(target, cropRect, screenshot)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        isCapturing = false
                        Log.w(TAG, "takeScreenshot gagal dengan kode: $errorCode")
                        val isSecure = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                            errorCode == ERROR_TAKE_SCREENSHOT_SECURE_WINDOW
                        val isTooFast = errorCode == ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT
                        val title = when {
                            isSecure -> "Layar Dilindungi (FLAG_SECURE)"
                            isTooFast -> "Tunggu Sebentar"
                            else -> "Gagal Mengambil Layar"
                        }
                        val msg = when {
                            isSecure -> "Layar ini dilindungi (FLAG_SECURE) sehingga tidak bisa di-scan. ScanMelayang tidak mencoba menembusnya."
                            isTooFast -> "Pengambilan layar terlalu berdekatan. Tunggu 1 detik lalu tekan Scan lagi."
                            else -> "Tidak dapat mengambil tangkapan layar saat ini (kode $errorCode). Coba tunggu sebentar lalu scan lagi."
                        }
                        ocrOverlayController.showMessage(
                            title = title,
                            message = msg,
                            isWarning = !isTooFast,
                            retryTarget = if (isSecure) null else target,
                        )
                    }
                },
            )
        }
    }

    private suspend fun handleScreenshotSuccess(
        target: ScanTarget,
        cropRect: RectF,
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
                    val left = cropRect.left.roundToInt().coerceIn(0, softwareBitmap.width - 1)
                    val top = cropRect.top.roundToInt().coerceIn(0, softwareBitmap.height - 1)
                    val right = cropRect.right.roundToInt().coerceIn(left + 1, softwareBitmap.width)
                    val bottom = cropRect.bottom.roundToInt().coerceIn(top + 1, softwareBitmap.height)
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
                ocrOverlayController.showMessage(
                    title = "Layar Dilindungi (FLAG_SECURE)",
                    message = "Area yang dipilih tampak gelap penuh/dilindungi sistem (FLAG_SECURE) sehingga tidak bisa di-scan.",
                    isWarning = true,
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
            ocrOverlayController.showMessage(
                title = "Gagal Membaca Teks",
                message = e.localizedMessage ?: "Terjadi kesalahan saat menjalankan ML Kit OCR.",
                retryTarget = target,
            )
        }
    }

}
