package com.chesscub.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import com.chesscub.engine.PieceType
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    MOVE,
    CAPTURE,
    CASTLE,
    CHECK,
    VICTORY,
    OOPS,
    ELEPHANT_TRUMPET,
    HORSE_NEIGH,
    QUEEN_SPARKLE,
    BISHOP_WHOOSH,
    PAWN_BONK,
    KING_ROAR;

    companion object {
        fun forCaptureBy(attackerType: PieceType): SoundEffect = when (attackerType) {
            PieceType.ROOK -> ELEPHANT_TRUMPET
            PieceType.KNIGHT -> HORSE_NEIGH
            PieceType.QUEEN -> QUEEN_SPARKLE
            PieceType.BISHOP -> BISHOP_WHOOSH
            PieceType.PAWN -> PAWN_BONK
            PieceType.KING -> KING_ROAR
        }
    }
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
    private val ttsReady = AtomicBoolean(false)
    private val released = AtomicBoolean(false)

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

        try {
            tts = TextToSpeech(appContext) { status ->
                if (!released.get() && status == TextToSpeech.SUCCESS) {
                    val langResult = tts?.setLanguage(Locale.US)
                    val ok = langResult != TextToSpeech.LANG_MISSING_DATA &&
                        langResult != TextToSpeech.LANG_NOT_SUPPORTED
                    ttsReady.set(ok)
                    tts?.setSpeechRate(0.95f)
                    tts?.setPitch(1.08f)
                }
            }
        } catch (_: Throwable) {
            ttsReady.set(false)
        }
    }

    override fun playSound(effect: SoundEffect): Int {
        if (released.get() || !soundEnabled) return 0
        val id = soundIds[effect] ?: return 0
        return soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    override fun stopStream(streamId: Int) {
        if (!released.get() && streamId != 0) {
            soundPool.stop(streamId)
        }
    }

    override fun speakHint(text: String) {
        if (released.get() || !voiceEnabled || !ttsReady.get() || text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cubby_hint")
    }

    override fun release() {
        if (!released.compareAndSet(false, true)) return
        soundPool.release()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun loadSynthesizedSounds() {
        val specs = mapOf(
            SoundEffect.MOVE to synthesizeTone(freqStart = 320.0, freqEnd = 220.0, durationMs = 70),
            SoundEffect.CAPTURE to synthesizeTone(freqStart = 520.0, freqEnd = 280.0, durationMs = 150),
            SoundEffect.CASTLE to synthesizeChime(freqs = doubleArrayOf(392.0, 523.25, 659.25), noteMs = 70),
            SoundEffect.CHECK to synthesizeChime(freqs = doubleArrayOf(587.33, 880.0), noteMs = 95),
            SoundEffect.VICTORY to synthesizeChime(freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5), noteMs = 100),
            SoundEffect.OOPS to synthesizeTone(freqStart = 280.0, freqEnd = 190.0, durationMs = 120),
            // Character-specific playful SFX
            SoundEffect.ELEPHANT_TRUMPET to synthesizeTrumpet(),
            SoundEffect.HORSE_NEIGH to synthesizeNeigh(),
            SoundEffect.QUEEN_SPARKLE to synthesizeChime(freqs = doubleArrayOf(783.99, 987.77, 1174.66, 1567.98), noteMs = 65),
            SoundEffect.BISHOP_WHOOSH to synthesizeTone(freqStart = 380.0, freqEnd = 1020.0, durationMs = 240),
            SoundEffect.PAWN_BONK to synthesizeBoing(),
            SoundEffect.KING_ROAR to synthesizeRoar(),
        )
        specs.forEach { (effect, wavBytes) ->
            val file = File(appContext.cacheDir, "sfx_v2_${effect.name.lowercase()}.wav")
            if (!file.exists()) {
                FileOutputStream(file).use { it.write(wavBytes) }
            }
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

    private fun synthesizeTrumpet(): ByteArray {
        val sampleRate = 22050
        val count = (sampleRate * 360) / 1000
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = if (t < 0.45) 260.0 + 360.0 * (t / 0.45) else 620.0 - 150.0 * ((t - 0.45) / 0.55)
            phase += 2.0 * PI * freq / sampleRate
            val brassy = 0.65 * sin(phase) + 0.35 * sin(phase * 2.0) + 0.18 * sin(phase * 3.0)
            val env = sin(PI * t) * exp(-1.2 * t)
            pcm[i] = (brassy * env * 19000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return wrapWav(pcm, sampleRate)
    }

    private fun synthesizeNeigh(): ByteArray {
        val sampleRate = 22050
        val count = (sampleRate * 320) / 1000
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val vibrato = sin(2.0 * PI * 18.0 * t) * 55.0
            val freq = 660.0 - 240.0 * t + vibrato
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t) * exp(-1.5 * t)
            pcm[i] = ((0.7 * sin(phase) + 0.3 * sin(phase * 2.0)) * env * 19000.0)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return wrapWav(pcm, sampleRate)
    }

    private fun synthesizeBoing(): ByteArray {
        val sampleRate = 22050
        val count = (sampleRate * 220) / 1000
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 240.0 + 340.0 * sin(PI * t) + 45.0 * sin(2.0 * PI * 14.0 * t)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-3.0 * t)
            pcm[i] = (sin(phase) * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return wrapWav(pcm, sampleRate)
    }

    private fun synthesizeRoar(): ByteArray {
        val sampleRate = 22050
        val count = (sampleRate * 320) / 1000
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 145.0 - 45.0 * t
            phase += 2.0 * PI * freq / sampleRate
            val rumble = 0.6 * sin(phase) + 0.4 * sin(phase * 1.5) + 0.25 * sin(phase * 2.0)
            val env = sin(PI * t) * exp(-1.4 * t)
            pcm[i] = (rumble * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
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
        buffer.putShort(1)
        buffer.putShort(1)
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
