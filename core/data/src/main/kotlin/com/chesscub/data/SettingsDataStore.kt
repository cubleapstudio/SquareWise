package com.chesscub.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chess_cub_settings",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = "chess_cub_progress_default",
                keysToMigrate = setOf("kingdom_pass_unlocked"),
            ),
        )
    },
)

data class AppSettings(
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = false,
    val captureAnimationMode: CaptureAnimationMode = CaptureAnimationMode.ALWAYS,
    val whiteTrainingWheels: Boolean = true,
    val blackTrainingWheels: Boolean = true,
    val tabletopFlipDefault: Boolean = true,
    val kingdomPassUnlocked: Boolean = false,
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
        val KINGDOM_PASS = booleanPreferencesKey("kingdom_pass_unlocked")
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
                kingdomPassUnlocked = prefs[Keys.KINGDOM_PASS] ?: false,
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

    suspend fun setKingdomPassUnlocked(unlocked: Boolean) {
        dataStore.edit { it[Keys.KINGDOM_PASS] = unlocked }
    }
}
