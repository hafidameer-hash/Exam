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
    private val onConfirm: (RectF) -> Unit,
    private val onCancel: () -> Unit,
) : FrameLayout(context) {

    private val cropView = CropCanvasView(context)
    private val bottomBar: LinearLayout

    init {
        addView(
            cropView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )

        // Header chip di bagian atas layar
        val headerChip = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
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
                    text = "Geser kotak atau tarik 8 titik tepi"
                    setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                    textSize = 11.5f
                },
            )
        }
        addView(
            headerChip,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = OverlayUiHelper.dp(context, 48f)
            },
        )

        // Bar tombol Cari Tahu & Batal di bawah layar
        bottomBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            val padH = OverlayUiHelper.dp(context, 12f)
            val padV = OverlayUiHelper.dp(context, 10f)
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
                textSize = 14f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                minHeight = OverlayUiHelper.dp(context, 48f)
                minWidth = OverlayUiHelper.dp(context, 96f)
                val bPadH = OverlayUiHelper.dp(context, 20f)
                setPadding(bPadH, 0, bPadH, 0)
                background = OverlayUiHelper.roundedBox(
                    fillColor = OverlayUiHelper.COLOR_CARD_HIGH,
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 24f),
                )
                setOnClickListener { onCancel() }
            }

            val confirmBtn = TextView(context).apply {
                text = "Cari Tahu"
                setTextColor(OverlayUiHelper.COLOR_DARK_TEXT)
                textSize = 14f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                minHeight = OverlayUiHelper.dp(context, 48f)
                minWidth = OverlayUiHelper.dp(context, 128f)
                val bPadH = OverlayUiHelper.dp(context, 24f)
                setPadding(bPadH, 0, bPadH, 0)
                background = OverlayUiHelper.roundedBox(
                    fillColor = OverlayUiHelper.COLOR_CYAN,
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 24f),
                )
                setOnClickListener {
                    onConfirm(RectF(cropView.currentRect))
                }
            }

            addView(
                cancelBtn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = OverlayUiHelper.dp(context, 10f) },
            )
            addView(confirmBtn)
        }

        addView(
            bottomBar,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = OverlayUiHelper.dp(context, 56f)
            },
        )
    }

    private class CropCanvasView(context: Context) : View(context) {
        private enum class Handle {
            NONE, MOVE,
            TOP_LEFT, TOP_CENTER, TOP_RIGHT,
            MIDDLE_LEFT, MIDDLE_RIGHT,
            BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT,
        }

        val currentRect = RectF()
        private var initialized = false
        private var activeHandle = Handle.NONE
        private var lastX = 0f
        private var lastY = 0f

        private val minBoxW = OverlayUiHelper.dpF(context, 72f)
        private val minBoxH = OverlayUiHelper.dpF(context, 52f)
        private val touchSlopHandle = OverlayUiHelper.dpF(context, 28f)
        private val handleRadius = OverlayUiHelper.dpF(context, 7.5f)
        private val cornerLen = OverlayUiHelper.dpF(context, 22f)
        private val safeTop = OverlayUiHelper.dpF(context, 112f)
        private val safeBottom = OverlayUiHelper.dpF(context, 132f)
        private val safeSide = OverlayUiHelper.dpF(context, 12f)

        private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(156, 4, 8, 16)
            style = Paint.Style.FILL
        }
        private val dimPath = Path().apply { fillType = Path.FillType.EVEN_ODD }

        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OverlayUiHelper.COLOR_CYAN
            style = Paint.Style.STROKE
            strokeWidth = OverlayUiHelper.dpF(context, 2.2f)
        }
        private val cornerAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OverlayUiHelper.COLOR_MINT
            style = Paint.Style.STROKE
            strokeWidth = OverlayUiHelper.dpF(context, 4f)
            strokeCap = Paint.Cap.ROUND
        }
        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 34, 211, 238)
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
            color = Color.argb(215, 11, 17, 32)
            style = Paint.Style.FILL
        }
        private val badgeRect = RectF()
        private val badgePadHPx = OverlayUiHelper.dpF(context, 10f)
        private val badgeHeightPx = OverlayUiHelper.dpF(context, 22f)
        private val badgeMarginPx = OverlayUiHelper.dpF(context, 12f)
        private val badgeSafeGapPx = OverlayUiHelper.dpF(context, 4f)

        private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OverlayUiHelper.COLOR_CYAN
            textSize = OverlayUiHelper.dpF(context, 11f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w > 0 && h > 0 && !initialized) {
                val boxW = w * 0.78f
                val boxH = (h * 0.24f).coerceAtLeast(minBoxH * 2f)
                val left = (w - boxW) / 2f
                val top = (h - boxH) / 2f
                currentRect.set(left, top, left + boxW, top + boxH)
                initialized = true
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!initialized) return

            // Redupkan layar di luar kotak
            dimPath.reset()
            dimPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
            dimPath.addRoundRect(
                currentRect,
                OverlayUiHelper.dpF(context, 10f),
                OverlayUiHelper.dpF(context, 10f),
                Path.Direction.CCW,
            )
            canvas.drawPath(dimPath, dimPaint)

            // Garis bantu 3x3 halus saat sedang digeser/diubah ukuran
            if (activeHandle != Handle.NONE) {
                val thirdW = currentRect.width() / 3f
                val thirdH = currentRect.height() / 3f
                canvas.drawLine(currentRect.left + thirdW, currentRect.top, currentRect.left + thirdW, currentRect.bottom, gridPaint)
                canvas.drawLine(currentRect.left + thirdW * 2, currentRect.top, currentRect.left + thirdW * 2, currentRect.bottom, gridPaint)
                canvas.drawLine(currentRect.left, currentRect.top + thirdH, currentRect.right, currentRect.top + thirdH, gridPaint)
                canvas.drawLine(currentRect.left, currentRect.top + thirdH * 2, currentRect.right, currentRect.top + thirdH * 2, gridPaint)
            }

            // Garis tepi kotak scan
            canvas.drawRoundRect(
                currentRect,
                OverlayUiHelper.dpF(context, 10f),
                OverlayUiHelper.dpF(context, 10f),
                borderPaint,
            )

            // Siku sudut mint tebal
            val l = currentRect.left
            val t = currentRect.top
            val r = currentRect.right
            val b = currentRect.bottom
            val cLen = cornerLen.coerceAtMost(currentRect.width() / 3f).coerceAtMost(currentRect.height() / 3f)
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

            // Gambar 8 titik kontrol tanpa alokasi array di onDraw
            val midX = (l + r) / 2f
            val midY = (t + b) / 2f
            drawHandle(canvas, l, t)
            drawHandle(canvas, midX, t)
            drawHandle(canvas, r, t)
            drawHandle(canvas, l, midY)
            drawHandle(canvas, r, midY)
            drawHandle(canvas, l, b)
            drawHandle(canvas, midX, b)
            drawHandle(canvas, r, b)

            // Label dimensi piksel di atas kotak
            val dimLabel = "${currentRect.width().roundToInt()} × ${currentRect.height().roundToInt()} px"
            val textW = badgeTextPaint.measureText(dimLabel)
            val badgeBottom = (t - badgeMarginPx).coerceAtLeast(safeTop - badgeSafeGapPx)
            val badgeTop = badgeBottom - badgeHeightPx
            badgeRect.set(
                midX - textW / 2f - badgePadHPx,
                badgeTop,
                midX + textW / 2f + badgePadHPx,
                badgeBottom,
            )
            canvas.drawRoundRect(badgeRect, badgeHeightPx / 2f, badgeHeightPx / 2f, badgeBgPaint)
            canvas.drawText(
                dimLabel,
                midX,
                badgeTop + badgeHeightPx * 0.68f,
                badgeTextPaint,
            )
        }

        private fun drawHandle(canvas: Canvas, px: Float, py: Float) {
            canvas.drawCircle(px, py, handleRadius, handleFillPaint)
            canvas.drawCircle(px, py, handleRadius, handleStrokePaint)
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
                    invalidate()
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    activeHandle = Handle.NONE
                    performClick()
                    invalidate()
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    activeHandle = Handle.NONE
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
            val maxRight = (width - safeSide).coerceAtLeast(minBoxW)
            val maxBottom = (height - safeBottom).coerceAtLeast(safeTop + minBoxH)

            when (activeHandle) {
                Handle.MOVE -> {
                    var shiftX = dx
                    var shiftY = dy
                    if (currentRect.left + shiftX < safeSide) shiftX = safeSide - currentRect.left
                    if (currentRect.right + shiftX > maxRight) shiftX = maxRight - currentRect.right
                    if (currentRect.top + shiftY < safeTop) shiftY = safeTop - currentRect.top
                    if (currentRect.bottom + shiftY > maxBottom) shiftY = maxBottom - currentRect.bottom
                    currentRect.offset(shiftX, shiftY)
                }

                Handle.TOP_LEFT -> {
                    currentRect.left = (currentRect.left + dx).coerceIn(safeSide, currentRect.right - minBoxW)
                    currentRect.top = (currentRect.top + dy).coerceIn(safeTop, currentRect.bottom - minBoxH)
                }

                Handle.TOP_CENTER -> {
                    currentRect.top = (currentRect.top + dy).coerceIn(safeTop, currentRect.bottom - minBoxH)
                }

                Handle.TOP_RIGHT -> {
                    currentRect.right = (currentRect.right + dx).coerceIn(currentRect.left + minBoxW, maxRight)
                    currentRect.top = (currentRect.top + dy).coerceIn(safeTop, currentRect.bottom - minBoxH)
                }

                Handle.MIDDLE_LEFT -> {
                    currentRect.left = (currentRect.left + dx).coerceIn(safeSide, currentRect.right - minBoxW)
                }

                Handle.MIDDLE_RIGHT -> {
                    currentRect.right = (currentRect.right + dx).coerceIn(currentRect.left + minBoxW, maxRight)
                }

                Handle.BOTTOM_LEFT -> {
                    currentRect.left = (currentRect.left + dx).coerceIn(safeSide, currentRect.right - minBoxW)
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

            // Jaga validitas arah koordinat
            if (abs(currentRect.width()) < minBoxW) {
                currentRect.right = (currentRect.left + minBoxW).coerceAtMost(maxRight)
            }
        }
    }
}
