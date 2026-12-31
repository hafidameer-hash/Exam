package com.example.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.MotionEvent
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/** 13. Reaction Test — Tunggu hijau lalu ketuk secepat mungkin */
@SuppressLint("ViewConstructor")
class ReactionGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private enum class Phase { IDLE, WAITING, GO, TOO_EARLY, RESULT }
    private var phase = Phase.IDLE
    private var goTimestamp = 0L
    private var lastMs = 0

    override fun restartGame() {
        mainHandler.removeCallbacksAndMessages(null)
        phase = Phase.IDLE
        isGameOverState = false
        notifyScore(0, "Siap uji refleks")
        invalidate()
    }

    private fun startWait() {
        phase = Phase.WAITING
        val delayMs = Random.nextLong(1400L, 3800L)
        mainHandler.postDelayed({
            if (phase == Phase.WAITING && !isPaused) {
                phase = Phase.GO
                goTimestamp = SystemClock.elapsedRealtime()
                invalidate()
            }
        }, delayMs)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val bgColor = when (phase) {
            Phase.IDLE -> colorCard
            Phase.WAITING -> 0xFFEA4335.toInt()
            Phase.GO -> 0xFF34A853.toInt()
            Phase.TOO_EARLY -> 0xFFFBBC05.toInt()
            Phase.RESULT -> 0xFF4285F4.toInt()
        }
        canvas.drawColor(bgColor)

        val fg = if (phase == Phase.IDLE) colorText else if (phase == Phase.TOO_EARLY) 0xFF2C1D14.toInt() else Color.WHITE
        textPaint.color = fg
        textPaint.textSize = sp(22f)
        val (title, sub) = when (phase) {
            Phase.IDLE -> "Uji Refleks" to "Ketuk untuk mulai"
            Phase.WAITING -> "Tunggu Hijau..." to "Jangan ketuk dulu"
            Phase.GO -> "KETUK SEKARANG!" to "Secepat mungkin"
            Phase.TOO_EARLY -> "Terlalu Cepat!" to "Ketuk untuk ulang"
            Phase.RESULT -> "$lastMs ms" to "Ketuk untuk coba lagi"
        }
        canvas.drawText(title, w / 2f, h / 2f - dp(4f), textPaint)
        textPaint.textSize = sp(14f)
        canvas.drawText(sub, w / 2f, h / 2f + dp(24f), textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        when (phase) {
            Phase.IDLE, Phase.TOO_EARLY, Phase.RESULT -> startWait()
            Phase.WAITING -> {
                mainHandler.removeCallbacksAndMessages(null)
                phase = Phase.TOO_EARLY
                invalidate()
            }
            Phase.GO -> {
                lastMs = (SystemClock.elapsedRealtime() - goTimestamp).toInt().coerceAtLeast(1)
                phase = Phase.RESULT
                notifyScore(lastMs, "$lastMs ms")
                onGameOver?.invoke(lastMs, true)
                invalidate()
            }
        }
        performClick()
        return true
    }
}

/** 14. Whack-a-Mole — Pukul tikus yang muncul selama 30 detik */
@SuppressLint("ViewConstructor")
class WhackMoleGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private var activeHole = -1
    private var timeLeft = 30
    private val moleTick = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState) {
                activeHole = Random.nextInt(9)
                invalidate()
            }
            mainHandler.postDelayed(this, (780L - currentScore * 12L).coerceAtLeast(380L))
        }
    }
    private val timerTick = object : Runnable {
        override fun run() {
            if (!isPaused && !isGameOverState) {
                timeLeft--
                notifyScore(currentScore, "${timeLeft}d")
                if (timeLeft <= 0) triggerGameOver(currentScore)
                invalidate()
            }
            if (timeLeft > 0) mainHandler.postDelayed(this, 1000L)
        }
    }

    init {
        restartGame()
    }

    override fun restartGame() {
        mainHandler.removeCallbacksAndMessages(null)
        timeLeft = 30
        activeHole = Random.nextInt(9)
        isGameOverState = false
        notifyScore(0, "30d")
        mainHandler.postDelayed(moleTick, 650L)
        mainHandler.postDelayed(timerTick, 1000L)
        invalidate()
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

        for (i in 0..8) {
            val r = i / 3
            val c = i % 3
            val cx = ox + (c + 0.5f) * cell
            val cy = oy + (r + 0.5f) * cell
            paint.style = Paint.Style.FILL
            paint.color = colorCardHigh
            canvas.drawCircle(cx, cy, cell * 0.36f, paint)
            if (i == activeHole) {
                paint.color = 0xFF8C5835.toInt()
                canvas.drawCircle(cx, cy, cell * 0.28f, paint)
                textPaint.color = Color.WHITE
                textPaint.textSize = sp(16f)
                canvas.drawText("•‿•", cx, cy + dp(6f), textPaint)
            }
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Waktu Habis!", "Skor: $currentScore")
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
        if (c in 0..2 && r in 0..2 && (r * 3 + c) == activeHole) {
            activeHole = -1
            notifyScore(currentScore + 1, "${timeLeft}d")
            invalidate()
        }
        performClick()
        return true
    }
}

