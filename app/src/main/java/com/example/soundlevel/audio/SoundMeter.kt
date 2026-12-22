package com.example.soundlevel.audio

import android.Manifest
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.max

/**
 * Reads the microphone and emits one approximate dB SPL value about every 100 ms.
 *
 * The flow is cold: the microphone is opened when collection starts and released
 * when the collector is cancelled.
 */
class SoundMeter(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun levels(): Flow<Float> = flow {
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, ENCODING)
        if (minBuffer <= 0) error("This device does not support 16-bit mono recording at $SAMPLE_RATE Hz")

        // Buffer size is in bytes; a 16-bit sample is 2 bytes. Keep room for two chunks.
        val bufferBytes = max(minBuffer, CHUNK_SAMPLES * 2 * 2)
        val record = AudioRecord(audioSource(), SAMPLE_RATE, CHANNEL, ENCODING, bufferBytes)
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            error("Could not open the microphone")
        }

        val buffer = ShortArray(CHUNK_SAMPLES)
        try {
            record.startRecording()
            while (currentCoroutineContext().isActive) {
                var filled = 0
                while (filled < CHUNK_SAMPLES) {
                    val n = record.read(buffer, filled, CHUNK_SAMPLES - filled)
                    if (n < 0) error("Microphone read failed (code $n)")
                    filled += n
                }
                emit(DbMath.dbfsToSpl(DbMath.rmsToDbfs(DbMath.rms(buffer, filled))))
            }
        } finally {
            try {
                record.stop()
            } catch (_: IllegalStateException) {
                // Recording never started; nothing to stop.
            }
            record.release()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Prefers the UNPROCESSED source (no gain control or noise suppression). Falls back to
     * VOICE_RECOGNITION, which is also required to have automatic gain control turned off.
     */
    private fun audioSource(): Int {
        val unprocessed = audioManager.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
        return if (unprocessed.toBoolean()) {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.VOICE_RECOGNITION
        }
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        const val CHUNK_SAMPLES = SAMPLE_RATE / 10 // ~100 ms
    }
}
