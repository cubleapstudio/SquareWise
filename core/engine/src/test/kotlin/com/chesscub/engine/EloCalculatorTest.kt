package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EloCalculatorTest {
    @Test
    fun `beating equal opponent increases ELO by half K`() {
        val result = EloCalculator.calculateUpdate(
            playerElo = 800,
            opponentElo = 800,
            actualScore = 1.0,
            gamesPlayed = 0,
        )
        assertEquals(800, result.previousElo)
        assertEquals(820, result.newElo)
        assertEquals(20, result.delta)
    }

    @Test
    fun `losing to much weaker opponent drops ELO more than losing to stronger opponent`() {
        val upsetLoss = EloCalculator.calculateUpdate(
            playerElo = 1200,
            opponentElo = 600,
            actualScore = 0.0,
            gamesPlayed = 15,
        )
        val expectedLoss = EloCalculator.calculateUpdate(
            playerElo = 1200,
            opponentElo = 1800,
            actualScore = 0.0,
            gamesPlayed = 15,
        )
        assertTrue(upsetLoss.delta < expectedLoss.delta)
        assertTrue(upsetLoss.delta <= -20)
    }

    @Test
    fun `presetForTargetElo scales depth up and blunder down with ELO`() {
        val low = EloCalculator.presetForTargetElo(250)
        val high = EloCalculator.presetForTargetElo(1800)
        assertTrue(high.searchDepth > low.searchDepth)
        assertTrue(high.blunderChance < low.blunderChance)
    }
}
