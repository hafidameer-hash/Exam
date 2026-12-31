package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.data.ScanPreferencesRepository
import com.example.games.GameCategory
import com.example.games.GameHostView
import com.example.games.GameScoreHelper
import com.example.games.MiniGameCatalog
import com.example.games.MiniGameFactory
import com.example.games.MiniGameInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Jendela Mini Game mengambang (`TYPE_ACCESSIBILITY_OVERLAY`) dengan 24 game asli offline:
 * - Pindah bebas via bar atas
 * - Ubah ukuran dari sudut kanan bawah
 * - Perkecil menjadi gelembung mengambang (otomatis menjeda game)
 * - Slider transparansi 30%–100%
 * - Pemilih 24 game langsung di dalam jendela mengambang
 * - Simpan skor terbaik ke DataStore otomatis
 */
class FloatingGameController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val preferencesRepository: ScanPreferencesRepository,
    private val scope: CoroutineScope,
) {
    private var rootWindow: FrameLayout? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var bubbleView: FrameLayout? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var titleText: TextView? = null
    private var scoreBar: LinearLayout? = null
    private var scoreText: TextView? = null
    private var bestText: TextView? = null
    private var opacityRow: LinearLayout? = null
    private var contentContainer: FrameLayout? = null
    private var activeGameView: GameHostView? = null

    private var currentGame: MiniGameInfo? = null
    private var highScores: Map<String, Int> = emptyMap()
    private var selectedCategory: GameCategory = GameCategory.ALL
    private var windowAlpha = 0.98f
    private var isMinimized = false
    private var isVisible = false

    fun applyHighScores(scores: Map<String, Int>) {
        highScores = scores
        updateBestLabel()
    }

    fun show(gameId: String? = null): Boolean {
        val targetGame = gameId?.let { MiniGameCatalog.byId(it) }
        if (isMinimized) {
            removeBubble()
            isMinimized = false
        }
        if (rootWindow == null) {
            if (!buildWindow()) return false
        } else {
            rootWindow?.visibility = View.VISIBLE
            rootWindow?.alpha = windowAlpha
        }
        isVisible = true
        if (targetGame != null) {
            openGame(targetGame)
        } else {
            showGamePicker()
        }
        return true
    }

    fun setTemporarilyHidden(hidden: Boolean) {
        if (!isVisible && !isMinimized) return
        rootWindow?.visibility = if (hidden || isMinimized) View.GONE else View.VISIBLE
        bubbleView?.visibility = if (hidden || !isMinimized) View.GONE else View.VISIBLE
        if (hidden) activeGameView?.pauseGame() else if (!isMinimized) activeGameView?.resumeGame()
    }

    fun onConfigurationChanged() {
        val win = rootWindow ?: return
        val params = windowParams ?: return
        val screen = OverlayUiHelper.screenSize(windowManager)
        params.width = params.width.coerceIn(OverlayUiHelper.dp(context, 240f), (screen.x * 0.95f).toInt())
        params.height = params.height.coerceIn(OverlayUiHelper.dp(context, 280f), (screen.y * 0.82f).toInt())
        params.x = params.x.coerceIn(0, (screen.x - params.width).coerceAtLeast(0))
        params.y = params.y.coerceIn(
            OverlayUiHelper.dp(context, 24f),
            (screen.y - params.height - OverlayUiHelper.dp(context, 24f)).coerceAtLeast(24),
        )
        runCatching { windowManager.updateViewLayout(win, params) }
    }

    fun close() {
        isVisible = false
        isMinimized = false
        removeBubble()
        activeGameView?.cleanup()
        activeGameView = null
        currentGame = null
        val win = rootWindow
        rootWindow = null
        windowParams = null
        titleText = null
        scoreBar = null
        scoreText = null
        bestText = null
        opacityRow = null
        contentContainer = null
        win?.let { runCatching { windowManager.removeView(it) } }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildWindow(): Boolean {
        val screen = OverlayUiHelper.screenSize(windowManager)
        val widthPx = OverlayUiHelper.dp(context, 316f)
            .coerceIn(OverlayUiHelper.dp(context, 250f), (screen.x * 0.94f).toInt())
        val heightPx = OverlayUiHelper.dp(context, 420f)
            .coerceIn(OverlayUiHelper.dp(context, 300f), (screen.y * 0.78f).toInt())

        val cornerPx = OverlayUiHelper.dpF(
            context,
            OverlayUiHelper.CURRENT_APPEARANCE.cornerRadiusDp.toFloat().coerceIn(10f, 28f),
        )

        val frame = FrameLayout(context).apply {
            alpha = windowAlpha
            elevation = OverlayUiHelper.dpF(context, 16f)
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE_SOLID,
                cornerRadiusPx = cornerPx,
                strokeColor = OverlayUiHelper.COLOR_BORDER,
                strokeWidthPx = OverlayUiHelper.dp(context, 1.4f),
            )
        }

        val rootCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        // === TOP BAR ===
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
            val ph = OverlayUiHelper.dp(context, 6f)
            setPadding(ph, OverlayUiHelper.dp(context, 4f), ph, OverlayUiHelper.dp(context, 4f))
        }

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
                LinearLayout.LayoutParams(OverlayUiHelper.dp(context, 4f), OverlayUiHelper.dp(context, 20f)).apply {
                    marginEnd = OverlayUiHelper.dp(context, 8f)
                },
            )
            titleText = TextView(context).apply {
                text = "Game Mini (${MiniGameCatalog.allGames.size})"
                setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
                textSize = 12.5f
                paint.isFakeBoldText = true
                maxLines = 1
            }
            addView(titleText)
        }
        topBar.addView(titleArea, LinearLayout.LayoutParams(0, OverlayUiHelper.dp(context, 40f), 1f))

        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_sort_by_size, "Pilih game") {
            showGamePicker()
        })
        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_rotate, "Ulangi game") {
            activeGameView?.restartGame()
        })
        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_view, "Atur transparansi") {
            opacityRow?.let { it.isVisible = !it.isVisible }
        })
        topBar.addView(makeTopIcon(android.R.drawable.arrow_down_float, "Perkecil ke gelembung") {
            minimizeToBubble()
        })
        topBar.addView(makeTopIcon(android.R.drawable.ic_menu_close_clear_cancel, "Tutup game") {
            close()
        })
        attachWindowDrag(topBar)
        rootCol.addView(topBar)

        // === OPACITY SLIDER ===
        opacityRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setBackgroundColor(OverlayUiHelper.COLOR_CARD_HIGH)
            val ph = OverlayUiHelper.dp(context, 12f)
            val pv = OverlayUiHelper.dp(context, 6f)
            setPadding(ph, pv, ph, pv)
            val pct = TextView(context).apply {
                text = "${(windowAlpha * 100).toInt()}%"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 11.5f
                paint.isFakeBoldText = true
                minWidth = OverlayUiHelper.dp(context, 38f)
            }
            val seek = SeekBar(context).apply {
                max = 70
                progress = ((windowAlpha * 100).toInt() - 30).coerceIn(0, 70)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                        windowAlpha = (30 + progress) / 100f
                        frame.alpha = windowAlpha
                        pct.text = "${30 + progress}%"
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                    override fun onStopTrackingTouch(sb: SeekBar?) = Unit
                })
            }
            addView(
                TextView(context).apply {
                    text = "Transparansi"
                    setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                    textSize = 11f
                    setPadding(0, 0, OverlayUiHelper.dp(context, 8f), 0)
                },
            )
            addView(seek, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(pct)
        }
        rootCol.addView(opacityRow)

        // === SCORE BAR ===
        scoreBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setBackgroundColor(OverlayUiHelper.COLOR_CARD_HIGH)
            val ph = OverlayUiHelper.dp(context, 12f)
            val pv = OverlayUiHelper.dp(context, 5f)
            setPadding(ph, pv, ph, pv)
            scoreText = TextView(context).apply {
                text = "Skor: 0"
                setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
                textSize = 11.5f
                paint.isFakeBoldText = true
            }
            bestText = TextView(context).apply {
                text = "Terbaik: —"
                setTextColor(OverlayUiHelper.COLOR_CYAN)
                textSize = 11.5f
                paint.isFakeBoldText = true
            }
            addView(scoreText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(bestText)
        }
        rootCol.addView(scoreBar)

        // === GAME / PICKER CONTAINER ===
        contentContainer = FrameLayout(context)
        rootCol.addView(
            contentContainer,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )

        // === BOTTOM BAR WITH RESIZE GRIP ===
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
            setPadding(OverlayUiHelper.dp(context, 12f), 0, OverlayUiHelper.dp(context, 2f), 0)
        }
        bottomBar.addView(
            TextView(context).apply {
                text = "Geser bar atas • Tarik sudut kanan"
                setTextColor(OverlayUiHelper.COLOR_TEXT_SECONDARY)
                textSize = 10.5f
                maxLines = 1
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )

        val resizeHandle = FrameLayout(context).apply {
            contentDescription = "Ubah ukuran jendela game"
            addView(
                View(context).apply {
                    background = OverlayUiHelper.roundedBox(
                        fillColor = OverlayUiHelper.COLOR_CYAN,
                        cornerRadiusPx = OverlayUiHelper.dpF(context, 4f),
                    )
                    rotation = -45f
                },
                FrameLayout.LayoutParams(OverlayUiHelper.dp(context, 16f), OverlayUiHelper.dp(context, 4f), Gravity.CENTER),
            )
        }
        attachResizeDrag(resizeHandle)
        bottomBar.addView(
            resizeHandle,
            LinearLayout.LayoutParams(OverlayUiHelper.dp(context, 40f), OverlayUiHelper.dp(context, 36f)),
        )
        rootCol.addView(bottomBar)

        frame.addView(rootCol, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ((screen.x - widthPx) / 2).coerceAtLeast(0)
            y = ((screen.y - heightPx) / 2).coerceAtLeast(OverlayUiHelper.dp(context, 36f))
        }

        return runCatching {
            windowManager.addView(frame, params)
            rootWindow = frame
            windowParams = params
        }.isSuccess
    }

    private fun openGame(info: MiniGameInfo) {
        val container = contentContainer ?: return
        activeGameView?.cleanup()
        activeGameView = null
        container.removeAllViews()

        currentGame = info
        titleText?.text = info.title
        scoreBar?.visibility = View.VISIBLE
        scoreText?.text = "Skor: 0"
        updateBestLabel()

        val gameView = MiniGameFactory.createGameView(context, info).apply {
            onScoreChanged = { score, status ->
                val base = "Skor: ${GameScoreHelper.formatScore(info, score)}"
                scoreText?.text = if (status.isNotBlank()) "$base • $status" else base
            }
            onGameOver = { finalScore, _ ->
                if (GameScoreHelper.isBetterScore(finalScore, highScores[info.id], info.higherIsBetter)) {
                    scope.launch {
                        preferencesRepository.saveGameHighScore(info.id, finalScore, info.higherIsBetter)
                    }
                }
            }
        }
        activeGameView = gameView
        container.addView(
            gameView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
    }

    private fun showGamePicker() {
        val container = contentContainer ?: return
        activeGameView?.cleanup()
        activeGameView = null
        currentGame = null
        container.removeAllViews()

        titleText?.text = "Pilih Game (${MiniGameCatalog.allGames.size})"
        scoreBar?.visibility = View.GONE

        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = OverlayUiHelper.dp(context, 10f)
            setPadding(pad, pad, pad, pad)
        }

        // Category chips row
        val chipRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        GameCategory.entries.forEachIndexed { idx, cat ->
            val selected = cat == selectedCategory
            val chip = TextView(context).apply {
                text = cat.label
                textSize = 11f
                paint.isFakeBoldText = true
                setTextColor(if (selected) OverlayUiHelper.COLOR_DARK_TEXT else OverlayUiHelper.COLOR_TEXT_PRIMARY)
                val ph = OverlayUiHelper.dp(context, 12f)
                val pv = OverlayUiHelper.dp(context, 6f)
                setPadding(ph, pv, ph, pv)
                background = OverlayUiHelper.roundedBox(
                    fillColor = if (selected) OverlayUiHelper.COLOR_CYAN else OverlayUiHelper.COLOR_CARD_HIGH,
                    cornerRadiusPx = OverlayUiHelper.dpF(context, 14f),
                )
                setOnClickListener {
                    selectedCategory = cat
                    showGamePicker()
                }
            }
            chipRow.addView(
                chip,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (idx < GameCategory.entries.lastIndex) marginEnd = OverlayUiHelper.dp(context, 6f)
                },
            )
        }
        wrapper.addView(
            HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(chipRow)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = OverlayUiHelper.dp(context, 10f)
            },
        )

        val games = if (selectedCategory == GameCategory.ALL) {
            MiniGameCatalog.allGames
        } else {
            MiniGameCatalog.allGames.filter { it.category == selectedCategory }
        }

        // 2-column compact game grid inside ScrollView
        val gridCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        games.chunked(2).forEach { pair ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            pair.forEachIndexed { i, game ->
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = OverlayUiHelper.dp(context, 52f)
                    val p = OverlayUiHelper.dp(context, 8f)
                    setPadding(p, p, p, p)
                    background = OverlayUiHelper.roundedBox(
                        fillColor = OverlayUiHelper.COLOR_CARD,
                        cornerRadiusPx = OverlayUiHelper.dpF(context, 13f),
                        strokeColor = OverlayUiHelper.COLOR_BORDER,
                        strokeWidthPx = OverlayUiHelper.dp(context, 0.8f),
                    )
                    setOnClickListener { openGame(game) }

                    val badge = TextView(context).apply {
                        text = game.badge
                        setTextColor(game.accentArgb)
                        textSize = 11f
                        paint.isFakeBoldText = true
                        gravity = Gravity.CENTER
                        background = OverlayUiHelper.roundedBox(
                            fillColor = Color.argb(38, Color.red(game.accentArgb), Color.green(game.accentArgb), Color.blue(game.accentArgb)),
                            cornerRadiusPx = OverlayUiHelper.dpF(context, 9f),
                        )
                    }
                    addView(badge, LinearLayout.LayoutParams(OverlayUiHelper.dp(context, 30f), OverlayUiHelper.dp(context, 30f)).apply {
                        marginEnd = OverlayUiHelper.dp(context, 8f)
                    })

                    val textCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                    textCol.addView(
                        TextView(context).apply {
                            text = game.title
                            setTextColor(OverlayUiHelper.COLOR_TEXT_PRIMARY)
                            textSize = 11.5f
                            paint.isFakeBoldText = true
                            maxLines = 1
                        },
                    )
                    val best = highScores[game.id]
                    if (best != null && best > 0) {
                        textCol.addView(
                            TextView(context).apply {
                                text = "Best ${GameScoreHelper.formatScore(game, best)}"
                                setTextColor(game.accentArgb)
                                textSize = 9.5f
                                maxLines = 1
                            },
                        )
                    }
                    addView(textCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                }
                row.addView(
                    card,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (i == 0) marginEnd = OverlayUiHelper.dp(context, 6f)
                    },
                )
            }
            if (pair.size == 1) {
                row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            }
            gridCol.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = OverlayUiHelper.dp(context, 7f)
                },
            )
        }
        wrapper.addView(
            ScrollView(context).apply { addView(gridCol) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )

        container.addView(
            wrapper,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
    }

    private fun updateBestLabel() {
        val g = currentGame ?: return
        val best = highScores[g.id]
        bestText?.text = if (best != null && best > 0) {
            "Terbaik: ${GameScoreHelper.formatScore(g, best)}"
        } else {
            "Terbaik: —"
        }
    }

    private fun makeTopIcon(iconRes: Int, description: String, onClick: () -> Unit): ImageButton =
        ImageButton(context).apply {
            setImageResource(iconRes)
            contentDescription = description
            setColorFilter(OverlayUiHelper.COLOR_TEXT_PRIMARY)
            background = null
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val pad = OverlayUiHelper.dp(context, 6f)
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams(OverlayUiHelper.dp(context, 32f), OverlayUiHelper.dp(context, 34f))
            setOnClickListener { onClick() }
        }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachWindowDrag(handle: View) {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        handle.setOnTouchListener { _, event ->
            val win = rootWindow ?: return@setOnTouchListener false
            val params = windowParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val screen = OverlayUiHelper.screenSize(windowManager)
                    params.x = (startX + (event.rawX - downX).toInt()).coerceIn(0, (screen.x - params.width).coerceAtLeast(0))
                    params.y = (startY + (event.rawY - downY).toInt()).coerceIn(
                        OverlayUiHelper.dp(context, 24f),
                        (screen.y - params.height - OverlayUiHelper.dp(context, 24f)).coerceAtLeast(24),
                    )
                    runCatching { windowManager.updateViewLayout(win, params) }
                    true
                }
                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachResizeDrag(handle: View) {
        var downX = 0f
        var downY = 0f
        var startW = 0
        var startH = 0
        handle.setOnTouchListener { _, event ->
            val win = rootWindow ?: return@setOnTouchListener false
            val params = windowParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startW = params.width
                    startH = params.height
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val screen = OverlayUiHelper.screenSize(windowManager)
                    val maxW = (screen.x - params.x).coerceAtLeast(OverlayUiHelper.dp(context, 240f))
                    val maxH = (screen.y - params.y - OverlayUiHelper.dp(context, 24f)).coerceAtLeast(OverlayUiHelper.dp(context, 280f))
                    params.width = (startW + (event.rawX - downX).toInt()).coerceIn(OverlayUiHelper.dp(context, 240f), maxW)
                    params.height = (startH + (event.rawY - downY).toInt()).coerceIn(OverlayUiHelper.dp(context, 280f), maxH)
                    runCatching { windowManager.updateViewLayout(win, params) }
                    true
                }
                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun minimizeToBubble() {
        if (isMinimized) return
        activeGameView?.pauseGame()
        rootWindow?.visibility = View.GONE
        isMinimized = true

        val size = OverlayUiHelper.dp(context, 52f)
        val bubble = FrameLayout(context).apply {
            contentDescription = "Buka kembali jendela Game Mini Hafid"
            background = OverlayUiHelper.roundedBox(
                fillColor = OverlayUiHelper.COLOR_SURFACE_SOLID,
                cornerRadiusPx = size / 2f,
                strokeColor = 0xFF34A853.toInt(),
                strokeWidthPx = OverlayUiHelper.dp(context, 2.2f),
            )
            elevation = OverlayUiHelper.dpF(context, 12f)
            addView(
                TextView(context).apply {
                    text = "GM"
                    setTextColor(0xFF34A853.toInt())
                    textSize = 13f
                    paint.isFakeBoldText = true
                    gravity = Gravity.CENTER
                },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
            )
        }
        val screen = OverlayUiHelper.screenSize(windowManager)
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = OverlayUiHelper.dp(context, 14f)
            y = (screen.y * 0.45f).toInt()
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        val slop = OverlayUiHelper.dpF(context, 10f)
        bubble.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val cur = OverlayUiHelper.screenSize(windowManager)
                    params.x = (startX + (event.rawX - downX).toInt()).coerceIn(0, (cur.x - size).coerceAtLeast(0))
                    params.y = (startY + (event.rawY - downY).toInt()).coerceIn(
                        OverlayUiHelper.dp(context, 24f),
                        (cur.y - size - OverlayUiHelper.dp(context, 24f)).coerceAtLeast(24),
                    )
                    runCatching { windowManager.updateViewLayout(bubble, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(event.rawX - downX) + abs(event.rawY - downY) < slop) {
                        removeBubble()
                        isMinimized = false
                        rootWindow?.visibility = View.VISIBLE
                        activeGameView?.resumeGame()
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
        val v = bubbleView ?: return
        runCatching { windowManager.removeView(v) }
        bubbleView = null
        bubbleParams = null
    }
}
