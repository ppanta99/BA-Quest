package com.example.ui.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure on-device PCM synthesizer that plays warm, musical celebration chimes when the user
 * earns a 10-level milestone badge (Levels 10–90) and a richer triumphal fanfare when the user
 * reaches Level 100 ("Passed the BA Quest!").
 *
 * Requires zero external audio assets, zero network calls, and zero extra Android permissions.
 */
object CelebrationSoundPlayer {

    private const val SAMPLE_RATE = 22_050

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var activeJob: Job? = null

    private data class NoteEvent(
        val freqHz: Double,
        val startSec: Double,
        val durationSec: Double,
        val amplitude: Double = 0.28
    )

    fun playMilestoneCelebration(isGrandVictory: Boolean) {
        activeJob?.cancel()
        activeJob = scope.launch {
            val pcm = if (isGrandVictory) {
                synthesizeGrandVictoryFanfare()
            } else {
                synthesizeMilestoneBadgeChime()
            }
            if (!isActive) return@launch
            playPcmBuffer(pcm)
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
    }

    /**
     * Warm bell-like ascending C-major arpeggio + soft chord sparkle (~1.15s) for Levels 10–90.
     */
    private fun synthesizeMilestoneBadgeChime(): ShortArray {
        val notes = listOf(
            NoteEvent(523.25, startSec = 0.00, durationSec = 0.36, amplitude = 0.26), // C5
            NoteEvent(659.25, startSec = 0.11, durationSec = 0.38, amplitude = 0.26), // E5
            NoteEvent(783.99, startSec = 0.22, durationSec = 0.42, amplitude = 0.27), // G5
            NoteEvent(1046.50, startSec = 0.34, durationSec = 0.72, amplitude = 0.30), // C6
            // Shimmering final triad harmony
            NoteEvent(523.25, startSec = 0.34, durationSec = 0.70, amplitude = 0.14), // C5
            NoteEvent(659.25, startSec = 0.34, durationSec = 0.70, amplitude = 0.14), // E5
            NoteEvent(783.99, startSec = 0.34, durationSec = 0.70, amplitude = 0.14)  // G5
        )
        return renderNotes(notes, totalDurationSec = 1.15)
    }

    /**
     * Triumphal multi-phrase fanfare + sustained C-major9 chord (~2.15s) for Level 100 Victory.
     */
    private fun synthesizeGrandVictoryFanfare(): ShortArray {
        val notes = listOf(
            // Opening heraldic triad
            NoteEvent(523.25, startSec = 0.00, durationSec = 0.22, amplitude = 0.24), // C5
            NoteEvent(659.25, startSec = 0.12, durationSec = 0.22, amplitude = 0.24), // E5
            NoteEvent(783.99, startSec = 0.24, durationSec = 0.26, amplitude = 0.26), // G5
            // Celebratory climb
            NoteEvent(1046.50, startSec = 0.38, durationSec = 0.28, amplitude = 0.28), // C6
            NoteEvent(880.00, startSec = 0.56, durationSec = 0.24, amplitude = 0.24), // A5
            NoteEvent(987.77, startSec = 0.72, durationSec = 0.24, amplitude = 0.26), // B5
            // Grand triumphant final chord (C major + shimmering octave & 9th)
            NoteEvent(261.63, startSec = 0.90, durationSec = 1.20, amplitude = 0.18), // C4 bass warmth
            NoteEvent(523.25, startSec = 0.90, durationSec = 1.20, amplitude = 0.18), // C5
            NoteEvent(659.25, startSec = 0.90, durationSec = 1.20, amplitude = 0.17), // E5
            NoteEvent(783.99, startSec = 0.90, durationSec = 1.20, amplitude = 0.17), // G5
            NoteEvent(1046.50, startSec = 0.90, durationSec = 1.22, amplitude = 0.26), // C6
            NoteEvent(1174.66, startSec = 0.94, durationSec = 1.10, amplitude = 0.10), // D6 sparkle
            NoteEvent(1318.51, startSec = 0.98, durationSec = 1.05, amplitude = 0.11)  // E6 shimmer
        )
        return renderNotes(notes, totalDurationSec = 2.18)
    }

    private fun renderNotes(notes: List<NoteEvent>, totalDurationSec: Double): ShortArray {
        val totalSamples = (totalDurationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt().coerceIn(0, totalSamples - 1)
            val noteSamples = (note.durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val endIdx = min(totalSamples, startIdx + noteSamples)
            val omega = 2.0 * PI * note.freqHz / SAMPLE_RATE

            for (i in startIdx until endIdx) {
                val localIdx = i - startIdx
                val tSec = localIdx.toDouble() / SAMPLE_RATE
                val progress = localIdx.toDouble() / noteSamples.toDouble()

                // Crisp 12ms attack + warm bell exponential decay + gentle tail fade-out
                val attack = (tSec / 0.012).coerceIn(0.0, 1.0)
                val decay = exp(-3.4 * tSec)
                val tailFade = if (progress > 0.85) ((1.0 - progress) / 0.15).coerceIn(0.0, 1.0) else 1.0
                val env = attack * decay * tailFade

                // Fundamental + warm 2nd harmonic + crystalline 3rd harmonic bell tone
                val wave = 0.72 * sin(omega * localIdx) +
                    0.20 * sin(2.0 * omega * localIdx) +
                    0.08 * sin(3.0 * omega * localIdx)

                mix[i] += wave * note.amplitude * env
            }
        }

        // Normalize softly to prevent clipping while preserving full clarity
        var peak = 0.0
        for (sample in mix) {
            val absVal = kotlin.math.abs(sample)
            if (absVal > peak) peak = absVal
        }
        val gain = if (peak > 0.92) 0.92 / peak else 1.0

        return ShortArray(totalSamples) { i ->
            val clamped = (mix[i] * gain).coerceIn(-1.0, 1.0)
            (clamped * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun playPcmBuffer(pcm: ShortArray) {
        runCatching {
            val bufferBytes = pcm.size * 2
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()

            try {
                audioTrack.write(pcm, 0, pcm.size)
                audioTrack.play()
                val durationMs = (pcm.size.toLong() * 1000L / SAMPLE_RATE) + 120L
                Thread.sleep(durationMs)
            } finally {
                runCatching {
                    if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        audioTrack.stop()
                    }
                }
                audioTrack.release()
            }
        }
    }
}
