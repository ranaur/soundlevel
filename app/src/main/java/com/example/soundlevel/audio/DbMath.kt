package com.example.soundlevel.audio

import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/** Pure decibel math, kept free of Android types so it can be unit-tested on the JVM. */
object DbMath {
    /** Lowest level reported, in dB relative to full scale. Digital silence maps here. */
    const val DBFS_FLOOR = -90f

    /**
     * Offset that turns dBFS into an approximate dB SPL. Phone microphones typically clip
     * somewhere around 90–100 dB SPL; 90 dB is a reasonable uncalibrated default.
     */
    const val REFERENCE_OFFSET = 90f

    const val MAX_SPL = 120f

    private const val FULL_SCALE = 32768.0

    /** Root mean square of the first [count] 16-bit PCM samples. */
    fun rms(samples: ShortArray, count: Int = samples.size): Double {
        if (count <= 0) return 0.0
        var sumSquares = 0.0
        for (i in 0 until count) {
            val s = samples[i].toDouble()
            sumSquares += s * s
        }
        return sqrt(sumSquares / count)
    }

    /** Converts an RMS amplitude of 16-bit samples to dBFS, clamped at [DBFS_FLOOR]. */
    fun rmsToDbfs(rms: Double): Float {
        if (rms <= 0.0) return DBFS_FLOOR
        val db = (20.0 * log10(rms / FULL_SCALE)).toFloat()
        return max(db, DBFS_FLOOR)
    }

    /** Converts dBFS to an approximate dB SPL in the range 0..[MAX_SPL]. */
    fun dbfsToSpl(dbfs: Float, offset: Float = REFERENCE_OFFSET): Float =
        (dbfs + offset).coerceIn(0f, MAX_SPL)
}
