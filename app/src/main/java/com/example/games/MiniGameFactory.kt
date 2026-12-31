package com.example.games

import android.content.Context

object MiniGameFactory {
    fun createGameView(context: Context, info: MiniGameInfo): GameHostView = when (info.id) {
        // Arcade
        "snake" -> SnakeGameView(context, info)
        "flappy" -> FlappyGameView(context, info)
        "breakout" -> BreakoutGameView(context, info)
        "pong" -> PongGameView(context, info)
        "dodge" -> DodgeBlocksGameView(context, info)
        "catch" -> CatchStarsGameView(context, info)
        // Puzzle
        "g2048" -> Game2048View(context, info)
        "tictactoe" -> TicTacToeGameView(context, info)
        "memory" -> MemoryMatchGameView(context, info)
        "minesweeper" -> MinesweeperGameView(context, info)
        "slide15" -> Slide15GameView(context, info)
        "lightsout" -> LightsOutGameView(context, info)
        // Refleks
        "reaction" -> ReactionGameView(context, info)
        "whack" -> WhackMoleGameView(context, info)
        "taprush" -> TapRushGameView(context, info)
        "colormatch" -> ColorMatchGameView(context, info)
        "pianotiles" -> PianoTilesGameView(context, info)
        "aim" -> AimTargetGameView(context, info)
        // Klasik
        "simon" -> SimonSaysGameView(context, info)
        "connect4" -> ConnectFourGameView(context, info)
        "hangman" -> HangmanGameView(context, info)
        "mathblitz" -> MathBlitzGameView(context, info)
        "rps" -> RpsGameView(context, info)
        "guessnumber" -> GuessNumberGameView(context, info)
        else -> SnakeGameView(context, info)
    }
}
