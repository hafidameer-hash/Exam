package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.data.EdgeSide
import com.example.data.PanelSettings
import com.example.data.ScanTarget
import kotlin.math.abs

/**
 * Pegangan tipis di tepi layar + panel cepat bergaya Control Center dengan animasi halus.
 * Seluruh tampilan memakai WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY.
 */
class EdgePanelController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onSelectTarget: (ScanTarget) -> Unit,
    private val onOpenSettings: () -> Unit,
) {
    private var settings = PanelSettings()
    private var handleView: View? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var panelScrimView: FrameLayout? = null
    private var isTemporarilyHidden = false

    fun applySettings(newSettings: PanelSettings) {
        settings = newSettings
        if (isTemporarilyHidden || !settings.handleVisible) {
            removeHandle()
            return
        }
        if (handleView == null) {
            addHandle()
        } else {
            updateHandleLayout()
        }
    }

    fun setTemporarilyHidden(hidden: Boolean) {
        isTemporarilyHidden = hidden
        if (hidden) {
            closePanel(animated = false)
            removeHandle()
        } else if (settings.handleVisible) {
            addHandle()
        }
    }

    fun onConfigurationChanged() {
        if (handleView != null) {
            updateHandleLayout()
        }
        if (panelScrimView != null) {
            closePanel(animated = false)
        }
    }

    fun openPanelPreview() {
        if (panelScrimView == null) {
            showPanel()
        }
    }

    fun destroy() {
        closePanel(animated = false)
        removeHandle()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addHandle() {
        if (handleView != null) return
        val size = OverlayUiHelper.screenSize(windowManager)
        val touchWidth = OverlayUiHelper.dp(context, (settings.handleWidthDp + 16).coerceAtLeast(24).toFloat())
        val heightPx = OverlayUiHelper.dp(context, settings.handleHeightDp.toFloat())
        val yPx = ((size.y - heightPx) * settings.verticalPosition).toInt()
            .coerceIn(OverlayUiHelper.dp(context, 48f), (size.y - heightPx - OverlayUiHelper.dp(context, 48f)).coerceAtLeast(0))

        val pill = View(context)
        val container = FrameLayout(context).apply {
            contentDescription = "Pegangan Panel ScanMelayang"
            addView(pill, buildPillLayoutParams())
            stylePill(pill)
        }

        var downX = 0f
        var downY = 0f
        var triggered = false
        val swipeThreshold = OverlayUiHelper.dpF(context, 22f)

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    triggered = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!triggered) {
                        val dx = event.rawX - downX
                        val swipedInward = if (settings.side == EdgeSide.RIGHT) {
                            dx <= -swipeThreshold
                        } else {
                            dx >= swipeThreshold
                        }
                        if (swipedInward) {
                            triggered = true
                            showPanel()
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val moveDist = abs(event.rawX - downX) + abs(event.rawY - downY)
                    if (!triggered && moveDist < swipeThreshold) {
                        showPanel()
                    }
                    true
                }

                else -> false
            }
        }

        val params = WindowManager.LayoutParams(
            touchWidth,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = (if (settings.side == EdgeSide.RIGHT) Gravity.END else Gravity.START) or Gravity.TOP
            x = 0
            y = yPx
        }

        runCatching {
            windowManager.addView(container, params)
            handleView = container
            handleParams = params
        }
    }

    private fun updateHandleLayout() {
        val view = handleView as? FrameLayout ?: return
        val params = handleParams ?: return
        val size = OverlayUiHelper.screenSize(windowManager)
        val heightPx = OverlayUiHelper.dp(context, settings.handleHeightDp.toFloat())
        val touchWidth = OverlayUiHelper.dp(context, (settings.handleWidthDp + 16).coerceAtLeast(24).toFloat())
        val yPx = ((size.y - heightPx) * settings.verticalPosition).toInt()
            .coerceIn(OverlayUiHelper.dp(context, 48f), (size.y - heightPx - OverlayUiHelper.dp(context, 48f)).coerceAtLeast(0))

        params.width = touchWidth
        params.height = heightPx
        params.gravity = (if (settings.side == EdgeSide.RIGHT) Gravity.END else Gravity.START) or Gravity.TOP
        params.y = yPx

        val pill = view.getChildAt(0)
        if (pill != null) {
            pill.layoutParams = buildPillLayoutParams()
            stylePill(pill)
        }

        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun buildPillLayoutParams(): FrameLayout.LayoutParams {
        val pillWidth = OverlayUiHelper.dp(context, settings.handleWidthDp.toFloat())
        val heightPx = OverlayUiHelper.dp(context, settings.handleHeightDp.toFloat())
        return FrameLayout.LayoutParams(pillWidth, heightPx).apply {
            gravity = (if (settings.side == EdgeSide.RIGHT) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
        }
    }

    private fun stylePill(pill: View) {
        val r = OverlayUiHelper.dpF(context, settings.handleWidthDp / 2f)
        val isRight = settings.side == EdgeSide.RIGHT
        pill.alpha = settings.handleAlpha
        pill.background = if (isRight) {
            OverlayUiHelper.roundedRadiiBox(
                fillColor = OverlayUiHelper.COLOR_CYAN,
                topLeft = r,
                topRight = 0f,
                bottomRight = 0f,
                bottomLeft = r,
                strokeColor = Color.argb(120, 255, 255, 255),
                strokeWidthPx = OverlayUiHelper.dp(context, 0.8f),
            )
        } else {
            OverlayUiHelper.roundedRadiiBox(
                fillColor = OverlayUiHelper.COLOR_CYAN,
                topLeft = 0f,
                topRight = r,
                bottomRight = r,
                bottomLeft = 0f,
                strokeColor = Color.argb(120, 255, 255, 255),
                strokeWidthPx = OverlayUiHelper.dp(context, 0.8f),
            )
        }
    }

    private fun removeHandle() {
        val view = handleView ?: return
        runCatching { windowManager.removeView(view) }
        handleView = null
        handleParams = null
    }

    private fun showPanel() {
        if (panelScrimView != null) return
        val isRight = settings.side == EdgeSide.RIGHT

        val scrim = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(105, 3, 7, 15))
            setOnClickListener { closePanel(animated = true) }
        }

        val panelCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = OverlayUiHelper.dp(context, 14f)
            setPadding(pad, pad, pad, pad)
            isClickable = true
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 28f),
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 1.2f),
            )
            elevation = OverlayUiHelper.dpF(context, 12f)
        }

        // Judul kecil panel
        panelCard.addView(
            TextView(context).apply {
                text = "ScanMelayang"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 12.5f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                setPadding(0, OverlayUiHelper.dp(context, 2f), 0, OverlayUiHelper.dp(context, 10f))
            },
        )

        val actions = listOf(
            PanelButtonSpec(android.R.drawable.ic_menu_search, "Scan Google", OverlayUiHelper.COLOR_CYAN) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.GOOGLE)
            },
            PanelButtonSpec(android.R.drawable.ic_menu_edit, "Scan Teks", OverlayUiHelper.COLOR_MINT) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.COPY_SHARE)
            },
            PanelButtonSpec(android.R.drawable.ic_menu_compass, "Google AI", OverlayUiHelper.COLOR_VIOLET) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.GOOGLE_AI)
            },
            PanelButtonSpec(android.R.drawable.ic_menu_send, "ChatGPT", OverlayUiHelper.COLOR_MINT) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.CHATGPT)
            },
            PanelButtonSpec(android.R.drawable.ic_menu_info_details, "AI Gemini", OverlayUiHelper.COLOR_CYAN) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.GEMINI_AI)
            },
            PanelButtonSpec(android.R.drawable.ic_menu_preferences, "Pengaturan", OverlayUiHelper.COLOR_TEXT_SECONDARY) {
                closePanel(animated = false)
                onOpenSettings()
            },
        )

        actions.forEachIndexed { index, spec ->
            val row = buildActionButton(spec)
            panelCard.addView(
                row,
                LinearLayout.LayoutParams(
                    OverlayUiHelper.dp(context, 168f),
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply {
                    if (index < actions.lastIndex) {
                        bottomMargin = OverlayUiHelper.dp(context, 8f)
                    }
                },
            )
        }

        val size = OverlayUiHelper.screenSize(windowManager)
        val panelLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = (if (isRight) Gravity.END else Gravity.START) or Gravity.TOP
            marginEnd = if (isRight) OverlayUiHelper.dp(context, 12f) else 0
            marginStart = if (!isRight) OverlayUiHelper.dp(context, 12f) else 0
            topMargin = (size.y * (settings.verticalPosition - 0.24f)).toInt()
                .coerceIn(OverlayUiHelper.dp(context, 72f), (size.y - OverlayUiHelper.dp(context, 420f)).coerceAtLeast(72))
        }
        scrim.addView(panelCard, panelLp)

        val scrimParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )

        runCatching {
            windowManager.addView(scrim, scrimParams)
            panelScrimView = scrim

            // Animasi masuk halus dari tepi layar
            val startOffset = if (isRight) OverlayUiHelper.dpF(context, 180f) else -OverlayUiHelper.dpF(context, 180f)
            panelCard.translationX = startOffset
            panelCard.alpha = 0f
            scrim.alpha = 0f
            scrim.animate().alpha(1f).setDuration(180L).start()
            panelCard.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(240L)
                .setInterpolator(DecelerateInterpolator(2.2f))
                .start()
        }
    }

    private fun buildActionButton(spec: PanelButtonSpec): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = OverlayUiHelper.dp(context, 48f)
            val padH = OverlayUiHelper.dp(context, 12f)
            val padV = OverlayUiHelper.dp(context, 8f)
            setPadding(padH, padV, padH, padV)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_CARD,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 16f),
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 0.8f),
            )
            setOnClickListener { spec.onClick() }

            val iconBadge = FrameLayout(context).apply {
                background = OverlayUiHelper.roundedBox(
                    fillColor = Color.argb(40, Color.red(spec.accentColor), Color.green(spec.accentColor), Color.blue(spec.accentColor)),
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 10f),
                )
                val icon = ImageView(context).apply {
                    setImageResource(spec.iconRes)
                    setColorFilter(spec.accentColor)
                    contentDescription = spec.label
                }
                addView(
                    icon,
                    FrameLayout.LayoutParams(
                        OverlayUiHelper.dp(context, 18f),
                        OverlayUiHelper.dp(context, 18f),
                        Gravity.CENTER,
                    ),
                )
            }

            addView(
                iconBadge,
                LinearLayout.LayoutParams(
                    OverlayUiHelper.dp(context, 32f),
                    OverlayUiHelper.dp(context, 32f),
                ).apply { marginEnd = OverlayUiHelper.dp(context, 10f) },
            )
            addView(
                TextView(context).apply {
                    text = spec.label
                    setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
                    textSize = 13f
                    paint.isFakeBoldText = true
                },
            )
        }

    private fun closePanel(animated: Boolean) {
        val scrim = panelScrimView ?: return
        panelScrimView = null
        if (!animated) {
            runCatching { windowManager.removeView(scrim) }
            return
        }
        val isRight = settings.side == EdgeSide.RIGHT
        val card = scrim.getChildAt(0)
        val endOffset = if (isRight) OverlayUiHelper.dpF(context, 180f) else -OverlayUiHelper.dpF(context, 180f)
        card?.animate()?.translationX(endOffset)?.alpha(0f)?.setDuration(160L)?.start()
        scrim.animate()
            .alpha(0f)
            .setDuration(170L)
            .withEndAction { runCatching { windowManager.removeView(scrim) } }
            .start()
    }

    private data class PanelButtonSpec(
        val iconRes: Int,
        val label: String,
        val accentColor: Int,
        val onClick: () -> Unit,
    )
}
