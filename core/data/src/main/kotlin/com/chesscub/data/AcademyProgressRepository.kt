package com.chesscub.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AcademyProgress(
    val questStars: Map<String, Int> = emptyMap(),
    val boardSetupStars: Int = 0,
    val kingdomPassUnlocked: Boolean = false,
) {
    val totalStars: Int
        get() = questStars.values.sum() + boardSetupStars
}

/**
 * Local offline progress repository designed with a `profileId` namespace
 * so future multi-kid / classroom profiles can be added seamlessly.
 */
class AcademyProgressRepository(
    context: Context,
    private val profileId: String = "default",
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "chess_cub_progress_$profileId",
        Context.MODE_PRIVATE,
    )

    private val _progress = MutableStateFlow(loadInitial())
    val progress: StateFlow<AcademyProgress> = _progress.asStateFlow()

    fun recordQuestStars(questId: String, stars: Int) {
        val clamped = stars.coerceIn(0, 3)
        val existing = _progress.value.questStars[questId] ?: 0
        if (clamped <= existing) return
        prefs.edit { putInt("quest_$questId", clamped) }
        _progress.update {
            it.copy(questStars = it.questStars + (questId to clamped))
        }
    }

    fun recordBoardSetupStars(stars: Int) {
        val clamped = stars.coerceIn(0, 3)
        if (clamped <= _progress.value.boardSetupStars) return
        prefs.edit { putInt("board_setup_stars", clamped) }
        _progress.update { it.copy(boardSetupStars = clamped) }
    }

    fun setKingdomPassUnlocked(unlocked: Boolean) {
        prefs.edit { putBoolean("kingdom_pass_unlocked", unlocked) }
        _progress.update { it.copy(kingdomPassUnlocked = unlocked) }
    }

    private fun loadInitial(): AcademyProgress {
        val all = prefs.all
        val quests = buildMap {
            for ((k, v) in all) {
                if (k.startsWith("quest_") && v is Int) {
                    put(k.removePrefix("quest_"), v)
                }
            }
        }
        return AcademyProgress(
            questStars = quests,
            boardSetupStars = prefs.getInt("board_setup_stars", 0),
            kingdomPassUnlocked = prefs.getBoolean("kingdom_pass_unlocked", false),
        )
    }
}
