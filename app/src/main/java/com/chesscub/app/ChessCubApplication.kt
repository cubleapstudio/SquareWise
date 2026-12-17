package com.chesscub.app

import android.app.Application
import com.chesscub.app.audio.AndroidSoundAndVoiceManager
import com.chesscub.data.AcademyProgressRepository

class ChessCubApplication : Application() {
    val audioManager: AndroidSoundAndVoiceManager by lazy {
        AndroidSoundAndVoiceManager(this)
    }

    val progressRepository: AcademyProgressRepository by lazy {
        AcademyProgressRepository(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        audioManager.release()
    }
}
