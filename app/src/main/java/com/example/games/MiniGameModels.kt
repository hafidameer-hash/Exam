package com.example.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.View
import com.example.service.OverlayUiHelper
import org.json.JSONObject

enum class GameCategory(val label: String) {
    ALL("Semua"),
    ARCADE("Arcade"),
    PUZZLE("Puzzle"),
    REFLEX("Refleks"),
    CLASSIC("Klasik"),
}

data class MiniGameInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: GameCategory,
    val accentArgb: Int,
    val badge: String,
    val higherIsBetter: Boolean = true,
    val scoreUnit: String = "",
)

object MiniGameCatalog {
    val allGames: List<MiniGameInfo> = listOf(
        // === ARCADE (6) ===
        MiniGameInfo("snake", "Snake", "Makan apel & hindari menabrak dinding", GameCategory.ARCADE, 0xFF34A853.toInt(), "SN"),
        MiniGameInfo("flappy", "Flappy Jump", "Ketuk layar untuk terbang melewati pipa", GameCategory.ARCADE, 0xFF4285F4.toInt(), "FJ"),
        MiniGameInfo("breakout", "Breakout", "Geser pemantul untuk hancurkan balok", GameCategory.ARCADE, 0xFFEA4335.toInt(), "BR"),
        MiniGameInfo("pong", "Pong Solo", "Pertahankan bola melawan paddle bot", GameCategory.ARCADE, 0xFF6F4E37.toInt(), "PG"),
        MiniGameInfo("dodge", "Dodge Blocks", "Hindari balok jatuh dari atas", GameCategory.ARCADE, 0xFFE37400.toInt(), "DB"),
        MiniGameInfo("catch", "Catch Stars", "Tangkap bintang & hindari bom merah", GameCategory.ARCADE, 0xFFF9AB00.toInt(), "CS"),

        // === PUZZLE (6) ===
        MiniGameInfo("g2048", "2048", "Geser & gabung angka sampai 2048", GameCategory.PUZZLE, 0xFFE8710A.toInt(), "2K"),
        MiniGameInfo("tictactoe", "Tic-Tac-Toe", "Lawan AI cerdas X vs O", GameCategory.PUZZLE, 0xFF4285F4.toInt(), "XO"),
        MiniGameInfo("memory", "Memory Match", "Cocokkan 8 pasang kartu simbol", GameCategory.PUZZLE, 0xFF9334E6.toInt(), "MM", higherIsBetter = false, scoreUnit = " lkh"),
        MiniGameInfo("minesweeper", "Minesweeper", "Temukan petak aman tanpa ranjau", GameCategory.PUZZLE, 0xFF34A853.toInt(), "MS"),
        MiniGameInfo("slide15", "Slide 15", "Susun angka 1–15 berurutan", GameCategory.PUZZLE, 0xFF00897B.toInt(), "15", higherIsBetter = false, scoreUnit = " lkh"),
        MiniGameInfo("lightsout", "Lights Out", "Matikan seluruh lampu di papan 5×5", GameCategory.PUZZLE, 0xFFFBBC05.toInt(), "LO", higherIsBetter = false, scoreUnit = " lkh"),

        // === REFLEKS (6) ===
        MiniGameInfo("reaction", "Reaction Test", "Ketuk secepatnya saat layar hijau", GameCategory.REFLEX, 0xFF34A853.toInt(), "RT", higherIsBetter = false, scoreUnit = " ms"),
        MiniGameInfo("whack", "Whack-a-Mole", "Pukul tikus yang muncul selama 30 dtk", GameCategory.REFLEX, 0xFF8C5835.toInt(), "WM"),
        MiniGameInfo("taprush", "Tap Rush", "Ketuk secepat mungkin selama 10 dtk", GameCategory.REFLEX, 0xFFEA4335.toInt(), "TR"),
        MiniGameInfo("colormatch", "Color Match", "Cek warna tinta vs nama warna (Stroop)", GameCategory.REFLEX, 0xFF4285F4.toInt(), "CM"),
        MiniGameInfo("pianotiles", "Piano Tiles", "Ketuk ubin hitam sebelum lewat bawah", GameCategory.REFLEX, 0xFF3C4043.toInt(), "PT"),
        MiniGameInfo("aim", "Aim Target", "Tembak lingkaran target dalam 25 dtk", GameCategory.REFLEX, 0xFFD93025.toInt(), "AT"),

        // === KLASIK (6) ===
        MiniGameInfo("simon", "Simon Says", "Ingat & ulangi urutan warna lampu", GameCategory.CLASSIC, 0xFF4285F4.toInt(), "SS"),
        MiniGameInfo("connect4", "Connect Four", "Susun 4 koin sejajar lawan bot", GameCategory.CLASSIC, 0xFFEA4335.toInt(), "C4"),
        MiniGameInfo("hangman", "Hangman", "Tebak kata bahasa Indonesia", GameCategory.CLASSIC, 0xFF6F4E37.toInt(), "HM"),
        MiniGameInfo("mathblitz", "Math Blitz", "Hitung cepat (+, −, ×) dalam 30 dtk", GameCategory.CLASSIC, 0xFF00897B.toInt(), "MB"),
        MiniGameInfo("rps", "Suit RPS", "Batu Gunting Kertas beruntun vs bot", GameCategory.CLASSIC, 0xFF8C5835.toInt(), "BG"),
        MiniGameInfo("guessnumber", "Tebak Angka", "Tebak angka rahasia 1–100", GameCategory.CLASSIC, 0xFF1A73E8.toInt(), "TA", higherIsBetter = false, scoreUnit = " cb"),
    )

