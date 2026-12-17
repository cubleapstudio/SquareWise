package com.chesscub.app

import android.app.Application
import com.chesscub.app.audio.AndroidSoundAndVoiceManager
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.data.BillingGateway
import com.chesscub.data.PlayBillingGateway
import com.chesscub.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ChessCubApplication : Application() {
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

    val billingGateway: BillingGateway by lazy {
        PlayBillingGateway(
            context = this,
            settingsRepository = settingsRepository,
        )
    }

    val audioManager: AndroidSoundAndVoiceManager by lazy {
        AndroidSoundAndVoiceManager(this)
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            val initialSettings = settingsRepository.settings.first()
            audioManager.soundEnabled = initialSettings.soundEnabled
            audioManager.voiceEnabled = initialSettings.voiceEnabled
            billingGateway.restorePurchases()
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        audioManager.release()
    }
}