/** 15. Tap Rush — Ketuk tombol besar secepat mungkin selama 10 detik */
@SuppressLint("ViewConstructor")
class TapRushGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private var started = false
    private var timeLeftMs = 10_000L
    private var pulse = 1f
    private val timer = object : Runnable {
        override fun run() {
            if (!isPaused && started && !isGameOverState) {
                timeLeftMs -= 100L
                pulse = (pulse - 0.04f).coerceAtLeast(1f)
                if (timeLeftMs <= 0L) {
                    timeLeftMs = 0L
                    triggerGameOver(currentScore)
                } else {
                    notifyScore(currentScore, "${"%.1f".format(timeLeftMs / 1000f)}d")
                }
                invalidate()
            }
            if (!isGameOverState) mainHandler.postDelayed(this, 100L)
        }
    }

    init {
        restartGame()
    }

    override fun restartGame() {
        mainHandler.removeCallbacksAndMessages(null)
        started = false
        timeLeftMs = 10_000L
        pulse = 1f
        isGameOverState = false
        notifyScore(0, "Ketuk untuk mulai")
        mainHandler.postDelayed(timer, 100L)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val radius = min(w, h) * 0.28f * pulse
        paint.style = Paint.Style.FILL
        paint.color = colorAccent
        canvas.drawCircle(w / 2f, h / 2f, radius, paint)

        textPaint.color = Color.WHITE
        textPaint.textSize = sp(34f)
        canvas.drawText(currentScore.toString(), w / 2f, h / 2f + dp(8f), textPaint)
        textPaint.textSize = sp(13f)
        canvas.drawText(
            if (started) "${"%.1f".format(timeLeftMs / 1000f)} dtk" else "KETUK CEPAT!",
            w / 2f,
            h / 2f + dp(32f),
            textPaint,
        )
        if (isGameOverState) {
            val cps = currentScore / 10f
            drawOverlayBanner(canvas, "Selesai!", "$currentScore ketukan (${"%.1f".format(cps)}/dtk)")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
        } else {
            started = true
            pulse = 1.12f
            notifyScore(currentScore + 1, "${"%.1f".format(timeLeftMs / 1000f)}d")
            invalidate()
        }
        performClick()
        return true
    }
}

/** 16. Color Match (Stroop) — Cek apakah nama warna sama dengan warna tinta */
@SuppressLint("ViewConstructor")
class ColorMatchGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private val items = listOf(
        "MERAH" to 0xFFEA4335.toInt(),
        "BIRU" to 0xFF4285F4.toInt(),
        "HIJAU" to 0xFF34A853.toInt(),
        "KUNING" to 0xFFFBBC05.toInt(),
    )
    private var wordIdx = 0
    private var inkIdx = 0
    private var timeLeft = 25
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
        timeLeft = 25
        isGameOverState = false
        nextRound()
        notifyScore(0, "25d")
        mainHandler.postDelayed(timer, 1000L)
        invalidate()
    }

    private fun nextRound() {
        wordIdx = Random.nextInt(items.size)
        inkIdx = if (Random.nextBoolean()) wordIdx else Random.nextInt(items.size)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)

        textPaint.color = colorSubText
        textPaint.textSize = sp(13f)
        canvas.drawText("Apakah warna & teks cocok?", w / 2f, h * 0.22f, textPaint)

        textPaint.color = items[inkIdx].second
        textPaint.textSize = sp(32f)
        canvas.drawText(items[wordIdx].first, w / 2f, h * 0.45f, textPaint)

        val btnY = h * 0.68f
        val btnH = dp(52f)
        val gap = dp(12f)
        val btnW = (w - dp(32f) - gap) / 2f

        paint.style = Paint.Style.FILL
        paint.color = 0xFFEA4335.toInt()
        tempRect.set(dp(16f), btnY, dp(16f) + btnW, btnY + btnH)
        canvas.drawRoundRect(tempRect, dp(16f), dp(16f), paint)
        textPaint.color = Color.WHITE
        textPaint.textSize = sp(16f)
        canvas.drawText("BEDA", tempRect.centerX(), tempRect.centerY() + dp(6f), textPaint)

        paint.color = 0xFF34A853.toInt()
        tempRect.set(dp(16f) + btnW + gap, btnY, w - dp(16f), btnY + btnH)
        canvas.drawRoundRect(tempRect, dp(16f), dp(16f), paint)
        canvas.drawText("SAMA", tempRect.centerX(), tempRect.centerY() + dp(6f), textPaint)

        if (isGameOverState) {
            drawOverlayBanner(canvas, "Selesai!", "Skor: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val btnY = height * 0.68f
        if (event.y >= btnY && event.y <= btnY + dp(56f)) {
            val answeredMatch = event.x > width / 2f
            val correct = (wordIdx == inkIdx) == answeredMatch
            if (correct) {
                notifyScore(currentScore + 1, "Benar! (${timeLeft}d)")
            } else {
                timeLeft = (timeLeft - 2).coerceAtLeast(0)
                notifyScore(currentScore, "Kurang tepat −2d")
                if (timeLeft <= 0) triggerGameOver(currentScore)
            }
            nextRound()
            invalidate()
        }
        performClick()
        return true
    }
}

