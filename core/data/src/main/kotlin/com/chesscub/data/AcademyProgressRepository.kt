package com.chesscub.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AcademyProgress(
    val questStars: Map<String, Int> = emptyMap(),
    val boardSetupStars: Int = 0,
    val kingdomPassUnlocked: Boolean = false,
) {
    val totalStars: Int
        get() = questStars.values.sum() + boardSetupStars
}

private const val BOARD_SETUP_QUEST_ID = "__board_setup__"

/**
 * Room + DataStore backed progress repository designed with a `profileId` namespace
 * so multi-kid / classroom profiles can be added seamlessly.
 */
class AcademyProgressRepository(
    context: Context,
    private val settingsRepository: SettingsRepository,
    private val dao: ChessCubDao,
    private val profileId: String = "default",
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            dao.insertProfileIfMissing(
                PlayerProfileEntity(
                    id = profileId,
                    displayName = "Player 1",
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
            migrateLegacySharedPrefsIfNeeded(context.applicationContext)
        }
    }

    val progress: StateFlow<AcademyProgress> = combine(
        dao.observeQuestProgress(profileId),
        settingsRepository.settings,
    ) { entries, appSettings ->
        val setupStars = entries.firstOrNull { it.questId == BOARD_SETUP_QUEST_ID }?.stars ?: 0
        val questMap = entries
            .filter { it.questId != BOARD_SETUP_QUEST_ID }
            .associate { it.questId to it.stars }
        AcademyProgress(
            questStars = questMap,
            boardSetupStars = setupStars,
            kingdomPassUnlocked = appSettings.kingdomPassUnlocked,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = AcademyProgress(),
    )

    fun recordQuestStars(questId: String, stars: Int) {
        val clamped = stars.coerceIn(0, 3)
        val existing = progress.value.questStars[questId] ?: 0
        if (clamped <= existing) return
        scope.launch {
            dao.upsertQuestProgress(
                QuestProgressEntity(
                    profileId = profileId,
                    questId = questId,
                    stars = clamped,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun recordBoardSetupStars(stars: Int) {
        val clamped = stars.coerceIn(0, 3)
        if (clamped <= progress.value.boardSetupStars) return
        scope.launch {
            dao.upsertQuestProgress(
                QuestProgressEntity(
                    profileId = profileId,
                    questId = BOARD_SETUP_QUEST_ID,
                    stars = clamped,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun setKingdomPassUnlocked(unlocked: Boolean) {
        scope.launch {
            settingsRepository.setKingdomPassUnlocked(unlocked)
        }
    }

    fun saveCompletedGame(
        modeLabel: String,
        botId: String?,
        outcomeLabel: String,
        totalPlies: Int,
        turningPointHeadline: String?,
        pgnMoves: String,
    ) {
        scope.launch {
            dao.insertSavedGame(
                SavedGameEntity(
                    profileId = profileId,
                    modeLabel = modeLabel,
                    botId = botId,
                    outcomeLabel = outcomeLabel,
                    totalPlies = totalPlies,
                    turningPointHeadline = turningPointHeadline,
                    pgnMoves = pgnMoves,
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    private suspend fun migrateLegacySharedPrefsIfNeeded(appContext: Context) {
        val legacyPrefs = appContext.getSharedPreferences(
            "chess_cub_progress_$profileId",
            Context.MODE_PRIVATE,
        )
        if (legacyPrefs.getBoolean("migrated_to_room", false)) return

        val now = System.currentTimeMillis()
        for ((key, value) in legacyPrefs.all) {
            if (key.startsWith("quest_") && value is Int && value > 0) {
                dao.upsertQuestProgress(
                    QuestProgressEntity(
                        profileId = profileId,
                        questId = key.removePrefix("quest_"),
                        stars = value.coerceIn(0, 3),
                        updatedAtEpochMs = now,
                    ),
                )
            }
        }
        val setupStars = legacyPrefs.getInt("board_setup_stars", 0)
        if (setupStars > 0) {
            dao.upsertQuestProgress(
                QuestProgressEntity(
                    profileId = profileId,
                    questId = BOARD_SETUP_QUEST_ID,
                    stars = setupStars.coerceIn(0, 3),
                    updatedAtEpochMs = now,
                ),
            )
        }
        legacyPrefs.edit { putBoolean("migrated_to_room", true) }
    }

    companion object {
        fun create(
            context: Context,
            settingsRepository: SettingsRepository,
            profileId: String = "default",
        ): AcademyProgressRepository {
            val db = ChessCubDatabase.create(context)
            return AcademyProgressRepository(
                context = context,
                settingsRepository = settingsRepository,
                dao = db.dao(),
                profileId = profileId,
            )
        }
    }
}
