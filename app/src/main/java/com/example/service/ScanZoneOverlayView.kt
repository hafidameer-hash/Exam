package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.data.ScanTarget
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Overlay zona scan interaktif dengan 8 titik ubah ukuran (4 sudut + 4 tengah sisi),
 * dukungan geser seluruh kotak, indikator dimensi piksel, dan tombol Cari Tahu / Batal.
 */
@android.annotation.SuppressLint("ViewConstructor")
class ScanZoneOverlayContainer(
    context: Context,
    private val target: ScanTarget,
    private val onConfirm: (RectF, Int, Int) -> Unit,
    private val onCancel: () -> Unit,
) : FrameLayout(context) {

    private val headerChip: LinearLayout
    private val bottomBar: LinearLayout
    private val fullScreenBtn: TextView
    private val cropView: CropCanvasView
    private val tempBarRect = RectF()
    private val barLocation = IntArray(2)
    private val overlayLocation = IntArray(2)

    init {
        cropView = CropCanvasView(
            context = context,
            onInteraction = { isDragging, rect, isFullScreen ->
                updateFullScreenLabel(isFullScreen)
                updateChromeFade(isDragging, rect)
            },
        )
        addView(
            cropView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )

        // Header chip di bagian atas layar (tidak menangkap sentuhan agar kotak mudah digeser di belakangnya)
        headerChip = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isClickable = false
            isFocusable = false
            val padH = OverlayUiHelper.dp(context, 18f)
            val padV = OverlayUiHelper.dp(context, 10f)
            setPadding(padH, padV, padH, padV)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 22f),
                strokeColor = OverlayUiHelper.COLOR_CYAN,
                strokeWidthPx = OverlayUiHelper.dp(context, 1.2f),
            )
            addView(
                TextView(context).apply {
                    text = target.label
                    setTextColor(OverlayUiHelper.COLOR_CYAN)
                    textSize = 13f
                    paint.isFakeBoldText = true
                },
            )
            addView(
                TextView(context).apply {
                    text = "Geser ke seluruh layar atau tarik 8 titik"
                    setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                    textSize = 11.5f
                },
            )
        }
        val baseTopMargin = OverlayUiHelper.dp(context, 12f)
        val fallbackTopMargin = OverlayUiHelper.dp(context, 40f)
        val headerParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = fallbackTopMargin
        }
        addView(headerChip, headerParams)

        // Bar tombol Batal, Penuh, dan Cari Tahu di bawah layar
        bottomBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            val padH = OverlayUiHelper.dp(context, 10f)
            val padV = OverlayUiHelper.dp(context, 8f)
            setPadding(padH, padV, padH, padV)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 28f),
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 1f),
            )

            val cancelBtn = TextView(context).apply {
                text = "Batal"
                setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
                textSize = 13.5f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                minHeight = OverlayUiHelper.dp(context, 48f)
                minWidth = OverlayUiHelper.dp(context, 76f)
                val bPadH = OverlayUiHelper.dp(context, 16f)
                setPadding(bPadH, 0, bPadH, 0)
                background = OverlayUiHelper.roundedBox(
                    fillColor = OverlayUiHelper.COLOR_CARD_HIGH,
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 24f),
                )
                setOnClickListener { onCancel() }
            }

            fullScreenBtn = TextView(context).apply {
                text = "Penuh"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 13.5f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                minHeight = OverlayUiHelper.dp(context, 48f)
                minWidth = OverlayUiHelper.dp(context, 76f)
                val bPadH = OverlayUiHelper.dp(context, 14f)
                setPadding(bPadH, 0, bPadH, 0)
                background = OverlayUiHelper.roundedBox(
                    fillColor = OverlayUiHelper.COLOR_CARD_HIGH,
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 24f),
                    strokeColor = OverlayUiHelper.COLOR_CYAN,
                    strokeWidthPx = OverlayUiHelper.dp(context, 1f),
                )
                setOnClickListener { cropView.toggleFullScreen() }
            }

            val confirmBtn = TextView(context).apply {
                text = "Cari Tahu"
                setTextColor(OverlayUiHelper.COLOR_DARK_TEXT)
                textSize = 13.5f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                minHeight = OverlayUiHelper.dp(context, 48f)
                minWidth = OverlayUiHelper.dp(context, 108f)
                val bPadH = OverlayUiHelper.dp(context, 18f)
                setPadding(bPadH, 0, bPadH, 0)
                background = OverlayUiHelper.roundedBox(
                    fillColor = OverlayUiHelper.COLOR_CYAN,
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 24f),
                )
                setOnClickListener {
                    onConfirm(RectF(cropView.currentRect), cropView.width, cropView.height)
                }
            }

            val gap = OverlayUiHelper.dp(context, 8f)
            addView(
                cancelBtn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = gap },
            )
            addView(
                fullScreenBtn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = gap },
            )
            addView(confirmBtn)
        }

        val baseBottomMargin = OverlayUiHelper.dp(context, 16f)
        val fallbackBottomMargin = OverlayUiHelper.dp(context, 48f)
        val bottomParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = fallbackBottomMargin
        }
        addView(bottomBar, bottomParams)

        // Hanya posisikan header & tombol di area aman; cropView tetap memenuhi 100% layar fisik.
        setOnApplyWindowInsetsListener { _, insets ->
            val topInset = insets.getInsets(
                android.view.WindowInsets.Type.statusBars() or
                    android.view.WindowInsets.Type.displayCutout(),
            ).top
            val bottomInset = insets.getInsets(
                android.view.WindowInsets.Type.navigationBars() or
                    android.view.WindowInsets.Type.displayCutout(),
            ).bottom
            val desiredTop = if (topInset > 0) topInset + baseTopMargin else fallbackTopMargin
            val desiredBottom = if (bottomInset > 0) bottomInset + baseBottomMargin else fallbackBottomMargin
            if (headerParams.topMargin != desiredTop) {
                headerParams.topMargin = desiredTop
                headerChip.layoutParams = headerParams
            }
            if (bottomParams.bottomMargin != desiredBottom) {
                bottomParams.bottomMargin = desiredBottom
                bottomBar.layoutParams = bottomParams
            }
            insets
        }
    }

    private fun updateFullScreenLabel(isFullScreen: Boolean) {
        val nextText = if (isFullScreen) "Reset" else "Penuh"
        if (fullScreenBtn.text.toString() != nextText) {
            fullScreenBtn.text = nextText
        }
    }

    private fun updateChromeFade(isDragging: Boolean, cropRect: RectF) {
        if (!isDragging) {
            animateAlpha(headerChip, 1f)
            animateAlpha(bottomBar, 1f)
            return
        }
        getLocationOnScreen(overlayLocation)
        animateAlpha(headerChip, if (overlapsView(headerChip, cropRect)) 0.2f else 1f)
        animateAlpha(bottomBar, if (overlapsView(bottomBar, cropRect)) 0.2f else 1f)
    }

    private fun overlapsView(child: View, cropRect: RectF): Boolean {
        if (child.width <= 0 || child.height <= 0) return false
        child.getLocationOnScreen(barLocation)
        val left = (barLocation[0] - overlayLocation[0]).toFloat()
        val top = (barLocation[1] - overlayLocation[1]).toFloat()
        tempBarRect.set(left, top, left + child.width, top + child.height)
        return RectF.intersects(tempBarRect, cropRect)
    }

    private fun animateAlpha(view: View, targetAlpha: Float) {
        if (abs(view.alpha - targetAlpha) < 0.02f) return
        view.animate().cancel()
        view.animate().alpha(targetAlpha).setDuration(120L).start()
    }

    private class CropCanvasView(
        context: Context,
        private val onInteraction: (isDragging: Boolean, rect: RectF, isFullScreen: Boolean) -> Unit,
    ) : View(context) {
        private enum class Handle {
            NONE, MOVE,
            TOP_LEFT, TOP_CENTER, TOP_RIGHT,
            MIDDLE_LEFT, MIDDLE_RIGHT,
            BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT,
        }

        val currentRect = RectF()
        private val previousRect = RectF()
        private var hasPreviousRect = false
        private var initialized = false
        private var activeHandle = Handle.NONE
        private var lastX = 0f
        private var lastY = 0f

        private val minBoxW = OverlayUiHelper.dpF(context, 72f)
        private val minBoxH = OverlayUiHelper.dpF(context, 52f)
        private val touchSlopHandle = OverlayUiHelper.dpF(context, 30f)
        private val handleRadius = OverlayUiHelper.dpF(context, 7.5f)
        private val handleStrokeHalf = OverlayUiHelper.dpF(context, 1.25f)
        private val appearance = OverlayUiHelper.CURRENT_APPEARANCE
        private val showGrid = appearance.scanShowGrid
        private val showDimensions = appearance.scanShowDimensions
        private val borderStrokeWidthPx = OverlayUiHelper.dpF(context, appearance.scanStrokeWidthDp)
        private val borderStrokeHalf = borderStrokeWidthPx / 2f
        private val cornerStrokeHalf = OverlayUiHelper.dpF(context, (appearance.scanStrokeWidthDp * 0.85f).coerceAtLeast(1.5f))
        private val boxCornerRadius = OverlayUiHelper.dpF(context, (appearance.cornerRadiusDp * 0.5f).coerceIn(4f, 18f))
        private val cornerLen = OverlayUiHelper.dpF(context, 22f)
        private val edgeSnapTolerance = OverlayUiHelper.dpF(context, 4f)

        private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((appearance.scanDimOpacity.coerceIn(0.25f, 0.85f) * 255f).roundToInt(), 4, 8, 16)
            style = Paint.Style.FILL
        }
        private val dimPath = Path().apply { fillType = Path.FillType.EVEN_ODD }

        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OverlayUiHelper.COLOR_CYAN
            style = Paint.Style.STROKE
            strokeWidth = borderStrokeWidthPx
        }
        private val cornerAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OverlayUiHelper.COLOR_MINT
            style = Paint.Style.STROKE
            strokeWidth = (borderStrokeWidthPx * 1.65f).coerceAtLeast(OverlayUiHelper.dpF(context, 3f))
            strokeCap = Paint.Cap.ROUND
        }
        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                80,
                Color.red(OverlayUiHelper.COLOR_CYAN),
                Color.green(OverlayUiHelper.COLOR_CYAN),
                Color.blue(OverlayUiHelper.COLOR_CYAN),
            )
            style = Paint.Style.STROKE
            strokeWidth = OverlayUiHelper.dpF(context, 1f)
        }
        private val handleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val handleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OverlayUiHelper.COLOR_CYAN
            style = Paint.Style.STROKE
            strokeWidth = OverlayUiHelper.dpF(context, 2.5f)
        }
        private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = com.example.data.AppearanceSettings.withAlpha(OverlayUiHelper.COLOR_SURFACE_SOLID, 0.92f)
            style = Paint.Style.FILL
        }
        private val badgeRect = RectF()
        private val drawBorderRect = RectF()
        private val badgePadHPx = OverlayUiHelper.dpF(context, 10f)
        private val badgeHeightPx = OverlayUiHelper.dpF(context, 22f)
        private val badgeMarginPx = OverlayUiHelper.dpF(context, 10f)
        private val badgeEdgePadPx = OverlayUiHelper.dpF(context, 8f)

        private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OverlayUiHelper.COLOR_CYAN
            textSize = OverlayUiHelper.dpF(context, 11f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        fun toggleFullScreen() {
            if (width <= 0 || height <= 0) return
            if (isCurrentlyFullScreen()) {
                if (hasPreviousRect) {
                    currentRect.set(previousRect)
                } else {
                    setDefaultRect(width, height)
                }
                clampRectIntoView()
                onInteraction(false, currentRect, false)
            } else {
                previousRect.set(currentRect)
                hasPreviousRect = true
                currentRect.set(0f, 0f, width.toFloat(), height.toFloat())
                onInteraction(false, currentRect, true)
            }
            invalidate()
        }

        private fun isCurrentlyFullScreen(): Boolean {
            if (width <= 0 || height <= 0) return false
            return currentRect.left <= edgeSnapTolerance &&
                currentRect.top <= edgeSnapTolerance &&
                currentRect.right >= width - edgeSnapTolerance &&
                currentRect.bottom >= height - edgeSnapTolerance
        }

        private fun setDefaultRect(w: Int, h: Int) {
            val boxW = w * 0.78f
            val boxH = (h * 0.24f).coerceAtLeast(minBoxH * 2f)
            val left = (w - boxW) / 2f
            val top = (h - boxH) / 2f
            currentRect.set(left, top, left + boxW, top + boxH)
        }

        private fun clampRectIntoView() {
            if (width <= 0 || height <= 0) return
            val w = width.toFloat()
            val h = height.toFloat()
            val boxW = currentRect.width().coerceIn(minBoxW.coerceAtMost(w), w)
            val boxH = currentRect.height().coerceIn(minBoxH.coerceAtMost(h), h)
            val left = currentRect.left.coerceIn(0f, (w - boxW).coerceAtLeast(0f))
            val top = currentRect.top.coerceIn(0f, (h - boxH).coerceAtLeast(0f))
            currentRect.set(left, top, left + boxW, top + boxH)
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w <= 0 || h <= 0) return
            if (!initialized) {
                setDefaultRect(w, h)
                initialized = true
                onInteraction(false, currentRect, false)
            } else {
                clampRectIntoView()
                onInteraction(false, currentRect, isCurrentlyFullScreen())
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!initialized) return

            val viewW = width.toFloat()
            val viewH = height.toFloat()
            val isFull = isCurrentlyFullScreen()
            val cornerR = if (isFull) 0f else boxCornerRadius

            // Redupkan layar di luar kotak
            dimPath.reset()
            dimPath.addRect(0f, 0f, viewW, viewH, Path.Direction.CW)
            if (cornerR > 0f) {
                dimPath.addRoundRect(currentRect, cornerR, cornerR, Path.Direction.CCW)
            } else {
                dimPath.addRect(currentRect, Path.Direction.CCW)
            }
            canvas.drawPath(dimPath, dimPaint)

            // Garis bantu 3x3 halus saat sedang digeser/diubah ukuran (bila diaktifkan pengguna)
            if (showGrid && activeHandle != Handle.NONE) {
                val thirdW = currentRect.width() / 3f
                val thirdH = currentRect.height() / 3f
                canvas.drawLine(currentRect.left + thirdW, currentRect.top, currentRect.left + thirdW, currentRect.bottom, gridPaint)
                canvas.drawLine(currentRect.left + thirdW * 2, currentRect.top, currentRect.left + thirdW * 2, currentRect.bottom, gridPaint)
                canvas.drawLine(currentRect.left, currentRect.top + thirdH, currentRect.right, currentRect.top + thirdH, gridPaint)
                canvas.drawLine(currentRect.left, currentRect.top + thirdH * 2, currentRect.right, currentRect.top + thirdH * 2, gridPaint)
            }

            // Garis tepi kotak scan (sedikit masuk ke dalam jika menyentuh tepi layar agar tidak terpotong)
            drawBorderRect.set(
                currentRect.left.coerceAtLeast(borderStrokeHalf),
                currentRect.top.coerceAtLeast(borderStrokeHalf),
                currentRect.right.coerceAtMost(viewW - borderStrokeHalf),
                currentRect.bottom.coerceAtMost(viewH - borderStrokeHalf),
            )
            if (cornerR > 0f) {
                canvas.drawRoundRect(drawBorderRect, cornerR, cornerR, borderPaint)
            } else {
                canvas.drawRect(drawBorderRect, borderPaint)
            }

            // Siku sudut mint tebal
            val l = currentRect.left.coerceAtLeast(cornerStrokeHalf)
            val t = currentRect.top.coerceAtLeast(cornerStrokeHalf)
            val r = currentRect.right.coerceAtMost(viewW - cornerStrokeHalf)
            val b = currentRect.bottom.coerceAtMost(viewH - cornerStrokeHalf)
            val cLen = cornerLen.coerceAtMost((r - l) / 3f).coerceAtMost((b - t) / 3f)
            // TL
            canvas.drawLine(l, t + cLen, l, t, cornerAccentPaint)
            canvas.drawLine(l, t, l + cLen, t, cornerAccentPaint)
            // TR
            canvas.drawLine(r - cLen, t, r, t, cornerAccentPaint)
            canvas.drawLine(r, t, r, t + cLen, cornerAccentPaint)
            // BL
            canvas.drawLine(l, b - cLen, l, b, cornerAccentPaint)
            canvas.drawLine(l, b, l + cLen, b, cornerAccentPaint)
            // BR
            canvas.drawLine(r - cLen, b, r, b, cornerAccentPaint)
            canvas.drawLine(r, b - cLen, r, b, cornerAccentPaint)

            // Gambar 8 titik kontrol tanpa alokasi array di onDraw (dijaga tetap utuh saat di tepi layar)
            val midX = (currentRect.left + currentRect.right) / 2f
            val midY = (currentRect.top + currentRect.bottom) / 2f
            drawHandle(canvas, currentRect.left, currentRect.top, viewW, viewH)
            drawHandle(canvas, midX, currentRect.top, viewW, viewH)
            drawHandle(canvas, currentRect.right, currentRect.top, viewW, viewH)
            drawHandle(canvas, currentRect.left, midY, viewW, viewH)
            drawHandle(canvas, currentRect.right, midY, viewW, viewH)
            drawHandle(canvas, currentRect.left, currentRect.bottom, viewW, viewH)
            drawHandle(canvas, midX, currentRect.bottom, viewW, viewH)
            drawHandle(canvas, currentRect.right, currentRect.bottom, viewW, viewH)

            if (showDimensions) {
                // Label dimensi piksel: otomatis masuk ke dalam kotak bila mendekati tepi atas layar
                val dimLabel = "${currentRect.width().roundToInt()} × ${currentRect.height().roundToInt()} px"
                val textW = badgeTextPaint.measureText(dimLabel)
                val halfBadgeW = textW / 2f + badgePadHPx
                val badgeCenterX = midX.coerceIn(
                    halfBadgeW + badgeEdgePadPx,
                    (viewW - halfBadgeW - badgeEdgePadPx).coerceAtLeast(halfBadgeW + badgeEdgePadPx),
                )
                val outsideTop = currentRect.top - badgeMarginPx - badgeHeightPx
                val badgeTop = if (outsideTop >= badgeEdgePadPx) {
                    outsideTop
                } else {
                    (currentRect.top + badgeMarginPx).coerceAtMost((viewH - badgeHeightPx - badgeEdgePadPx).coerceAtLeast(badgeEdgePadPx))
                }
                val badgeBottom = badgeTop + badgeHeightPx
                badgeRect.set(
                    badgeCenterX - halfBadgeW,
                    badgeTop,
                    badgeCenterX + halfBadgeW,
                    badgeBottom,
                )
                canvas.drawRoundRect(badgeRect, badgeHeightPx / 2f, badgeHeightPx / 2f, badgeBgPaint)
                canvas.drawText(
                    dimLabel,
                    badgeCenterX,
                    badgeTop + badgeHeightPx * 0.68f,
                    badgeTextPaint,
                )
            }
        }

        private fun drawHandle(canvas: Canvas, px: Float, py: Float, viewW: Float, viewH: Float) {
            val inset = handleRadius + handleStrokeHalf
            val cx = px.coerceIn(inset, (viewW - inset).coerceAtLeast(inset))
            val cy = py.coerceIn(inset, (viewH - inset).coerceAtLeast(inset))
            canvas.drawCircle(cx, cy, handleRadius, handleFillPaint)
            canvas.drawCircle(cx, cy, handleRadius, handleStrokePaint)
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    activeHandle = hitTestHandle(event.x, event.y)
                    lastX = event.x
                    lastY = event.y
                    if (activeHandle != Handle.NONE) {
                        onInteraction(true, currentRect, isCurrentlyFullScreen())
                    }
                    invalidate()
                    return activeHandle != Handle.NONE
                }

                MotionEvent.ACTION_MOVE -> {
                    if (activeHandle == Handle.NONE) return false
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    lastX = event.x
                    lastY = event.y
                    applyDrag(dx, dy)
                    onInteraction(true, currentRect, isCurrentlyFullScreen())
                    invalidate()
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    activeHandle = Handle.NONE
                    onInteraction(false, currentRect, isCurrentlyFullScreen())
                    performClick()
                    invalidate()
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    activeHandle = Handle.NONE
                    onInteraction(false, currentRect, isCurrentlyFullScreen())
                    invalidate()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun hitTestHandle(x: Float, y: Float): Handle {
            val l = currentRect.left
            val t = currentRect.top
            val r = currentRect.right
            val b = currentRect.bottom
            val midX = (l + r) / 2f
            val midY = (t + b) / 2f

            fun near(px: Float, py: Float): Boolean = hypot(x - px, y - py) <= touchSlopHandle

            return when {
                near(l, t) -> Handle.TOP_LEFT
                near(r, t) -> Handle.TOP_RIGHT
                near(l, b) -> Handle.BOTTOM_LEFT
                near(r, b) -> Handle.BOTTOM_RIGHT
                near(midX, t) -> Handle.TOP_CENTER
                near(midX, b) -> Handle.BOTTOM_CENTER
                near(l, midY) -> Handle.MIDDLE_LEFT
                near(r, midY) -> Handle.MIDDLE_RIGHT
                currentRect.contains(x, y) -> Handle.MOVE
                else -> Handle.NONE
            }
        }

        private fun applyDrag(dx: Float, dy: Float) {
            // Seluruh area layar 0..width dan 0..height dapat dijangkau tanpa margin batas.
            val minLeft = 0f
            val minTop = 0f
            val maxRight = width.toFloat().coerceAtLeast(minBoxW)
            val maxBottom = height.toFloat().coerceAtLeast(minBoxH)

            when (activeHandle) {
                Handle.MOVE -> {
                    var shiftX = dx
                    var shiftY = dy
                    if (currentRect.left + shiftX < minLeft) shiftX = minLeft - currentRect.left
                    if (currentRect.right + shiftX > maxRight) shiftX = maxRight - currentRect.right
                    if (currentRect.top + shiftY < minTop) shiftY = minTop - currentRect.top
                    if (currentRect.bottom + shiftY > maxBottom) shiftY = maxBottom - currentRect.bottom
                    currentRect.offset(shiftX, shiftY)
                }

                Handle.TOP_LEFT -> {
                    currentRect.left = (currentRect.left + dx).coerceIn(minLeft, currentRect.right - minBoxW)
                    currentRect.top = (currentRect.top + dy).coerceIn(minTop, currentRect.bottom - minBoxH)
                }

                Handle.TOP_CENTER -> {
                    currentRect.top = (currentRect.top + dy).coerceIn(minTop, currentRect.bottom - minBoxH)
                }

                Handle.TOP_RIGHT -> {
                    currentRect.right = (currentRect.right + dx).coerceIn(currentRect.left + minBoxW, maxRight)
                    currentRect.top = (currentRect.top + dy).coerceIn(minTop, currentRect.bottom - minBoxH)
                }

                Handle.MIDDLE_LEFT -> {
                    currentRect.left = (currentRect.left + dx).coerceIn(minLeft, currentRect.right - minBoxW)
                }

                Handle.MIDDLE_RIGHT -> {
                    currentRect.right = (currentRect.right + dx).coerceIn(currentRect.left + minBoxW, maxRight)
                }

                Handle.BOTTOM_LEFT -> {
                    currentRect.left = (currentRect.left + dx).coerceIn(minLeft, currentRect.right - minBoxW)
                    currentRect.bottom = (currentRect.bottom + dy).coerceIn(currentRect.top + minBoxH, maxBottom)
                }

                Handle.BOTTOM_CENTER -> {
                    currentRect.bottom = (currentRect.bottom + dy).coerceIn(currentRect.top + minBoxH, maxBottom)
                }

                Handle.BOTTOM_RIGHT -> {
                    currentRect.right = (currentRect.right + dx).coerceIn(currentRect.left + minBoxW, maxRight)
                    currentRect.bottom = (currentRect.bottom + dy).coerceIn(currentRect.top + minBoxH, maxBottom)
                }

                Handle.NONE -> Unit
            }

            if (abs(currentRect.width()) < minBoxW) {
                currentRect.right = (currentRect.left + minBoxW).coerceAtMost(maxRight)
            }
            if (abs(currentRect.height()) < minBoxH) {
                currentRect.bottom = (currentRect.top + minBoxH).coerceAtMost(maxBottom)
            }
        }
    }
}
