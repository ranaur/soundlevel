package com.example.soundlevel.audio

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class DbMathTest {

    @Test
    fun silenceMapsToFloor() {
        val silence = ShortArray(4410)
        assertEquals(DbMath.DBFS_FLOOR, DbMath.rmsToDbfs(DbMath.rms(silence)), 0f)
    }

    @Test
    fun fullScaleSineIsAboutMinus3Dbfs() {
        val samples = sine(amplitude = 32767.0)
        assertEquals(-3.01f, DbMath.rmsToDbfs(DbMath.rms(samples)), 0.05f)
    }

    @Test
    fun halvingAmplitudeDropsSixDb() {
        val loud = DbMath.rmsToDbfs(DbMath.rms(sine(amplitude = 16000.0)))
        val quiet = DbMath.rmsToDbfs(DbMath.rms(sine(amplitude = 8000.0)))
        assertEquals(6.02f, loud - quiet, 0.05f)
    }

    @Test
    fun rmsRespectsCount() {
        val samples = shortArrayOf(100, 100, 0, 0)
        assertEquals(100.0, DbMath.rms(samples, 2), 1e-9)
    }

    @Test
    fun splIsOffsetAndClamped() {
        assertEquals(60f, DbMath.dbfsToSpl(-30f), 0f)
        assertEquals(0f, DbMath.dbfsToSpl(-90f), 0f)
        assertEquals(DbMath.MAX_SPL, DbMath.dbfsToSpl(10f, offset = 200f), 0f)
    }

    private fun sine(amplitude: Double, count: Int = 44100, freq: Double = 1000.0): ShortArray =
        ShortArray(count) { i -> (amplitude * sin(2 * PI * freq * i / 44100.0)).roundToInt().toShort() }
}
