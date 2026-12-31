package com.example.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import kotlin.math.min
import kotlin.random.Random

/** 19. Simon Says — Ulangi urutan warna yang menyala */
@SuppressLint("ViewConstructor")
class SimonSaysGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val padColors = intArrayOf(
        0xFF34A853.toInt(),
        0xFFEA4335.toInt(),
        0xFFFBBC05.toInt(),
        0xFF4285F4.toInt(),
    )
    private val sequence = mutableListOf<Int>()
    private var inputIdx = 0
    private var litPad = -1
    private var playingBack = false

    init {
        restartGame()
    }

    override fun restartGame() {
        mainHandler.removeCallbacksAndMessages(null)
        sequence.clear()
        inputIdx = 0
        litPad = -1
        isGameOverState = false
        notifyScore(0, "Perhatikan urutan")
        addStepAndPlay()
    }

    private fun addStepAndPlay() {
        sequence.add(Random.nextInt(4))
        inputIdx = 0
        playingBack = true
        notifyScore(sequence.size - 1, "Perhatikan...")
        sequence.forEachIndexed { idx, pad ->
            val start = 350L + idx * 550L
            mainHandler.postDelayed({
                if (!isPaused && !isGameOverState) {
                    litPad = pad
                    invalidate()
                }
            }, start)
            mainHandler.postDelayed({
                if (!isPaused && !isGameOverState) {
                    litPad = -1
                    invalidate()
                    if (idx == sequence.lastIndex) {
                        playingBack = false
                        notifyScore(sequence.size - 1, "Ulangi urutan!")
                    }
                }
            }, start + 340L)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val size = min(w, h) - dp(28f)
        val ox = (w - size) / 2f
        val oy = (h - size) / 2f
        val gap = dp(10f)
        val cell = (size - gap) / 2f

        for (i in 0..3) {
            val r = i / 2
            val c = i % 2
            val l = ox + c * (cell + gap)
            val t = oy + r * (cell + gap)
            val base = padColors[i]
            paint.style = Paint.Style.FILL
            paint.color = if (litPad == i) base else Color.argb(120, Color.red(base), Color.green(base), Color.blue(base))
            tempRect.set(l, t, l + cell, t + cell)
            canvas.drawRoundRect(tempRect, dp(22f), dp(22f), paint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Salah Urutan!", "Level: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        if (playingBack) return true
        val size = min(width, height).toFloat() - dp(28f)
        val ox = (width - size) / 2f
        val oy = (height - size) / 2f
        val c = if (event.x < ox + size / 2f) 0 else 1
        val r = if (event.y < oy + size / 2f) 0 else 1
        val tapped = r * 2 + c
        litPad = tapped
        invalidate()
        mainHandler.postDelayed({ litPad = -1; invalidate() }, 180L)

        if (tapped == sequence[inputIdx]) {
            inputIdx++
            if (inputIdx == sequence.size) {
                notifyScore(sequence.size, "Benar!")
                mainHandler.postDelayed({ if (!isGameOverState) addStepAndPlay() }, 450L)
            }
        } else {
            triggerGameOver(currentScore)
        }
        performClick()
        return true
    }
}

/** 20. Connect Four — 7×6 susun 4 koin sejajar vs bot */
@SuppressLint("ViewConstructor")
class ConnectFourGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val cols = 7
    private val rows = 6
    private val board = Array(rows) { IntArray(cols) } // 1=player, 2=bot
    private var winner = 0

    init {
        restartGame()
    }

    override fun restartGame() {
        for (r in 0 until rows) board[r].fill(0)
        winner = 0
        isGameOverState = false
        notifyScore(currentScore, "Ketuk kolom")
        invalidate()
    }

    private fun dropDisc(col: Int, who: Int): Boolean {
        for (r in rows - 1 downTo 0) {
            if (board[r][col] == 0) {
                board[r][col] = who
                return true
            }
        }
        return false
    }

    private fun checkWin(who: Int): Boolean {
        val dirs = arrayOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0 until rows) for (c in 0 until cols) {
            if (board[r][c] != who) continue
            for ((dr, dc) in dirs) {
                var ok = true
                for (k in 1..3) {
                    val nr = r + dr * k
                    val nc = c + dc * k
                    if (nr !in 0 until rows || nc !in 0 until cols || board[nr][nc] != who) {
                        ok = false
                        break
                    }
                }
                if (ok) return true
            }
        }
        return false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val cell = min((w - dp(16f)) / cols, (h - dp(16f)) / rows)
        val boardW = cell * cols
        val boardH = cell * rows
        val ox = (w - boardW) / 2f
        val oy = (h - boardH) / 2f

        paint.style = Paint.Style.FILL
        paint.color = 0xFF1A73E8.toInt()
        tempRect.set(ox, oy, ox + boardW, oy + boardH)
        canvas.drawRoundRect(tempRect, dp(14f), dp(14f), paint)

        for (r in 0 until rows) for (c in 0 until cols) {
            paint.color = when (board[r][c]) {
                1 -> 0xFFFBBC05.toInt()
                2 -> 0xFFEA4335.toInt()
                else -> colorBg
            }
            canvas.drawCircle(ox + (c + 0.5f) * cell, oy + (r + 0.5f) * cell, cell * 0.38f, paint)
        }
        if (isGameOverState) {
            val title = when (winner) {
                1 -> "Anda Menang!"
                2 -> "Bot Menang"
                else -> "Penuh (Seri)"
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
        val cell = min((width - dp(16f)) / cols, (height - dp(16f)) / rows)
        val ox = (width - cell * cols) / 2f
        val col = ((event.x - ox) / cell).toInt()
        if (col in 0 until cols && dropDisc(col, 1)) {
            if (checkWin(1)) {
                winner = 1
                notifyScore(currentScore + 1, "Menang!")
                isGameOverState = true
            } else {
                val validCols = (0 until cols).filter { board[0][it] == 0 }
                if (validCols.isEmpty()) {
                    isGameOverState = true
                } else {
                    dropDisc(validCols.random(), 2)
                    if (checkWin(2)) {
                        winner = 2
                        isGameOverState = true
                    } else if ((0 until cols).none { board[0][it] == 0 }) {
                        isGameOverState = true
                    }
                }
            }
            invalidate()
            performClick()
        }
        return true
    }
}

/** 21. Hangman — Tebak kata Bahasa Indonesia */
@SuppressLint("ViewConstructor")
class HangmanGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val words = listOf(
        "KOMPUTER", "BELAJAR", "KREATIF", "INDONESIA", "SEMANGAT",
        "MUSIK", "KOPISUSU", "PELANGI", "PESAWAT", "GUNUNG",
    )
    private val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private var secret = "BELAJAR"
    private val guessed = mutableSetOf<Char>()
    private var wrong = 0
    private var won = false

    init {
        restartGame()
    }

    override fun restartGame() {
        secret = words.random()
        guessed.clear()
        wrong = 0
        won = false
        isGameOverState = false
        notifyScore(currentScore, "Salah: 0/6")
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        // Draw gallows + stick figure
        paint.style = Paint.Style.STROKE
        paint.color = colorText
        paint.strokeWidth = dp(2.5f)
        val gx = w * 0.25f
        val gy = h * 0.36f
        canvas.drawLine(gx - dp(24f), gy, gx + dp(24f), gy, paint)
        canvas.drawLine(gx, gy, gx, dp(22f), paint)
        canvas.drawLine(gx, dp(22f), gx + dp(34f), dp(22f), paint)
        canvas.drawLine(gx + dp(34f), dp(22f), gx + dp(34f), dp(36f), paint)
        if (wrong >= 1) canvas.drawCircle(gx + dp(34f), dp(46f), dp(10f), paint)
        if (wrong >= 2) canvas.drawLine(gx + dp(34f), dp(56f), gx + dp(34f), dp(82f), paint)
        if (wrong >= 3) canvas.drawLine(gx + dp(34f), dp(62f), gx + dp(22f), dp(74f), paint)
        if (wrong >= 4) canvas.drawLine(gx + dp(34f), dp(62f), gx + dp(46f), dp(74f), paint)
        if (wrong >= 5) canvas.drawLine(gx + dp(34f), dp(82f), gx + dp(22f), dp(98f), paint)
        if (wrong >= 6) canvas.drawLine(gx + dp(34f), dp(82f), gx + dp(46f), dp(98f), paint)

        // Word blanks
        val display = secret.map { if (it in guessed) it else '_' }.joinToString(" ")
        textPaint.color = colorText
        textPaint.textSize = sp(19f)
        canvas.drawText(display, w * 0.5f, h * 0.48f, textPaint)

        // On-screen keyboard (26 letters in 4 rows: 7,7,7,5)
        val kbTop = h * 0.55f
        val kbH = h * 0.42f
        val cellH = kbH / 4f
        val cellW = (w - dp(16f)) / 7f
        for (i in letters.indices) {
            val ch = letters[i]
            val r = i / 7
            val c = i % 7
            val l = dp(8f) + c * cellW + dp(2f)
            val t = kbTop + r * cellH + dp(2f)
            tempRect.set(l, t, l + cellW - dp(4f), t + cellH - dp(4f))
            paint.style = Paint.Style.FILL
            paint.color = when {
                ch !in guessed -> colorCardHigh
                ch in secret -> 0xFF34A853.toInt()
                else -> 0xFFEA4335.toInt()
            }
            canvas.drawRoundRect(tempRect, dp(6f), dp(6f), paint)
            textPaint.color = if (ch in guessed) Color.WHITE else colorText
            textPaint.textSize = sp(12f)
            canvas.drawText(ch.toString(), tempRect.centerX(), tempRect.centerY() + dp(4f), textPaint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, if (won) "Benar!" else "Kata: $secret", "Total Menang: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val kbTop = height * 0.55f
        val kbH = height * 0.42f
        if (event.y < kbTop) return true
        val r = ((event.y - kbTop) / (kbH / 4f)).toInt()
        val c = ((event.x - dp(8f)) / ((width - dp(16f)) / 7f)).toInt()
        val idx = r * 7 + c
        if (idx in letters.indices && r in 0..3 && c in 0..6) {
            val ch = letters[idx]
            if (guessed.add(ch)) {
                if (ch !in secret) {
                    wrong++
                    notifyScore(currentScore, "Salah: $wrong/6")
                    if (wrong >= 6) {
                        won = false
                        isGameOverState = true
                    }
                } else if (secret.all { it in guessed }) {
                    won = true
                    notifyScore(currentScore + 1, "Menang!")
                    isGameOverState = true
                }
                invalidate()
            }
        }
        performClick()
        return true
    }
}

/** 22. Math Blitz — Hitung cepat 30 detik dengan 4 pilihan */
@SuppressLint("ViewConstructor")
class MathBlitzGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private var question = ""
    private var answer = 0
    private var options = intArrayOf(0, 1, 2, 3)
    private var timeLeft = 30
    private val timer = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState) {
                timeLeft--
                notifyScore(currentScore, "${timeLeft}d")
                if (timeLeft <= 0) triggerGameOver(currentScore)
                invalidate()
            }
            if (!isGameOverState) mainHandler.postDelayed(this, 1000L)
        }
    }

    init {
        restartGame()
    }

    override fun restartGame() {
        mainHandler.removeCallbacksAndMessages(null)
        timeLeft = 30
        isGameOverState = false
        nextQuestion()
        notifyScore(0, "30d")
        mainHandler.postDelayed(timer, 1000L)
        invalidate()
    }

    private fun nextQuestion() {
        val op = Random.nextInt(3)
        val a = Random.nextInt(2, 15)
        val b = Random.nextInt(2, 12)
        when (op) {
            0 -> {
                question = "$a + $b = ?"
                answer = a + b
            }
            1 -> {
                val hi = maxOf(a, b)
                val lo = minOf(a, b)
                question = "$hi − $lo = ?"
                answer = hi - lo
            }
            else -> {
                val x = Random.nextInt(2, 10)
                val y = Random.nextInt(2, 10)
                question = "$x × $y = ?"
                answer = x * y
            }
        }
        val set = mutableSetOf(answer)
        while (set.size < 4) set.add((answer + Random.nextInt(-6, 7)).coerceAtLeast(0))
        options = set.shuffled().toIntArray()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        textPaint.color = colorText
        textPaint.textSize = sp(28f)
        canvas.drawText(question, w / 2f, h * 0.32f, textPaint)

        val gridTop = h * 0.48f
        val gap = dp(10f)
        val bw = (w - dp(32f) - gap) / 2f
        val bh = (h * 0.42f - gap) / 2f
        for (i in 0..3) {
            val r = i / 2
            val c = i % 2
            val l = dp(16f) + c * (bw + gap)
            val t = gridTop + r * (bh + gap)
            tempRect.set(l, t, l + bw, t + bh)
            paint.style = Paint.Style.FILL
            paint.color = colorAccent
            canvas.drawRoundRect(tempRect, dp(16f), dp(16f), paint)
            textPaint.color = Color.WHITE
            textPaint.textSize = sp(22f)
            canvas.drawText(options[i].toString(), tempRect.centerX(), tempRect.centerY() + dp(8f), textPaint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Waktu Habis!", "Benar: $currentScore soal")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val gridTop = height * 0.48f
        val gap = dp(10f)
        val bw = (width - dp(32f) - gap) / 2f
        val bh = (height * 0.42f - gap) / 2f
        if (event.y >= gridTop) {
            val r = ((event.y - gridTop) / (bh + gap)).toInt().coerceIn(0, 1)
            val c = ((event.x - dp(16f)) / (bw + gap)).toInt().coerceIn(0, 1)
            val chosen = options[r * 2 + c]
            if (chosen == answer) {
                notifyScore(currentScore + 1, "Benar! (${timeLeft}d)")
            } else {
                timeLeft = (timeLeft - 2).coerceAtLeast(0)
                notifyScore(currentScore, "Salah −2d")
                if (timeLeft <= 0) triggerGameOver(currentScore)
            }
            nextQuestion()
            invalidate()
        }
        performClick()
        return true
    }
}

/** 23. Suit RPS — Batu Gunting Kertas vs Bot dengan rekor beruntun */
@SuppressLint("ViewConstructor")
class RpsGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val names = listOf("Batu", "Gunting", "Kertas")
    private val icons = listOf("✊", "✌", "✋")
    private var resultMsg = "Pilih salah satu!"
    private var botPick = -1
    private var playerPick = -1
    private var streak = 0

    override fun restartGame() {
        resultMsg = "Pilih salah satu!"
        botPick = -1
        playerPick = -1
        streak = 0
        isGameOverState = false
        notifyScore(0, "Streak: 0")
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        textPaint.color = colorText
        textPaint.textSize = sp(18f)
        canvas.drawText(resultMsg, w / 2f, h * 0.22f, textPaint)

        if (playerPick >= 0 && botPick >= 0) {
            textPaint.color = colorSubText
            textPaint.textSize = sp(14f)
            canvas.drawText(
                "Kamu ${icons[playerPick]}  vs  Bot ${icons[botPick]}",
                w / 2f,
                h * 0.36f,
                textPaint,
            )
        }

        val btnY = h * 0.56f
        val gap = dp(10f)
        val bw = (w - dp(32f) - gap * 2) / 3f
        val bh = dp(82f)
        for (i in 0..2) {
            val l = dp(16f) + i * (bw + gap)
            tempRect.set(l, btnY, l + bw, btnY + bh)
            paint.style = Paint.Style.FILL
            paint.color = colorCardHigh
            canvas.drawRoundRect(tempRect, dp(16f), dp(16f), paint)
            textPaint.color = colorText
            textPaint.textSize = sp(26f)
            canvas.drawText(icons[i], tempRect.centerX(), tempRect.centerY() + dp(2f), textPaint)
            textPaint.textSize = sp(12f)
            canvas.drawText(names[i], tempRect.centerX(), tempRect.bottom - dp(12f), textPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        val btnY = height * 0.56f
        if (event.y in btnY..(btnY + dp(86f))) {
            val gap = dp(10f)
            val bw = (width - dp(32f) - gap * 2) / 3f
            val pick = ((event.x - dp(16f)) / (bw + gap)).toInt().coerceIn(0, 2)
            playerPick = pick
            botPick = Random.nextInt(3)
            when {
                playerPick == botPick -> resultMsg = "Seri!"
                (playerPick == 0 && botPick == 1) ||
                    (playerPick == 1 && botPick == 2) ||
                    (playerPick == 2 && botPick == 0) -> {
                    streak++
                    resultMsg = "Kamu Menang!"
                    if (streak > currentScore) {
                        notifyScore(streak, "Streak: $streak")
                        onGameOver?.invoke(streak, true)
                    } else {
                        notifyScore(currentScore, "Streak: $streak")
                    }
                }
                else -> {
                    streak = 0
                    resultMsg = "Bot Menang!"
                    notifyScore(currentScore, "Streak: 0")
                }
            }
            invalidate()
            performClick()
        }
        return true
    }
}

/** 24. Tebak Angka — Tebak angka rahasia 1–100 dengan petunjuk tinggi/rendah */
@SuppressLint("ViewConstructor")
class GuessNumberGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private var secret = 50
    private var input = ""
    private var hint = "Tebak angka 1–100"
    private var tries = 0
    private val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK")

    init {
        restartGame()
    }

    override fun restartGame() {
        secret = Random.nextInt(1, 101)
        input = ""
        hint = "Tebak angka 1–100"
        tries = 0
        isGameOverState = false
        notifyScore(0, "Percobaan: 0")
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        textPaint.color = colorAccent
        textPaint.textSize = sp(16f)
        canvas.drawText(hint, w / 2f, h * 0.14f, textPaint)

        textPaint.color = colorText
        textPaint.textSize = sp(32f)
        canvas.drawText(input.ifEmpty { "—" }, w / 2f, h * 0.30f, textPaint)

        val kbTop = h * 0.38f
        val kbH = h * 0.56f
        val gap = dp(6f)
        val bw = (w - dp(32f) - gap * 2) / 3f
        val bh = (kbH - gap * 3) / 4f
        for (i in keys.indices) {
            val r = i / 3
            val c = i % 3
            val l = dp(16f) + c * (bw + gap)
            val t = kbTop + r * (bh + gap)
            tempRect.set(l, t, l + bw, t + bh)
            paint.style = Paint.Style.FILL
            paint.color = when (keys[i]) {
                "OK" -> 0xFF34A853.toInt()
                "C" -> 0xFFEA4335.toInt()
                else -> colorCardHigh
            }
            canvas.drawRoundRect(tempRect, dp(10f), dp(10f), paint)
            textPaint.color = if (keys[i] == "OK" || keys[i] == "C") Color.WHITE else colorText
            textPaint.textSize = sp(16f)
            canvas.drawText(keys[i], tempRect.centerX(), tempRect.centerY() + dp(6f), textPaint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Tepat! ($secret)", "Ditebak dalam $tries coba")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val kbTop = height * 0.38f
        val kbH = height * 0.56f
        if (event.y < kbTop) return true
        val gap = dp(6f)
        val bw = (width - dp(32f) - gap * 2) / 3f
        val bh = (kbH - gap * 3) / 4f
        val r = ((event.y - kbTop) / (bh + gap)).toInt().coerceIn(0, 3)
        val c = ((event.x - dp(16f)) / (bw + gap)).toInt().coerceIn(0, 2)
        when (val k = keys[r * 3 + c]) {
            "C" -> input = ""
            "OK" -> {
                val n = input.toIntOrNull()
                if (n != null && n in 1..100) {
                    tries++
                    notifyScore(tries, "Percobaan: $tries")
                    when {
                        n == secret -> triggerGameOver(tries, won = true)
                        n < secret -> hint = "Terlalu kecil! Lebih besar ↑"
                        else -> hint = "Terlalu besar! Lebih kecil ↓"
                    }
                    input = ""
                } else {
                    hint = "Masukkan angka 1–100"
                }
            }
            else -> if (input.length < 3) input += k
        }
        invalidate()
        performClick()
        return true
    }
}
