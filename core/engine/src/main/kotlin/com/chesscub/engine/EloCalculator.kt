package com.chesscub.engine

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Standard ELO rating calculator and custom engine strength mapper.
 */
object EloCalculator {
    const val DEFAULT_PLAYER_ELO = 800
    const val MIN_ELO = 100
    const val MAX_ELO = 3000

    data class EloUpdateResult(
        val previousElo: Int,
        val newElo: Int,
        val delta: Int,
    )

    data class CustomStrengthPreset(
        val searchDepth: Int,
        val blunderChance: Float,
        val softmaxTemperature: Float,
    )

    fun expectedScore(playerElo: Int, opponentElo: Int): Double {
        return 1.0 / (1.0 + 10.0.pow((opponentElo - playerElo) / 400.0))
    }

    fun calculateUpdate(
        playerElo: Int,
        opponentElo: Int,
        actualScore: Double,
        gamesPlayed: Int = 0,
    ): EloUpdateResult {
        val clampedScore = actualScore.coerceIn(0.0, 1.0)
        val kFactor = if (gamesPlayed < 10) 40 else 24
        val expected = expectedScore(playerElo, opponentElo)
        val rawDelta = (kFactor * (clampedScore - expected)).roundToInt()
        val newElo = (playerElo + rawDelta).coerceIn(MIN_ELO, MAX_ELO)
        return EloUpdateResult(
            previousElo = playerElo,
            newElo = newElo,
            delta = newElo - playerElo,
        )
    }

    fun presetForTargetElo(targetElo: Int): CustomStrengthPreset {
        val elo = targetElo.coerceIn(200, 2200)
        val depth = when {
            elo < 450 -> 1
            elo < 900 -> 2
            elo < 1500 -> 3
            else -> 4
        }
        val blunder = when {
            elo >= 1700 -> 0.0f
            elo <= 200 -> 0.55f
            else -> ((1700 - elo) / 1500f * 0.55f).coerceIn(0.0f, 0.60f)
        }
        val temp = when {
            elo >= 1700 -> 0.0f
            elo <= 200 -> 2.2f
            else -> ((1700 - elo) / 1500f * 2.2f).coerceIn(0.0f, 2.2f)
        }
        return CustomStrengthPreset(
            searchDepth = depth,
            blunderChance = blunder,
            softmaxTemperature = temp,
        )
    }
}