/** 17. Piano Tiles — 4 lajur, ketuk ubin hitam sebelum lewat bawah */
@SuppressLint("ViewConstructor")
class PianoTilesGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private data class Tile(val lane: Int, var y: Float, var hit: Boolean = false)
    private val tiles = mutableListOf<Tile>()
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
        tiles.clear()
        tick = 0
        isGameOverState = false
        tiles.add(Tile(Random.nextInt(4), 0.1f))
        notifyScore(0, "Ketuk ubin hitam")
        invalidate()
    }

    private fun update() {
        tick++
        val speed = 0.0085f + (currentScore * 0.00025f).coerceAtMost(0.015f)
        if (tiles.isEmpty() || tiles.last().y > 0.24f) {
            tiles.add(Tile(Random.nextInt(4), -0.22f))
        }
        tiles.forEach { t ->
            t.y += speed
            if (!t.hit && t.y > 0.96f) {
                triggerGameOver(currentScore)
                return
            }
        }
        tiles.removeAll { it.hit && it.y > 1.05f }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val laneW = w / 4f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1f)
        paint.color = colorBorder
        for (i in 1..3) canvas.drawLine(laneW * i, 0f, laneW * i, h, paint)

        paint.style = Paint.Style.FILL
        tiles.forEach { t ->
            paint.color = if (t.hit) colorCardHigh else 0xFF2C1D14.toInt()
            tempRect.set(t.lane * laneW + dp(2f), t.y * h, (t.lane + 1) * laneW - dp(2f), (t.y + 0.22f) * h)
            canvas.drawRoundRect(tempRect, dp(6f), dp(6f), paint)
        }
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Terlewat!", "Skor: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val lane = (event.x / (width / 4f)).toInt().coerceIn(0, 3)
        val fy = event.y / height
        val hitTile = tiles.firstOrNull { !it.hit && it.lane == lane && fy >= it.y - 0.04f && fy <= it.y + 0.26f }
        if (hitTile != null) {
            hitTile.hit = true
            notifyScore(currentScore + 1, "Mantap!")
            invalidate()
        } else {
            triggerGameOver(currentScore)
        }
        performClick()
        return true
    }
}

/** 18. Aim Target — Ketuk target bulat sebelum waktu habis (25 dtk) */
@SuppressLint("ViewConstructor")
class AimTargetGameView(context: Context, info: MiniGameInfo) : GameHostView(context, info) {
    private var tx = 0.5f
    private var ty = 0.5f
    private var timeLeft = 25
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
        timeLeft = 25
        isGameOverState = false
        moveTarget()
        notifyScore(0, "25d")
        mainHandler.postDelayed(timer, 1000L)
        invalidate()
    }

    private fun moveTarget() {
        tx = Random.nextFloat() * 0.72f + 0.14f
        ty = Random.nextFloat() * 0.68f + 0.16f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(colorBg)
        val cx = tx * w
        val cy = ty * h
        val r = dp(26f)
        paint.style = Paint.Style.FILL
        paint.color = 0xFFEA4335.toInt()
        canvas.drawCircle(cx, cy, r, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, r * 0.66f, paint)
        paint.color = 0xFFEA4335.toInt()
        canvas.drawCircle(cx, cy, r * 0.34f, paint)
        if (isGameOverState) {
            drawOverlayBanner(canvas, "Waktu Habis!", "Target: $currentScore")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (isGameOverState) {
            restartGame()
            performClick()
            return true
        }
        val d = hypot(event.x - tx * width, event.y - ty * height)
        if (d <= dp(36f)) {
            notifyScore(currentScore + 1, "${timeLeft}d")
            moveTarget()
            invalidate()
        }
        performClick()
        return true
    }
}
