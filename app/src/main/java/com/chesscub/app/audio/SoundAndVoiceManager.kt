package com.chesscub.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    MOVE,
    CAPTURE,
    CHECK,
    VICTORY,
    OOPS,
}

interface BoardAudioFeedback {
    fun playSound(effect: SoundEffect): Int
    fun stopStream(streamId: Int)
    fun speakHint(text: String)
    fun release()
}

object NoOpBoardAudioFeedback : BoardAudioFeedback {
    override fun playSound(effect: SoundEffect): Int = 0
    override fun stopStream(streamId: Int) = Unit
    override fun speakHint(text: String) = Unit
    override fun release() = Unit
}

class AndroidSoundAndVoiceManager(
    context: Context,
) : BoardAudioFeedback {

    private val appContext = context.applicationContext
    private val soundPool: SoundPool
    private val soundIds = mutableMapOf<SoundEffect, Int>()
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var voiceEnabled: Boolean = true

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        loadSynthesizedSounds()

        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val langResult = tts?.setLanguage(Locale.US)
                ttsReady = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(0.95f)
                tts?.setPitch(1.08f)
            }
        }
    }

    override fun playSound(effect: SoundEffect): Int {
        if (!soundEnabled) return 0
        val id = soundIds[effect] ?: return 0
        return soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    override fun stopStream(streamId: Int) {
        if (streamId != 0) soundPool.stop(streamId)
    }

    override fun speakHint(text: String) {
        if (!voiceEnabled || !ttsReady || text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cubby_hint")
    }

    override fun release() {
        soundPool.release()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun loadSynthesizedSounds() {
        val specs = mapOf(
            SoundEffect.MOVE to synthesizeTone(freqStart = 320.0, freqEnd = 220.0, durationMs = 70),
            SoundEffect.CAPTURE to synthesizeTone(freqStart = 520.0, freqEnd = 280.0, durationMs = 150),
            SoundEffect.CHECK to synthesizeChime(freqs = doubleArrayOf(587.33, 880.0), noteMs = 95),
            SoundEffect.VICTORY to synthesizeChime(freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5), noteMs = 100),
            SoundEffect.OOPS to synthesizeTone(freqStart = 280.0, freqEnd = 190.0, durationMs = 120),
        )
        specs.forEach { (effect, wavBytes) ->
            val file = File(appContext.cacheDir, "sfx_${effect.name.lowercase()}.wav")
            FileOutputStream(file).use { it.write(wavBytes) }
            soundIds[effect] = soundPool.load(file.absolutePath, 1)
        }
    }

    private fun synthesizeTone(freqStart: Double, freqEnd: Double, durationMs: Int): ByteArray {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-4.5 * t)
            pcm[i] = (sin(phase) * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return wrapWav(pcm, sampleRate)
    }

    private fun synthesizeChime(freqs: DoubleArray, noteMs: Int): ByteArray {
        val sampleRate = 22050
        val noteSamples = (sampleRate * noteMs) / 1000
        val pcm = ShortArray(noteSamples * freqs.size)
        for ((idx, freq) in freqs.withIndex()) {
            var phase = 0.0
            val offset = idx * noteSamples
            for (i in 0 until noteSamples) {
                val t = i.toDouble() / noteSamples
                phase += 2.0 * PI * freq / sampleRate
                val env = exp(-3.5 * t)
                pcm[offset + i] = (sin(phase) * env * 20000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return wrapWav(pcm, sampleRate)
    }

    private fun wrapWav(pcm: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)
        buffer.putShort(1) // PCM
        buffer.putShort(1) // Mono
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)
        for (sample in pcm) buffer.putShort(sample)
        return buffer.array()
    }
}