    fun byId(id: String): MiniGameInfo? = allGames.firstOrNull { it.id == id }
}

object GameScoreHelper {
    fun encode(scores: Map<String, Int>): String {
        val obj = JSONObject()
        scores.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun decode(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optInt(key, 0))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun isBetterScore(candidate: Int, currentBest: Int?, higherIsBetter: Boolean): Boolean {
        if (candidate <= 0) return false
        if (currentBest == null || currentBest <= 0) return true
        return if (higherIsBetter) candidate > currentBest else candidate < currentBest
    }

    fun formatScore(game: MiniGameInfo, score: Int): String = "$score${game.scoreUnit}"
}

/**
 * Basis ringan berbasis Android View + Canvas untuk semua mini game.
 * Berjalan mulus di dalam jendela mengambang (`TYPE_ACCESSIBILITY_OVERLAY`) maupun di dalam Compose (`AndroidView`).
 */
abstract class GameHostView(
    context: Context,
    val gameInfo: MiniGameInfo,
) : View(context) {

    var onScoreChanged: ((score: Int, statusText: String) -> Unit)? = null
    var onGameOver: ((finalScore: Int, won: Boolean) -> Unit)? = null

    protected val mainHandler = Handler(Looper.getMainLooper())
    protected var currentScore: Int = 0
    protected var isPaused: Boolean = false
    protected var isGameOverState: Boolean = false

    protected val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    protected val tempRect = RectF()

    protected val colorBg: Int get() = OverlayUiHelper.COLOR_SURFACE_SOLID
    protected val colorCard: Int get() = OverlayUiHelper.COLOR_CARD
    protected val colorCardHigh: Int get() = OverlayUiHelper.COLOR_CARD_HIGH
    protected val colorBorder: Int get() = OverlayUiHelper.COLOR_BORDER
    protected val colorText: Int get() = OverlayUiHelper.COLOR_TEXT_PRIMARY
    protected val colorSubText: Int get() = OverlayUiHelper.COLOR_TEXT_SECONDARY
    protected val colorAccent: Int get() = gameInfo.accentArgb

    protected fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    protected fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

    protected fun notifyScore(score: Int, status: String = "") {
        currentScore = score
        onScoreChanged?.invoke(score, status)
    }

    protected fun triggerGameOver(finalScore: Int, won: Boolean = false) {
        currentScore = finalScore
        isGameOverState = true
        onScoreChanged?.invoke(finalScore, if (won) "Menang!" else "Selesai")
        onGameOver?.invoke(finalScore, won)
        invalidate()
    }

    protected fun drawOverlayBanner(
        canvas: Canvas,
        title: String,
        subtitle: String,
        hint: String = "Ketuk untuk main lagi",
        accent: Int = colorAccent,
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(175, 24, 18, 14)
        canvas.drawRect(0f, 0f, w, h, paint)

        val cardW = (w * 0.84f).coerceAtMost(dp(260f))
        val cardH = dp(126f)
        tempRect.set((w - cardW) / 2f, (h - cardH) / 2f, (w + cardW) / 2f, (h + cardH) / 2f)
        paint.color = colorBg
        canvas.drawRoundRect(tempRect, dp(20f), dp(20f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(2f)
        paint.color = accent
        canvas.drawRoundRect(tempRect, dp(20f), dp(20f), paint)

        textPaint.color = accent
        textPaint.textSize = sp(19f)
        canvas.drawText(title, w / 2f, tempRect.top + dp(38f), textPaint)

        textPaint.color = colorText
        textPaint.textSize = sp(14f)
        canvas.drawText(subtitle, w / 2f, tempRect.top + dp(68f), textPaint)

        textPaint.color = colorSubText
        textPaint.textSize = sp(12f)
        canvas.drawText(hint, w / 2f, tempRect.top + dp(100f), textPaint)
    }

    abstract fun restartGame()

    open fun pauseGame() {
        isPaused = true
    }

    open fun resumeGame() {
        isPaused = false
    }

    open fun cleanup() {
        mainHandler.removeCallbacksAndMessages(null)
    }

    override fun onDetachedFromWindow() {
        cleanup()
        super.onDetachedFromWindow()
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
