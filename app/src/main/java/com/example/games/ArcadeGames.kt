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

/** 1. Snake — Swipe arah di layar untuk menggerakkan ular & makan apel */
@SuppressLint("ViewConstructor")
class SnakeGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val cols = 14
    private val rows = 16
    private val body = ArrayDeque<Pair<Int, Int>>()
    private var dir = Pair(1, 0)
    private var nextDir = Pair(1, 0)
    private var food = Pair(9, 8)
    private var downX = 0f
    private var downY = 0f
    private var started = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState && started) {
                step()
            }
            mainHandler.postDelayed(this, (180L - (currentScore * 4L)).coerceAtLeast(85L))
        }
    }

    init {
        restartGame()
        mainHandler.postDelayed(tickRunnable, 200L)
    }

    override fun restartGame() {
        body.clear()
        body.addLast(Pair(5, 8))
        body.addLast(Pair(4, 8))
        body.addLast(Pair(3, 8))
        dir = Pair(1, 0)
        nextDir = Pair(1, 0)
        started = false
        isGameOverState = false
        spawnFood()
        notifyScore(0, "Geser untuk mulai")
        invalidate()
    }

    private fun spawnFood() {
        val empty = mutableListOf<Pair<Int, Int>>()
        for (x in 0 until cols) for (y in 0 until rows) {
            val cell = Pair(x, y)
            if (cell !in body) empty.add(cell)
        }
        food = if (empty.isNotEmpty()) empty.random() else Pair(0, 0)
    }

    private fun step() {
        dir = nextDir
        val head = body.first()
        val nx = head.first + dir.first
        val ny = head.second + dir.second
        if (nx !in 0 until cols || ny !in 0 until rows || Pair(nx, ny) in body) {
            triggerGameOver(currentScore)
            return
        }
        val next = Pair(nx, ny)
        body.addFirst(next)
        if (next == food) {
            notifyScore(currentScore + 1, "Panjang ${body.size}")
            spawnFood()
        } else {
            body.removeLast()
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val pad = dp(10f)
        val cell = min((w - pad * 2) / cols, (h - pad * 2) / rows)
        val boardW = cell * cols
        val boardH = cell * rows
        val ox = (w - boardW) / 2f
        val oy = (h - boardH) / 2f

        paint.style = Paint.Style.FILL
        paint.color = colorCard
        tempRect.set(ox, oy, ox + boardW, oy + boardH)
        canvas.drawRoundRect(tempRect, dp(12f), dp(12f), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1.5f)
        paint.color = colorBorder
        canvas.drawRoundRect(tempRect, dp(12f), dp(12f), paint)

        // Food apple
        paint.style = Paint.Style.FILL
        paint.color = 0xFFEA4335.toInt()
        canvas.drawCircle(
            ox + (food.first + 0.5f) * cell,
            oy + (food.second + 0.5f) * cell,
            cell * 0.36f,
            paint,
        )

        // Snake segments
        body.forEachIndexed { idx, (x, y) ->
            paint.color = if (idx == 0) 0xFF1E8E3E.toInt() else colorAccent
            tempRect.set(
                ox + x * cell + cell * 0.08f,
                oy + y * cell + cell * 0.08f,
                ox + (x + 1) * cell - cell * 0.08f,
                oy + (y + 1) * cell - cell * 0.08f,
            )
            canvas.drawRoundRect(tempRect, cell * 0.25f, cell * 0.25f, paint)
        }

        if (!started && !isGameOverState) {
            textPaint.color = colorSubText
            textPaint.textSize = sp(12f)
            canvas.drawText("Geser atas/bawah/kiri/kanan", w / 2f, oy + boardH - dp(12f), textPaint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Game Over", "Skor: $currentScore")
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
                val slop = dp(18f)
                if (abs(dx) > slop || abs(dy) > slop) {
                    started = true
                    if (abs(dx) > abs(dy)) {
                        if (dx > 0 && dir.first != -1) nextDir = Pair(1, 0)
                        else if (dx < 0 && dir.first != 1) nextDir = Pair(-1, 0)
                    } else {
                        if (dy > 0 && dir.second != -1) nextDir = Pair(0, 1)
                        else if (dy < 0 && dir.second != 1) nextDir = Pair(0, -1)
                    }
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

/** 2. Flappy Jump — Ketuk untuk terbang melewati pipa */
@SuppressLint("ViewConstructor")
class FlappyGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private data class Pipe(var x: Float, val gapY: Float, var passed: Boolean = false)

    private var birdY = 0.45f
    private var velocity = 0f
    private var started = false
    private val pipes = mutableListOf<Pipe>()
    private var spawnTick = 0

    private val loop = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState && started) {
                update()
                invalidate()
            }
            mainHandler.postDelayed(this, 16L)
        }
    }

    init {
        restartGame()
        mainHandler.postDelayed(loop, 16L)
    }

    override fun restartGame() {
        birdY = 0.45f
        velocity = 0f
        started = false
        isGameOverState = false
        pipes.clear()
        spawnTick = 0
        notifyScore(0, "Ketuk untuk terbang")
        invalidate()
    }

    private fun update() {
        velocity += 0.0014f
        birdY += velocity
        spawnTick++
        if (spawnTick >= 88) {
            spawnTick = 0
            pipes.add(Pipe(1.12f, Random.nextFloat() * 0.40f + 0.30f))
        }
        val gapHalf = 0.165f
        val birdX = 0.25f
        val iterator = pipes.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x -= 0.0085f
            if (!p.passed && p.x + 0.07f < birdX) {
                p.passed = true
                notifyScore(currentScore + 1, "Mantap!")
            }
            val inX = birdX + 0.032f > p.x && birdX - 0.032f < p.x + 0.11f
            if (inX && (birdY - 0.025f < p.gapY - gapHalf || birdY + 0.025f > p.gapY + gapHalf)) {
                triggerGameOver(currentScore)
                return
            }
            if (p.x < -0.2f) iterator.remove()
        }
        if (birdY > 0.96f || birdY < 0.02f) {
            triggerGameOver(currentScore)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(28, 66, 133, 244)
        canvas.drawRect(0f, 0f, w, h, paint)

        val gapHalf = 0.165f * h
        pipes.forEach { p ->
            val left = p.x * w
            val right = left + 0.11f * w
            val topEnd = p.gapY * h - gapHalf
            val botStart = p.gapY * h + gapHalf
            paint.color = 0xFF34A853.toInt()
            canvas.drawRoundRect(left, 0f, right, topEnd, dp(6f), dp(6f), paint)
            canvas.drawRoundRect(left, botStart, right, h, dp(6f), dp(6f), paint)
        }

        // Bird
        paint.color = 0xFFFBBC05.toInt()
        canvas.drawCircle(0.25f * w, birdY * h, min(w, h) * 0.042f, paint)
        paint.color = 0xFF2C1D14.toInt()
        canvas.drawCircle(0.25f * w + dp(5f), birdY * h - dp(3f), dp(2.4f), paint)

        if (!started && !isGameOverState) {
            textPaint.color = colorText
            textPaint.textSize = sp(15f)
            canvas.drawText("Ketuk layar untuk terbang", w / 2f, h * 0.72f, textPaint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Nabrak!", "Skor: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            if (isGameOverState) {
                restartGame()
            } else {
                started = true
                velocity = -0.022f
            }
            performClick()
            return true
        }
        return super.onTouchEvent(event)
    }
}

/** 3. Breakout — Geser paddle untuk menghancurkan barisan balok */
@SuppressLint("ViewConstructor")
class BreakoutGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val cols = 6
    private val rows = 4
    private val bricks = BooleanArray(cols * rows) { true }
    private var paddleX = 0.5f
    private var ballX = 0.5f
    private var ballY = 0.72f
    private var vx = 0.011f
    private var vy = -0.013f
    private val rowColors = intArrayOf(0xFFEA4335.toInt(), 0xFFFBBC05.toInt(), 0xFF34A853.toInt(), 0xFF4285F4.toInt())

    private val loop = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState) {
                update()
                invalidate()
            }
            mainHandler.postDelayed(this, 16L)
        }
    }

    init {
        restartGame()
        mainHandler.postDelayed(loop, 16L)
    }

    override fun restartGame() {
        bricks.fill(true)
        paddleX = 0.5f
        ballX = 0.5f
        ballY = 0.72f
        vx = if (Random.nextBoolean()) 0.010f else -0.010f
        vy = -0.013f
        isGameOverState = false
        notifyScore(0, "Geser pemantul")
        invalidate()
    }

    private fun update() {
        ballX += vx
        ballY += vy
        if (ballX < 0.03f || ballX > 0.97f) vx = -vx
        if (ballY < 0.03f) vy = -vy

        // Paddle collision
        if (vy > 0 && ballY in 0.85f..0.90f && abs(ballX - paddleX) < 0.16f) {
            vy = -abs(vy)
            vx = (ballX - paddleX) * 0.09f
        }

        // Bricks collision
        val brickW = 0.88f / cols
        val brickH = 0.06f
        val startX = 0.06f
        val startY = 0.08f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                if (!bricks[idx]) continue
                val l = startX + c * brickW
                val t = startY + r * brickH
                if (ballX in l..(l + brickW) && ballY in t..(t + brickH)) {
                    bricks[idx] = false
                    vy = -vy
                    notifyScore(currentScore + 10, "Sisa ${bricks.count { it }}")
                    if (bricks.none { it }) {
                        triggerGameOver(currentScore, won = true)
                    }
                    return
                }
            }
        }
        if (ballY > 0.99f) {
            triggerGameOver(currentScore)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        paint.style = Paint.Style.FILL
        val brickW = 0.88f * w / cols
        val brickH = 0.06f * h
        val startX = 0.06f * w
        val startY = 0.08f * h
        for (r in 0 until rows) {
            paint.color = rowColors[r % rowColors.size]
            for (c in 0 until cols) {
                if (!bricks[r * cols + c]) continue
                tempRect.set(
                    startX + c * brickW + dp(2f),
                    startY + r * brickH + dp(2f),
                    startX + (c + 1) * brickW - dp(2f),
                    startY + (r + 1) * brickH - dp(2f),
                )
                canvas.drawRoundRect(tempRect, dp(5f), dp(5f), paint)
            }
        }

        // Paddle
        paint.color = colorText
        tempRect.set((paddleX - 0.14f) * w, 0.87f * h, (paddleX + 0.14f) * w, 0.90f * h)
        canvas.drawRoundRect(tempRect, dp(6f), dp(6f), paint)

        // Ball
        paint.color = colorAccent
        canvas.drawCircle(ballX * w, ballY * h, dp(7f), paint)

        if (isGameOverState) {
            val won = bricks.none { it }
            drawOverlayBanner(canvas, if (won) "Menang!" else "Bola Jatuh", "Skor: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isGameOverState && event.actionMasked == MotionEvent.ACTION_DOWN) {
            restartGame()
            performClick()
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE) {
            if (width > 0) paddleX = (event.x / width).coerceIn(0.14f, 0.86f)
            return true
        }
        return super.onTouchEvent(event)
    }
}

