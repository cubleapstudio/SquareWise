package com.chesscub.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chesscub.engine.EloCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chess_cub_settings",
    produceMigrations = { emptyList() },
)

data class AppSettings(
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = false,
    val captureAnimationMode: CaptureAnimationMode = CaptureAnimationMode.ALWAYS,
    val whiteTrainingWheels: Boolean = true,
    val blackTrainingWheels: Boolean = true,
    val tabletopFlipDefault: Boolean = true,
    val playerElo: Int = EloCalculator.DEFAULT_PLAYER_ELO,
    val ratedGamesPlayed: Int = 0,
    val ratedWins: Int = 0,
    val ratedDraws: Int = 0,
    val ratedLosses: Int = 0,
)

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val CAPTURE_MODE = stringPreferencesKey("capture_animation_mode")
        val WHITE_COACH = booleanPreferencesKey("white_training_wheels")
        val BLACK_COACH = booleanPreferencesKey("black_training_wheels")
        val TABLETOP_FLIP = booleanPreferencesKey("tabletop_flip_default")
        val PLAYER_ELO = intPreferencesKey("player_elo")
        val RATED_GAMES = intPreferencesKey("rated_games_played")
        val RATED_WINS = intPreferencesKey("rated_wins")
        val RATED_DRAWS = intPreferencesKey("rated_draws")
        val RATED_LOSSES = intPreferencesKey("rated_losses")
    }

    val settings: Flow<AppSettings> = dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val modeName = prefs[Keys.CAPTURE_MODE]
            val mode = CaptureAnimationMode.entries.firstOrNull { it.name == modeName }
                ?: CaptureAnimationMode.ALWAYS
            AppSettings(
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: false,
                captureAnimationMode = mode,
                whiteTrainingWheels = prefs[Keys.WHITE_COACH] ?: true,
                blackTrainingWheels = prefs[Keys.BLACK_COACH] ?: true,
                tabletopFlipDefault = prefs[Keys.TABLETOP_FLIP] ?: true,
                playerElo = prefs[Keys.PLAYER_ELO] ?: EloCalculator.DEFAULT_PLAYER_ELO,
                ratedGamesPlayed = prefs[Keys.RATED_GAMES] ?: 0,
                ratedWins = prefs[Keys.RATED_WINS] ?: 0,
                ratedDraws = prefs[Keys.RATED_DRAWS] ?: 0,
                ratedLosses = prefs[Keys.RATED_LOSSES] ?: 0,
            )
        }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VOICE_ENABLED] = enabled }
    }

    suspend fun setCaptureAnimationMode(mode: CaptureAnimationMode) {
        dataStore.edit { it[Keys.CAPTURE_MODE] = mode.name }
    }

    suspend fun setTrainingWheels(isWhite: Boolean, enabled: Boolean) {
        dataStore.edit {
            if (isWhite) it[Keys.WHITE_COACH] = enabled else it[Keys.BLACK_COACH] = enabled
        }
    }

    suspend fun setTabletopFlipDefault(enabled: Boolean) {
        dataStore.edit { it[Keys.TABLETOP_FLIP] = enabled }
    }

    suspend fun recordRatedGameResult(
        opponentElo: Int,
        actualScore: Double,
    ): EloCalculator.EloUpdateResult {
        lateinit var result: EloCalculator.EloUpdateResult
        dataStore.edit { prefs ->
            val currentElo = prefs[Keys.PLAYER_ELO] ?: EloCalculator.DEFAULT_PLAYER_ELO
            val gamesPlayed = prefs[Keys.RATED_GAMES] ?: 0
            result = EloCalculator.calculateUpdate(
                playerElo = currentElo,
                opponentElo = opponentElo,
                actualScore = actualScore,
                gamesPlayed = gamesPlayed,
            )
            prefs[Keys.PLAYER_ELO] = result.newElo
            prefs[Keys.RATED_GAMES] = gamesPlayed + 1
            when {
                actualScore >= 0.99 -> prefs[Keys.RATED_WINS] = (prefs[Keys.RATED_WINS] ?: 0) + 1
                actualScore >= 0.49 -> prefs[Keys.RATED_DRAWS] = (prefs[Keys.RATED_DRAWS] ?: 0) + 1
                else -> prefs[Keys.RATED_LOSSES] = (prefs[Keys.RATED_LOSSES] ?: 0) + 1
            }
        }
        return result
    }

}
