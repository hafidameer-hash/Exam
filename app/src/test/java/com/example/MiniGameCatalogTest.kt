package com.example

import com.example.games.GameCategory
import com.example.games.GameScoreHelper
import com.example.games.MiniGameCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniGameCatalogTest {

    @Test
    fun catalogHasAtLeastTwentyUniqueGames() {
        val games = MiniGameCatalog.allGames
        assertTrue("Expected at least 20 games, found ${games.size}", games.size >= 20)
        assertEquals(24, games.size)

        val uniqueIds = games.map { it.id }.toSet()
        assertEquals("Game IDs must be unique", games.size, uniqueIds.size)

        games.forEach { game ->
            assertTrue(game.title.isNotBlank())
            assertTrue(game.subtitle.isNotBlank())
            assertTrue(game.badge.isNotBlank())
            assertTrue(game.category != GameCategory.ALL)
            assertNotNull(MiniGameCatalog.byId(game.id))
        }
        assertNull(MiniGameCatalog.byId("tidak_ada"))
    }

    @Test
    fun catalogCoversAllFourCategoriesEvenly() {
        val byCategory = MiniGameCatalog.allGames.groupBy { it.category }
        assertEquals(6, byCategory[GameCategory.ARCADE]?.size)
        assertEquals(6, byCategory[GameCategory.PUZZLE]?.size)
        assertEquals(6, byCategory[GameCategory.REFLEX]?.size)
        assertEquals(6, byCategory[GameCategory.CLASSIC]?.size)
    }

    @Test
    fun isBetterScoreHandlesHigherAndLowerModes() {
        // Higher is better (e.g., Snake, 2048)
        assertTrue(GameScoreHelper.isBetterScore(candidate = 10, currentBest = null, higherIsBetter = true))
        assertTrue(GameScoreHelper.isBetterScore(candidate = 10, currentBest = 0, higherIsBetter = true))
        assertTrue(GameScoreHelper.isBetterScore(candidate = 25, currentBest = 10, higherIsBetter = true))
        assertFalse(GameScoreHelper.isBetterScore(candidate = 10, currentBest = 10, higherIsBetter = true))
        assertFalse(GameScoreHelper.isBetterScore(candidate = 5, currentBest = 10, higherIsBetter = true))
        assertFalse(GameScoreHelper.isBetterScore(candidate = 0, currentBest = null, higherIsBetter = true))

        // Lower is better (e.g., Reaction Test ms, Memory Match moves)
        assertTrue(GameScoreHelper.isBetterScore(candidate = 250, currentBest = null, higherIsBetter = false))
        assertTrue(GameScoreHelper.isBetterScore(candidate = 180, currentBest = 250, higherIsBetter = false))
        assertFalse(GameScoreHelper.isBetterScore(candidate = 250, currentBest = 250, higherIsBetter = false))
        assertFalse(GameScoreHelper.isBetterScore(candidate = 300, currentBest = 250, higherIsBetter = false))
        assertFalse(GameScoreHelper.isBetterScore(candidate = 0, currentBest = 250, higherIsBetter = false))
    }

    @Test
    fun formatScoreAppendsGameUnit() {
        val reaction = MiniGameCatalog.byId("reaction")!!
        val snake = MiniGameCatalog.byId("snake")!!
        val memory = MiniGameCatalog.byId("memory")!!
        assertEquals("215 ms", GameScoreHelper.formatScore(reaction, 215))
        assertEquals("42", GameScoreHelper.formatScore(snake, 42))
        assertEquals("14 lkh", GameScoreHelper.formatScore(memory, 14))
    }
}