/** 4. Pong Solo — Reli cepat melawan bot di atas */
@SuppressLint("ViewConstructor")
class PongGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private var playerX = 0.5f
    private var botX = 0.5f
    private var ballX = 0.5f
    private var ballY = 0.5f
    private var vx = 0.011f
    private var vy = 0.012f

    private val loop = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState) {
                update()
                invalidate()
            }
            mainHandler.postDelayed(this, 16L)
        }
    }

    init {
        restartGame()
        mainHandler.postDelayed(loop, 16L)
    }

    override fun restartGame() {
        playerX = 0.5f
        botX = 0.5f
        ballX = 0.5f
        ballY = 0.5f
        vx = if (Random.nextBoolean()) 0.011f else -0.011f
        vy = 0.012f
        isGameOverState = false
        notifyScore(0, "Geser paddle bawah")
        invalidate()
    }

    private fun update() {
        ballX += vx
        ballY += vy
        if (ballX < 0.03f || ballX > 0.97f) vx = -vx

        // Bot smoothly chases ball
        val botSpeed = 0.0085f + (currentScore * 0.0002f).coerceAtMost(0.008f)
        if (botX < ballX - 0.02f) botX += botSpeed
        else if (botX > ballX + 0.02f) botX -= botSpeed
        botX = botX.coerceIn(0.14f, 0.86f)

        // Player hit
        if (vy > 0 && ballY in 0.86f..0.91f && abs(ballX - playerX) < 0.16f) {
            vy = -(abs(vy) + 0.0006f).coerceAtMost(0.024f)
            vx = (ballX - playerX) * 0.085f
            notifyScore(currentScore + 1, "Reli ${currentScore + 1}")
        }
        // Bot hit
        if (vy < 0 && ballY in 0.09f..0.14f && abs(ballX - botX) < 0.16f) {
            vy = abs(vy)
        }
        // Bot missed -> bonus!
        if (ballY < 0.02f) {
            notifyScore(currentScore + 5, "Skor +5!")
            ballX = 0.5f
            ballY = 0.45f
            vy = 0.012f
        }
        if (ballY > 0.99f) {
            triggerGameOver(currentScore)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        paint.style = Paint.Style.STROKE
        paint.color = colorBorder
        paint.strokeWidth = dp(1.5f)
        canvas.drawLine(0f, h / 2f, w, h / 2f, paint)

        paint.style = Paint.Style.FILL
        paint.color = 0xFFEA4335.toInt()
        tempRect.set((botX - 0.14f) * w, 0.09f * h, (botX + 0.14f) * w, 0.12f * h)
        canvas.drawRoundRect(tempRect, dp(6f), dp(6f), paint)

        paint.color = colorAccent
        tempRect.set((playerX - 0.14f) * w, 0.88f * h, (playerX + 0.14f) * w, 0.91f * h)
        canvas.drawRoundRect(tempRect, dp(6f), dp(6f), paint)

        paint.color = colorText
        canvas.drawCircle(ballX * w, ballY * h, dp(8f), paint)

        if (isGameOverState) {
            drawOverlayBanner(canvas, "Terlewat!", "Skor: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isGameOverState && event.actionMasked == MotionEvent.ACTION_DOWN) {
            restartGame()
            performClick()
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE) {
            if (width > 0) playerX = (event.x / width).coerceIn(0.14f, 0.86f)
            return true
        }
        return super.onTouchEvent(event)
    }
}

/** 5. Dodge Blocks — Hindari balok jatuh dari atas */
@SuppressLint("ViewConstructor")
class DodgeBlocksGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private data class Block(val x: Float, var y: Float, val size: Float, val speed: Float, val color: Int)

    private var playerX = 0.5f
    private val blocks = mutableListOf<Block>()
    private var tick = 0
    private val palette = intArrayOf(0xFFEA4335.toInt(), 0xFF4285F4.toInt(), 0xFFE37400.toInt(), 0xFF6F4E37.toInt())

    private val loop = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState) {
                update()
                invalidate()
            }
            mainHandler.postDelayed(this, 16L)
        }
    }

    init {
        restartGame()
        mainHandler.postDelayed(loop, 16L)
    }

    override fun restartGame() {
        playerX = 0.5f
        blocks.clear()
        tick = 0
        isGameOverState = false
        notifyScore(0, "Geser ke kiri/kanan")
        invalidate()
    }

    private fun update() {
        tick++
        val spawnEvery = (32 - currentScore / 4).coerceAtLeast(12)
        if (tick % spawnEvery == 0) {
            val sz = Random.nextFloat() * 0.06f + 0.09f
            blocks.add(
                Block(
                    x = Random.nextFloat() * (1f - sz),
                    y = -sz,
                    size = sz,
                    speed = 0.011f + (currentScore * 0.0004f).coerceAtMost(0.016f),
                    color = palette.random(),
                ),
            )
        }
        val it = blocks.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.y += b.speed
            if (b.y + b.size > 0.84f && b.y < 0.92f &&
                playerX + 0.045f > b.x && playerX - 0.045f < b.x + b.size
            ) {
                triggerGameOver(currentScore)
                return
            }
            if (b.y > 1.05f) {
                it.remove()
                notifyScore(currentScore + 1, "Hindari!")
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        paint.style = Paint.Style.FILL
        blocks.forEach { b ->
            paint.color = b.color
            tempRect.set(b.x * w, b.y * h, (b.x + b.size) * w, (b.y + b.size * 0.72f) * h)
            canvas.drawRoundRect(tempRect, dp(6f), dp(6f), paint)
        }

        paint.color = 0xFF34A853.toInt()
        canvas.drawCircle(playerX * w, 0.88f * h, dp(13f), paint)

        if (isGameOverState) {
            drawOverlayBanner(canvas, "Tertabrak!", "Skor: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isGameOverState && event.actionMasked == MotionEvent.ACTION_DOWN) {
            restartGame()
            performClick()
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE) {
            if (width > 0) playerX = (event.x / width).coerceIn(0.08f, 0.92f)
            return true
        }
        return super.onTouchEvent(event)
    }
}

/** 6. Catch Stars — Tangkap bintang emas, hindari bom merah */
@SuppressLint("ViewConstructor")
class CatchStarsGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private data class Item(val x: Float, var y: Float, val isBomb: Boolean, val speed: Float)

    private var basketX = 0.5f
    private var lives = 3
    private val items = mutableListOf<Item>()
    private var tick = 0

    private val loop = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState) {
                update()
                invalidate()
            }
            mainHandler.postDelayed(this, 16L)
        }
    }

    init {
        restartGame()
        mainHandler.postDelayed(loop, 16L)
    }

    override fun restartGame() {
        basketX = 0.5f
        lives = 3
        items.clear()
        tick = 0
        isGameOverState = false
        notifyScore(0, "Nyawa: 3")
        invalidate()
    }

    private fun update() {
        tick++
        if (tick % 36 == 0) {
            val isBomb = Random.nextFloat() < 0.28f
            items.add(
                Item(
                    x = Random.nextFloat() * 0.84f + 0.08f,
                    y = -0.05f,
                    isBomb = isBomb,
                    speed = 0.009f + (currentScore * 0.0002f).coerceAtMost(0.012f),
                ),
            )
        }
        val it = items.iterator()
        while (it.hasNext()) {
            val item = it.next()
            item.y += item.speed
            if (item.y in 0.82f..0.92f && abs(item.x - basketX) < 0.13f) {
                it.remove()
                if (item.isBomb) {
                    lives--
                    notifyScore(currentScore, "Nyawa: $lives")
                    if (lives <= 0) triggerGameOver(currentScore)
                } else {
                    notifyScore(currentScore + 1, "Nyawa: $lives")
                }
            } else if (item.y > 1.05f) {
                it.remove()
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        paint.style = Paint.Style.FILL
        items.forEach { item ->
            val cx = item.x * w
            val cy = item.y * h
            paint.color = if (item.isBomb) 0xFFEA4335.toInt() else 0xFFFBBC05.toInt()
            canvas.drawCircle(cx, cy, dp(11f), paint)
            textPaint.color = if (item.isBomb) Color.WHITE else 0xFF2C1D14.toInt()
            textPaint.textSize = sp(11f)
            canvas.drawText(if (item.isBomb) "!" else "★", cx, cy + dp(4f), textPaint)
        }

        // Basket
        paint.color = 0xFF6F4E37.toInt()
        tempRect.set((basketX - 0.12f) * w, 0.85f * h, (basketX + 0.12f) * w, 0.91f * h)
        canvas.drawRoundRect(tempRect, dp(10f), dp(10f), paint)

        // Lives indicator
        textPaint.color = 0xFFEA4335.toInt()
        textPaint.textSize = sp(13f)
        canvas.drawText("♥ ".repeat(lives.coerceAtLeast(0)), w / 2f, dp(22f), textPaint)

        if (isGameOverState) {
            drawOverlayBanner(canvas, "Habis Nyawa", "Bintang: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isGameOverState && event.actionMasked == MotionEvent.ACTION_DOWN) {
            restartGame()
            performClick()
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE) {
            if (width > 0) basketX = (event.x / width).coerceIn(0.12f, 0.88f)
            return true
        }
        return super.onTouchEvent(event)
    }
}
