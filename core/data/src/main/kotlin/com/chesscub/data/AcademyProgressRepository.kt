package com.chesscub.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.chesscub.engine.RepetitionState
import com.chesscub.engine.SpacedRepetition

data class AcademyProgress(
    val questStars: Map<String, Int> = emptyMap(),
    val boardSetupStars: Int = 0,
) {
    val totalStars: Int
        get() = questStars.values.sum() + boardSetupStars
}

private const val BOARD_SETUP_QUEST_ID = "__board_setup__"

/**
 * Room + DataStore backed progress repository designed with a `profileId` namespace
 * so saved learning progress remains isolated and extensible.
 */
class AcademyProgressRepository(
    context: Context,
    private val settingsRepository: SettingsRepository,
    private val dao: ChessLabDao,
    private val profileId: String = "default",
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val progress: StateFlow<AcademyProgress> = combine(
        dao.observeQuestProgress(profileId),
        settingsRepository.settings,
    ) { entries, _ ->
        val setupStars = entries.firstOrNull { it.questId == BOARD_SETUP_QUEST_ID }?.stars ?: 0
        val questMap = entries
            .filter { it.questId != BOARD_SETUP_QUEST_ID }
            .associate { it.questId to it.stars }
        AcademyProgress(
            questStars = questMap,
            boardSetupStars = setupStars,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = AcademyProgress(),
    )

    val recentGames: Flow<List<SavedGameEntity>> = dao.observeRecentGames(profileId)

    val spacedRepetition: StateFlow<List<SpacedRepetitionEntity>> =
        dao.observeSpacedRepetition(profileId).stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val dueSpacedReviews = MutableStateFlow<List<SpacedRepetitionEntity>>(emptyList())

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
        scope.launch {
            spacedRepetition.collect { entries ->
                dueSpacedReviews.value = entries.filter { it.dueAtEpochMs <= System.currentTimeMillis() }
            }
        }
        scope.launch {
            while (true) {
                delay(60_000L)
                dueSpacedReviews.value =
                    spacedRepetition.value.filter { it.dueAtEpochMs <= System.currentTimeMillis() }
            }
        }
    }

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

    fun recordQuestAttempt(questId: String, stars: Int) {
        val now = System.currentTimeMillis()
        val existing = spacedRepetition.value.firstOrNull { it.motifId == questId }
        val result = SpacedRepetition.next(
            state = RepetitionState(
                intervalDays = existing?.intervalDays ?: 0,
                lapses = existing?.lapses ?: 0,
                successfulReviews = existing?.successfulReviews ?: 0,
            ),
            succeeded = stars > 0,
            stars = stars,
            nowEpochMs = now,
        )
        scope.launch {
            dao.upsertSpacedRepetition(
                SpacedRepetitionEntity(
                    profileId = profileId,
                    motifId = questId,
                    intervalDays = result.intervalDays,
                    lapses = result.lapses,
                    successfulReviews = result.successfulReviews,
                    dueAtEpochMs = result.dueAtEpochMs,
                    lastResult = if (stars > 0) "SUCCESS_$stars" else "LAPSE",
                    updatedAtEpochMs = now,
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
            val db = ChessLabDatabase.create(context)
            return AcademyProgressRepository(
                context = context,
                settingsRepository = settingsRepository,
                dao = db.dao(),
                profileId = profileId,
            )
        }
    }
}
