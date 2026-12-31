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
import android.widget.ScrollView
import android.widget.TextView
import com.example.data.AiProvider
import com.example.data.AiProviderCatalog
import com.example.data.EdgeSide
import com.example.data.PanelSettings
import com.example.data.ScanTarget
import kotlin.math.abs

/**
 * Pegangan tipis di tepi layar + panel cepat bergaya Control Center dengan animasi halus.
 * Menampilkan alat scan inti dan daftar AI pilihan pengguna (Claude, DeepSeek, ChatGPT, dll. + Kustom).
 * Seluruh tampilan memakai WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY.
 */
class EdgePanelController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onSelectTarget: (ScanTarget) -> Unit,
    private val onOpenAiHub: () -> Unit,
    private val onOpenGames: () -> Unit,
    private val onOpenSettings: () -> Unit,
) {
    private var settings = PanelSettings()
    private var pinnedAiProviders: List<AiProvider> = AiProviderCatalog.builtInProviders.filter { it.enabledInPanel }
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

    fun applyAiProviders(providers: List<AiProvider>) {
        pinnedAiProviders = providers.filter { it.enabledInPanel }
    }

    fun applyAppearance() {
        val view = handleView as? FrameLayout ?: return
        val pill = view.getChildAt(0) ?: return
        stylePill(pill)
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
            contentDescription = "Pegangan Panel Hafid"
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
        val appearance = OverlayUiHelper.CURRENT_APPEARANCE
        val handleColor = OverlayUiHelper.COLOR_HANDLE
        val isRight = settings.side == EdgeSide.RIGHT
        val r = when (appearance.handleStyle) {
            com.example.data.HandleStyle.FLAT -> OverlayUiHelper.dpF(context, 2f)
            com.example.data.HandleStyle.PILL,
            com.example.data.HandleStyle.GLOW,
            -> OverlayUiHelper.dpF(context, settings.handleWidthDp / 2f)
        }
        val strokeColor = when (appearance.handleStyle) {
            com.example.data.HandleStyle.FLAT -> null
            com.example.data.HandleStyle.PILL -> Color.argb(120, 255, 255, 255)
            com.example.data.HandleStyle.GLOW -> Color.argb(230, 255, 255, 255)
        }
        val strokeWidth = when (appearance.handleStyle) {
            com.example.data.HandleStyle.FLAT -> 0
            com.example.data.HandleStyle.PILL -> OverlayUiHelper.dp(context, 0.8f)
            com.example.data.HandleStyle.GLOW -> OverlayUiHelper.dp(context, 1.8f)
        }
        pill.alpha = settings.handleAlpha
        pill.elevation = if (appearance.handleStyle == com.example.data.HandleStyle.GLOW) {
            OverlayUiHelper.dpF(context, 8f)
        } else {
            0f
        }
        pill.background = if (isRight) {
            OverlayUiHelper.roundedRadiiBox(
                fillColor = handleColor,
                topLeft = r,
                topRight = 0f,
                bottomRight = 0f,
                bottomLeft = r,
                strokeColor = strokeColor,
                strokeWidthPx = strokeWidth,
            )
        } else {
            OverlayUiHelper.roundedRadiiBox(
                fillColor = handleColor,
                topLeft = 0f,
                topRight = r,
                bottomRight = r,
                bottomLeft = 0f,
                strokeColor = strokeColor,
                strokeWidthPx = strokeWidth,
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

        val panelRadius = OverlayUiHelper.dpF(
            context,
            (OverlayUiHelper.CURRENT_APPEARANCE.cornerRadiusDp * 1.25f).coerceIn(10f, 36f),
        )
        val panelCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = OverlayUiHelper.dp(context, 12f)
            setPadding(pad, pad, pad, pad)
            isClickable = true
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE,
                cornerRadiusPx = panelRadius,
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 1.2f),
            )
            elevation = OverlayUiHelper.dpF(context, 12f)
        }

        panelCard.addView(
            TextView(context).apply {
                text = "Hafid"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 12.5f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
                setPadding(0, OverlayUiHelper.dp(context, 2f), 0, OverlayUiHelper.dp(context, 8f))
            },
        )

        val coreActions = listOf(
            PanelButtonSpec(
                label = "Scan Google",
                accentColor = OverlayUiHelper.COLOR_CYAN,
                iconRes = android.R.drawable.ic_menu_search,
            ) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.Google)
            },
            PanelButtonSpec(
                label = "Scan Teks",
                accentColor = OverlayUiHelper.COLOR_MINT,
                iconRes = android.R.drawable.ic_menu_edit,
            ) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.CopyShare)
            },
            PanelButtonSpec(
                label = "Google AI",
                accentColor = OverlayUiHelper.COLOR_VIOLET,
                iconRes = android.R.drawable.ic_menu_compass,
            ) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.GoogleAi)
            },
        )

        val aiActions = pinnedAiProviders.map { provider ->
            PanelButtonSpec(
                label = provider.shortLabel,
                accentColor = provider.accentArgb,
                badgeText = provider.badgeText,
            ) {
                closePanel(animated = false)
                onSelectTarget(ScanTarget.Ai(provider))
            }
        }

        val footerActions = listOf(
            PanelButtonSpec(
                label = "Game Mini",
                accentColor = 0xFF34A853.toInt(),
                badgeText = "GM",
            ) {
                closePanel(animated = false)
                onOpenGames()
            },
            PanelButtonSpec(
                label = "Kelola AI",
                accentColor = OverlayUiHelper.COLOR_CYAN,
                iconRes = android.R.drawable.ic_menu_add,
            ) {
                closePanel(animated = false)
                onOpenAiHub()
            },
            PanelButtonSpec(
                label = "Pengaturan",
                accentColor = OverlayUiHelper.COLOR_TEXT_SECONDARY,
                iconRes = android.R.drawable.ic_menu_preferences,
            ) {
                closePanel(animated = false)
                onOpenSettings()
            },
        )

        val allItemsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        coreActions.forEachIndexed { idx, spec ->
            addPanelRow(allItemsContainer, spec, bottomGap = if (idx < coreActions.lastIndex) 7f else 10f)
        }

        if (aiActions.isNotEmpty()) {
            allItemsContainer.addView(
                TextView(context).apply {
                    text = "DAFTAR AI"
                    setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                    textSize = 10f
                    paint.isFakeBoldText = true
                    setPadding(OverlayUiHelper.dp(context, 4f), 0, 0, OverlayUiHelper.dp(context, 5f))
                },
            )
            aiActions.forEachIndexed { idx, spec ->
                addPanelRow(allItemsContainer, spec, bottomGap = if (idx < aiActions.lastIndex) 7f else 10f)
            }
        }

        footerActions.forEachIndexed { idx, spec ->
            addPanelRow(allItemsContainer, spec, bottomGap = if (idx < footerActions.lastIndex) 7f else 0f)
        }

        val size = OverlayUiHelper.screenSize(windowManager)
        val scrollContainer = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            addView(allItemsContainer)
        }
        val maxPanelContentHeight = (size.y * 0.68f).toInt()
        panelCard.addView(
            scrollContainer,
            LinearLayout.LayoutParams(
                OverlayUiHelper.dp(context, 174f),
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                height = LinearLayout.LayoutParams.WRAP_CONTENT
            },
        )

        // Batasi tinggi agar panel tetap nyaman discroll bila pengguna menyematkan banyak AI.
        val panelLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = (if (isRight) Gravity.END else Gravity.START) or Gravity.TOP
            marginEnd = if (isRight) OverlayUiHelper.dp(context, 12f) else 0
            marginStart = if (!isRight) OverlayUiHelper.dp(context, 12f) else 0
            val estimatedTop = (size.y * (settings.verticalPosition - 0.28f)).toInt()
            topMargin = estimatedTop.coerceIn(
                OverlayUiHelper.dp(context, 56f),
                (size.y - maxPanelContentHeight - OverlayUiHelper.dp(context, 48f)).coerceAtLeast(56),
            )
        }
        scrim.addView(panelCard, panelLp)
        panelCard.post {
            val maxCardH = (size.y * 0.72f).toInt()
            if (panelCard.height > maxCardH) {
                panelCard.layoutParams = (panelCard.layoutParams as FrameLayout.LayoutParams).apply {
                    height = maxCardH
                }
            }
        }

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

    private fun addPanelRow(parent: LinearLayout, spec: PanelButtonSpec, bottomGap: Float) {
        parent.addView(
            buildActionButton(spec),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                if (bottomGap > 0f) {
                    bottomMargin = OverlayUiHelper.dp(context, bottomGap)
                }
            },
        )
    }

    private fun buildActionButton(spec: PanelButtonSpec): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = OverlayUiHelper.dp(context, 48f)
            val padH = OverlayUiHelper.dp(context, 10f)
            val padV = OverlayUiHelper.dp(context, 7f)
            setPadding(padH, padV, padH, padV)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_CARD,
                cornerRadiusPx = OverlayUiHelper.dpF(context, 15f),
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 0.8f),
            )
            setOnClickListener { spec.onClick() }

            val iconBadge = FrameLayout(context).apply {
                background = OverlayUiHelper.roundedBox(
                    fillColor = Color.argb(38, Color.red(spec.accentColor), Color.green(spec.accentColor), Color.blue(spec.accentColor)),
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 10f),
                )
                if (spec.badgeText != null) {
                    addView(
                        TextView(context).apply {
                            text = spec.badgeText
                            setTextColor(spec.accentColor)
                            textSize = 11f
                            paint.isFakeBoldText = true
                            gravity = Gravity.CENTER
                        },
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER,
                        ),
                    )
                } else if (spec.iconRes != null) {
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
                    maxLines = 1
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
        val label: String,
        val accentColor: Int,
        val iconRes: Int? = null,
        val badgeText: String? = null,
        val onClick: () -> Unit,
    )
}
