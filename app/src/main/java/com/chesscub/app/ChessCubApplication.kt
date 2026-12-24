package com.chesscub.app

import android.app.Application
import android.util.Log
import com.chesscub.app.audio.AndroidSoundAndVoiceManager
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ChessLabApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(this)
    }

    val progressRepository: AcademyProgressRepository by lazy {
        AcademyProgressRepository.create(
            context = this,
            settingsRepository = settingsRepository,
        )
    }

    val audioManager: AndroidSoundAndVoiceManager by lazy {
        AndroidSoundAndVoiceManager(this)
    }

    override fun onCreate() {
        super.onCreate()
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val file = java.io.File(filesDir, "chesslab-crash.txt")
                file.writeText(
                    buildString {
                        append("thread=")
                        append(thread.name)
                        append('\n')
                        append(throwable.stackTraceToString())
                    },
                )
                Log.e("ChessLabCrash", "Uncaught application exception", throwable)
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
        appScope.launch {
            val initialSettings = settingsRepository.settings.first()
            audioManager.soundEnabled = initialSettings.soundEnabled
            audioManager.voiceEnabled = initialSettings.voiceEnabled
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        audioManager.release()
    }
}
