package com.example.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** 7. 2048 — Geser papan 4×4 untuk menggabung angka */
@SuppressLint("ViewConstructor")
class Game2048View(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val grid = Array(4) { IntArray(4) }
    private var downX = 0f
    private var downY = 0f

    init {
        restartGame()
    }

    override fun restartGame() {
        for (r in 0..3) grid[r].fill(0)
        isGameOverState = false
        addRandomTile()
        addRandomTile()
        notifyScore(0, "Geser ke 4 arah")
        invalidate()
    }

    private fun addRandomTile() {
        val empty = mutableListOf<Pair<Int, Int>>()
        for (r in 0..3) for (c in 0..3) if (grid[r][c] == 0) empty.add(r to c)
        if (empty.isEmpty()) return
        val (r, c) = empty.random()
        grid[r][c] = if (Random.nextFloat() < 0.9f) 2 else 4
    }

    private fun slideLine(line: IntArray): Pair<IntArray, Int> {
        val filtered = line.filter { it != 0 }.toMutableList()
        var gained = 0
        val out = mutableListOf<Int>()
        var i = 0
        while (i < filtered.size) {
            if (i + 1 < filtered.size && filtered[i] == filtered[i + 1]) {
                val merged = filtered[i] * 2
                out.add(merged)
                gained += merged
                i += 2
            } else {
                out.add(filtered[i])
                i++
            }
        }
        while (out.size < 4) out.add(0)
        return out.toIntArray() to gained
    }

    private fun move(dx: Int, dy: Int) {
        var moved = false
        var gainedTotal = 0
        if (dx != 0) {
            for (r in 0..3) {
                val orig = grid[r].copyOf()
                val line = if (dx < 0) orig else orig.reversedArray()
                val (res, g) = slideLine(line)
                val finalLine = if (dx < 0) res else res.reversedArray()
                if (!orig.contentEquals(finalLine)) {
                    moved = true
                    grid[r] = finalLine
                    gainedTotal += g
                }
            }
        } else {
            for (c in 0..3) {
                val orig = IntArray(4) { r -> grid[r][c] }
                val line = if (dy < 0) orig else orig.reversedArray()
                val (res, g) = slideLine(line)
                val finalLine = if (dy < 0) res else res.reversedArray()
                if (!orig.contentEquals(finalLine)) {
                    moved = true
                    for (r in 0..3) grid[r][c] = finalLine[r]
                    gainedTotal += g
                }
            }
        }
        if (moved) {
            addRandomTile()
            notifyScore(currentScore + gainedTotal, "Maks ${grid.maxOf { it.max() }}")
            if (!canMove()) triggerGameOver(currentScore)
            invalidate()
        }
    }

    private fun canMove(): Boolean {
        for (r in 0..3) for (c in 0..3) {
            if (grid[r][c] == 0) return true
            if (c < 3 && grid[r][c] == grid[r][c + 1]) return true
            if (r < 3 && grid[r][c] == grid[r + 1][c]) return true
        }
        return false
    }

    private fun tileColor(value: Int): Int = when (value) {
        0 -> colorCardHigh
        2 -> 0xFFEEE4DA.toInt()
        4 -> 0xFFEDE0C8.toInt()
        8 -> 0xFFF2B179.toInt()
        16 -> 0xFFF59563.toInt()
        32 -> 0xFFF67C5F.toInt()
        64 -> 0xFFEA4335.toInt()
        128 -> 0xFFEDCF72.toInt()
        256 -> 0xFFFBBC05.toInt()
        512 -> 0xFF34A853.toInt()
        1024 -> 0xFF4285F4.toInt()
        else -> 0xFF6F4E37.toInt()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val boardSize = min(w, h) - dp(20f)
        val ox = (w - boardSize) / 2f
        val oy = (h - boardSize) / 2f
        val gap = dp(6f)
        val cell = (boardSize - gap * 5) / 4f

        paint.style = Paint.Style.FILL
        paint.color = colorBorder
        tempRect.set(ox, oy, ox + boardSize, oy + boardSize)
        canvas.drawRoundRect(tempRect, dp(14f), dp(14f), paint)

        for (r in 0..3) for (c in 0..3) {
            val v = grid[r][c]
            val l = ox + gap + c * (cell + gap)
            val t = oy + gap + r * (cell + gap)
            paint.color = tileColor(v)
            tempRect.set(l, t, l + cell, t + cell)
            canvas.drawRoundRect(tempRect, dp(9f), dp(9f), paint)
            if (v > 0) {
                textPaint.color = if (v <= 4) 0xFF2C1D14.toInt() else Color.WHITE
                textPaint.textSize = sp(if (v >= 1000) 14f else if (v >= 100) 17f else 20f)
                canvas.drawText(v.toString(), l + cell / 2f, t + cell / 2f + dp(7f), textPaint)
            }
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Mentok!", "Skor: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (isGameOverState) {
                    restartGame()
                    performClick()
                    return true
                }
                val dx = event.x - downX
                val dy = event.y - downY
                if (abs(dx) > dp(20f) || abs(dy) > dp(20f)) {
                    if (abs(dx) > abs(dy)) move(if (dx > 0) 1 else -1, 0)
                    else move(0, if (dy > 0) 1 else -1)
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

/** 8. Tic-Tac-Toe — X vs O melawan AI pintar */
@SuppressLint("ViewConstructor")
class TicTacToeGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val board = IntArray(9) // 0=empty, 1=X(player), 2=O(bot)
    private var winner = 0
    private var draw = false

    init {
        restartGame()
    }

    override fun restartGame() {
        board.fill(0)
        winner = 0
        draw = false
        isGameOverState = false
        notifyScore(currentScore, "Giliran Anda (X)")
        invalidate()
    }

    private fun checkWinner(): Int {
        val lines = arrayOf(
            intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
            intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
            intArrayOf(0, 4, 8), intArrayOf(2, 4, 6),
        )
        for (l in lines) {
            if (board[l[0]] != 0 && board[l[0]] == board[l[1]] && board[l[1]] == board[l[2]]) {
                return board[l[0]]
            }
        }
        return 0
    }

    private fun botMove() {
        // 1) Win if possible, 2) block player, 3) center, 4) random empty
        val empty = board.indices.filter { board[it] == 0 }
        if (empty.isEmpty()) return
        for (who in listOf(2, 1)) {
            for (idx in empty) {
                board[idx] = who
                val win = checkWinner() == who
                board[idx] = 0
                if (win) {
                    board[idx] = 2
                    return
                }
            }
        }
        if (board[4] == 0) {
            board[4] = 2
            return
        }
        board[empty.random()] = 2
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val size = min(w, h) - dp(28f)
        val ox = (w - size) / 2f
        val oy = (h - size) / 2f
        val cell = size / 3f

        paint.style = Paint.Style.FILL
        paint.color = colorCard
        tempRect.set(ox, oy, ox + size, oy + size)
        canvas.drawRoundRect(tempRect, dp(16f), dp(16f), paint)

        paint.style = Paint.Style.STROKE
        paint.color = colorBorder
        paint.strokeWidth = dp(2.5f)
        for (i in 1..2) {
            canvas.drawLine(ox + cell * i, oy + dp(8f), ox + cell * i, oy + size - dp(8f), paint)
            canvas.drawLine(ox + dp(8f), oy + cell * i, ox + size - dp(8f), oy + cell * i, paint)
        }

        for (i in 0..8) {
            val r = i / 3
            val c = i % 3
            val cx = ox + (c + 0.5f) * cell
            val cy = oy + (r + 0.5f) * cell
            if (board[i] == 1) {
                paint.color = 0xFF4285F4.toInt()
                paint.strokeWidth = dp(6f)
                val d = cell * 0.25f
                canvas.drawLine(cx - d, cy - d, cx + d, cy + d, paint)
                canvas.drawLine(cx + d, cy - d, cx - d, cy + d, paint)
            } else if (board[i] == 2) {
                paint.color = 0xFFEA4335.toInt()
                paint.strokeWidth = dp(6f)
                canvas.drawCircle(cx, cy, cell * 0.26f, paint)
            }
        }

        if (isGameOverState) {
            val title = when {
                winner == 1 -> "Anda Menang!"
                winner == 2 -> "Bot Menang"
                else -> "Seri!"
            }
            drawOverlayBanner(canvas, title, "Total Menang: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val size = min(width, height).toFloat() - dp(28f)
        val ox = (width - size) / 2f
        val oy = (height - size) / 2f
        val c = ((event.x - ox) / (size / 3f)).toInt()
        val r = ((event.y - oy) / (size / 3f)).toInt()
        if (c in 0..2 && r in 0..2) {
            val idx = r * 3 + c
            if (board[idx] == 0) {
                board[idx] = 1
                winner = checkWinner()
                if (winner == 1) {
                    notifyScore(currentScore + 1, "Menang!")
                    isGameOverState = true
                } else if (board.none { it == 0 }) {
                    draw = true
                    isGameOverState = true
                } else {
                    botMove()
                    winner = checkWinner()
                    if (winner == 2) {
                        isGameOverState = true
                    } else if (board.none { it == 0 }) {
                        draw = true
                        isGameOverState = true
                    }
                }
                invalidate()
                performClick()
            }
        }
        return true
    }
}

/** 9. Memory Match — 4×4 kartu pasangan simbol */
@SuppressLint("ViewConstructor")
class MemoryMatchGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val symbols = listOf("★", "♥", "◆", "●", "▲", "♣", "♠", "☀")
    private var cards = IntArray(16)
    private var revealed = BooleanArray(16)
    private var matched = BooleanArray(16)
    private var firstIdx = -1
    private var moves = 0
    private var locked = false

    init {
        restartGame()
    }

    override fun restartGame() {
        val deck = (symbols.indices.toList() + symbols.indices.toList()).shuffled()
        cards = deck.toIntArray()
        revealed.fill(false)
        matched.fill(false)
        firstIdx = -1
        moves = 0
        locked = false
        isGameOverState = false
        notifyScore(0, "Langkah: 0")
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val boardSize = min(w, h) - dp(20f)
        val ox = (w - boardSize) / 2f
        val oy = (h - boardSize) / 2f
        val gap = dp(6f)
        val cell = (boardSize - gap * 5) / 4f
        val colors = intArrayOf(
            0xFF4285F4.toInt(), 0xFFEA4335.toInt(), 0xFFFBBC05.toInt(), 0xFF34A853.toInt(),
            0xFF9334E6.toInt(), 0xFF00897B.toInt(), 0xFFE37400.toInt(), 0xFF6F4E37.toInt(),
        )

        for (i in 0..15) {
            val r = i / 4
            val c = i % 4
            val l = ox + gap + c * (cell + gap)
            val t = oy + gap + r * (cell + gap)
            tempRect.set(l, t, l + cell, t + cell)
            paint.style = Paint.Style.FILL
            if (revealed[i] || matched[i]) {
                val col = colors[cards[i] % colors.size]
                paint.color = if (matched[i]) Color.argb(60, Color.red(col), Color.green(col), Color.blue(col)) else colorCard
                canvas.drawRoundRect(tempRect, dp(10f), dp(10f), paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(2f)
                paint.color = col
                canvas.drawRoundRect(tempRect, dp(10f), dp(10f), paint)
                textPaint.color = col
                textPaint.textSize = sp(22f)
                canvas.drawText(symbols[cards[i]], l + cell / 2f, t + cell / 2f + dp(8f), textPaint)
            } else {
                paint.color = 0xFF6F4E37.toInt()
                canvas.drawRoundRect(tempRect, dp(10f), dp(10f), paint)
                textPaint.color = 0xFFFAF7F2.toInt()
                textPaint.textSize = sp(18f)
                canvas.drawText("?", l + cell / 2f, t + cell / 2f + dp(7f), textPaint)
            }
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Semua Cocok!", "Selesai dalam $moves langkah")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        if (locked) return true
        val boardSize = min(width, height).toFloat() - dp(20f)
        val ox = (width - boardSize) / 2f
        val oy = (height - boardSize) / 2f
        val gap = dp(6f)
        val cell = (boardSize - gap * 5) / 4f
        val c = ((event.x - ox - gap) / (cell + gap)).toInt()
        val r = ((event.y - oy - gap) / (cell + gap)).toInt()
        if (c !in 0..3 || r !in 0..3) return true
        val idx = r * 4 + c
        if (revealed[idx] || matched[idx]) return true

        revealed[idx] = true
        if (firstIdx == -1) {
            firstIdx = idx
            invalidate()
        } else {
            val prev = firstIdx
            firstIdx = -1
            moves++
            notifyScore(moves, "Langkah: $moves")
            if (cards[prev] == cards[idx]) {
                matched[prev] = true
                matched[idx] = true
                if (matched.all { it }) {
                    triggerGameOver(moves, won = true)
                }
            } else {
                locked = true
                mainHandler.postDelayed({
                    revealed[prev] = false
                    revealed[idx] = false
                    locked = false
                    invalidate()
                }, 550L)
            }
            invalidate()
        }
        performClick()
        return true
    }
}

/** 10. Minesweeper — Papan 7×7 dengan 8 ranjau */
@SuppressLint("ViewConstructor")
class MinesweeperGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val n = 7
    private val mineCount = 8
    private val mines = BooleanArray(n * n)
    private val opened = BooleanArray(n * n)
    private val flagged = BooleanArray(n * n)
    private val counts = IntArray(n * n)
    private var flagMode = false
    private var won = false

    init {
        restartGame()
    }

    override fun restartGame() {
        mines.fill(false)
        opened.fill(false)
        flagged.fill(false)
        counts.fill(0)
        won = false
        flagMode = false
        isGameOverState = false
        (0 until n * n).shuffled().take(mineCount).forEach { mines[it] = true }
        for (r in 0 until n) for (c in 0 until n) {
            if (mines[r * n + c]) continue
            var cnt = 0
            for (dr in -1..1) for (dc in -1..1) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until n && nc in 0 until n && mines[nr * n + nc]) cnt++
            }
            counts[r * n + c] = cnt
        }
        notifyScore(0, "Mode: Buka")
        invalidate()
    }

    private fun reveal(r: Int, c: Int) {
        if (r !in 0 until n || c !in 0 until n) return
        val idx = r * n + c
        if (opened[idx] || flagged[idx]) return
        opened[idx] = true
        if (mines[idx]) {
            opened.indices.forEach { if (mines[it]) opened[it] = true }
            triggerGameOver(currentScore, won = false)
            return
        }
        if (counts[idx] == 0) {
            for (dr in -1..1) for (dc in -1..1) reveal(r + dr, c + dc)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val topBar = dp(38f)
        val boardSize = min(w - dp(16f), h - topBar - dp(16f))
        val ox = (w - boardSize) / 2f
        val oy = topBar + (h - topBar - boardSize) / 2f
        val gap = dp(3f)
        val cell = (boardSize - gap * (n + 1)) / n

        // Toggle flag button at top
        paint.style = Paint.Style.FILL
        paint.color = if (flagMode) 0xFFEA4335.toInt() else colorCardHigh
        tempRect.set(w / 2f - dp(72f), dp(6f), w / 2f + dp(72f), dp(34f))
        canvas.drawRoundRect(tempRect, dp(14f), dp(14f), paint)
        textPaint.color = if (flagMode) Color.WHITE else colorText
        textPaint.textSize = sp(12f)
        canvas.drawText(if (flagMode) "Mode: Bendera ⚑" else "Mode: Buka Petak", w / 2f, dp(24f), textPaint)

        for (r in 0 until n) for (c in 0 until n) {
            val idx = r * n + c
            val l = ox + gap + c * (cell + gap)
            val t = oy + gap + r * (cell + gap)
            tempRect.set(l, t, l + cell, t + cell)
            paint.style = Paint.Style.FILL
            if (opened[idx]) {
                paint.color = if (mines[idx]) 0xFFEA4335.toInt() else colorCard
                canvas.drawRoundRect(tempRect, dp(5f), dp(5f), paint)
                if (mines[idx]) {
                    textPaint.color = Color.WHITE
                    textPaint.textSize = sp(15f)
                    canvas.drawText("✕", l + cell / 2f, t + cell / 2f + dp(5f), textPaint)
                } else if (counts[idx] > 0) {
                    textPaint.color = when (counts[idx]) {
                        1 -> 0xFF4285F4.toInt()
                        2 -> 0xFF34A853.toInt()
                        else -> 0xFFEA4335.toInt()
                    }
                    textPaint.textSize = sp(14f)
                    canvas.drawText(counts[idx].toString(), l + cell / 2f, t + cell / 2f + dp(5f), textPaint)
                }
            } else {
                paint.color = colorCardHigh
                canvas.drawRoundRect(tempRect, dp(5f), dp(5f), paint)
                if (flagged[idx]) {
                    textPaint.color = 0xFFEA4335.toInt()
                    textPaint.textSize = sp(14f)
                    canvas.drawText("⚑", l + cell / 2f, t + cell / 2f + dp(5f), textPaint)
                }
            }
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, if (won) "Aman!" else "Kena Ranjau!", "Petak aman: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        if (event.y <= dp(38f)) {
            flagMode = !flagMode
            invalidate()
            performClick()
            return true
        }
        val topBar = dp(38f)
        val boardSize = min(width - dp(16f), height - topBar - dp(16f))
        val ox = (width - boardSize) / 2f
        val oy = topBar + (height - topBar - boardSize) / 2f
        val gap = dp(3f)
        val cell = (boardSize - gap * (n + 1)) / n
        val c = ((event.x - ox - gap) / (cell + gap)).toInt()
        val r = ((event.y - oy - gap) / (cell + gap)).toInt()
        if (c in 0 until n && r in 0 until n) {
            val idx = r * n + c
            if (flagMode) {
                if (!opened[idx]) flagged[idx] = !flagged[idx]
            } else {
                reveal(r, c)
                val safeOpened = opened.indices.count { opened[it] && !mines[it] }
                notifyScore(safeOpened, "$safeOpened/${n * n - mineCount}")
                if (!isGameOverState && safeOpened == n * n - mineCount) {
                    won = true
                    triggerGameOver(safeOpened, won = true)
                }
            }
            invalidate()
            performClick()
        }
        return true
    }
}

/** 11. Slide 15 — Susun angka 1–15 */
@SuppressLint("ViewConstructor")
class Slide15GameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val tiles = IntArray(16)
    private var moves = 0

    init {
        restartGame()
    }

    override fun restartGame() {
        for (i in 0..14) tiles[i] = i + 1
        tiles[15] = 0
        // Acak dengan 80 langkah sah agar dijamin selalu bisa diselesaikan
        var emptyIdx = 15
        repeat(80) {
            val neighbors = neighborsOf(emptyIdx)
            val pick = neighbors.random()
            tiles[emptyIdx] = tiles[pick]
            tiles[pick] = 0
            emptyIdx = pick
        }
        moves = 0
        isGameOverState = false
        notifyScore(0, "Langkah: 0")
        invalidate()
    }

    private fun neighborsOf(idx: Int): List<Int> {
        val r = idx / 4
        val c = idx % 4
        return buildList {
            if (r > 0) add(idx - 4)
            if (r < 3) add(idx + 4)
            if (c > 0) add(idx - 1)
            if (c < 3) add(idx + 1)
        }
    }

    private fun isSolved(): Boolean = (0..14).all { tiles[it] == it + 1 } && tiles[15] == 0

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val boardSize = min(w, h) - dp(22f)
        val ox = (w - boardSize) / 2f
        val oy = (h - boardSize) / 2f
        val gap = dp(6f)
        val cell = (boardSize - gap * 5) / 4f

        paint.style = Paint.Style.FILL
        paint.color = colorBorder
        tempRect.set(ox, oy, ox + boardSize, oy + boardSize)
        canvas.drawRoundRect(tempRect, dp(14f), dp(14f), paint)

        for (i in 0..15) {
            val v = tiles[i]
            val r = i / 4
            val c = i % 4
            val l = ox + gap + c * (cell + gap)
            val t = oy + gap + r * (cell + gap)
            if (v == 0) continue
            paint.color = if (v == i + 1) 0xFF34A853.toInt() else colorAccent
            tempRect.set(l, t, l + cell, t + cell)
            canvas.drawRoundRect(tempRect, dp(10f), dp(10f), paint)
            textPaint.color = Color.WHITE
            textPaint.textSize = sp(19f)
            canvas.drawText(v.toString(), l + cell / 2f, t + cell / 2f + dp(7f), textPaint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Tersusun!", "Selesai: $moves langkah")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val boardSize = min(width, height).toFloat() - dp(22f)
        val ox = (width - boardSize) / 2f
        val oy = (height - boardSize) / 2f
        val gap = dp(6f)
        val cell = (boardSize - gap * 5) / 4f
        val c = ((event.x - ox - gap) / (cell + gap)).toInt()
        val r = ((event.y - oy - gap) / (cell + gap)).toInt()
        if (c in 0..3 && r in 0..3) {
            val idx = r * 4 + c
            val emptyIdx = tiles.indexOf(0)
            if (idx in neighborsOf(emptyIdx)) {
                tiles[emptyIdx] = tiles[idx]
                tiles[idx] = 0
                moves++
                notifyScore(moves, "Langkah: $moves")
                if (isSolved()) triggerGameOver(moves, won = true)
                invalidate()
                performClick()
            }
        }
        return true
    }
}

/** 12. Lights Out — Matikan seluruh lampu papan 5×5 */
@SuppressLint("ViewConstructor")
class LightsOutGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val n = 5
    private val lit = BooleanArray(n * n)
    private var moves = 0

    init {
        restartGame()
    }

    private fun toggle(r: Int, c: Int) {
        val pts = listOf(r to c, r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
        pts.forEach { (nr, nc) ->
            if (nr in 0 until n && nc in 0 until n) {
                val i = nr * n + nc
                lit[i] = !lit[i]
            }
        }
    }

    override fun restartGame() {
        lit.fill(false)
        repeat(8) { toggle(Random.nextInt(n), Random.nextInt(n)) }
        if (lit.none { it }) toggle(2, 2)
        moves = 0
        isGameOverState = false
        notifyScore(0, "Matikan semua lampu")
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val boardSize = min(w, h) - dp(24f)
        val ox = (w - boardSize) / 2f
        val oy = (h - boardSize) / 2f
        val gap = dp(6f)
        val cell = (boardSize - gap * (n + 1)) / n

        for (r in 0 until n) for (c in 0 until n) {
            val l = ox + gap + c * (cell + gap)
            val t = oy + gap + r * (cell + gap)
            tempRect.set(l, t, l + cell, t + cell)
            paint.style = Paint.Style.FILL
            paint.color = if (lit[r * n + c]) 0xFFFBBC05.toInt() else colorCardHigh
            canvas.drawRoundRect(tempRect, dp(10f), dp(10f), paint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Padam Semua!", "Langkah: $moves")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val boardSize = min(width, height).toFloat() - dp(24f)
        val ox = (width - boardSize) / 2f
        val oy = (height - boardSize) / 2f
        val gap = dp(6f)
        val cell = (boardSize - gap * (n + 1)) / n
        val c = ((event.x - ox - gap) / (cell + gap)).toInt()
        val r = ((event.y - oy - gap) / (cell + gap)).toInt()
        if (c in 0 until n && r in 0 until n) {
            toggle(r, c)
            moves++
            notifyScore(moves, "Sisa lampu: ${lit.count { it }}")
            if (lit.none { it }) triggerGameOver(moves, won = true)
            invalidate()
            performClick()
        }
        return true
    }
}
