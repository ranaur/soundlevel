package com.example.soundlevel.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LevelStatsTest {

    @Test
    fun emptyStatsAreNull() {
        val stats = LevelStats(historySize = 3)
        assertNull(stats.min)
        assertNull(stats.max)
        assertNull(stats.average)
        assertEquals(emptyList<Float>(), stats.history())
    }

    @Test
    fun tracksMinMaxAverage() {
        val stats = LevelStats(historySize = 10)
        listOf(40f, 70f, 55f).forEach(stats::add)
        assertEquals(40f, stats.min!!, 0f)
        assertEquals(70f, stats.max!!, 0f)
        assertEquals(55f, stats.average!!, 1e-4f)
    }

    @Test
    fun historyKeepsOnlyNewestSamples() {
        val stats = LevelStats(historySize = 3)
        listOf(1f, 2f, 3f, 4f, 5f).forEach(stats::add)
        assertEquals(listOf(3f, 4f, 5f), stats.history())
        // Session stats still cover every sample, not just the history window.
        assertEquals(1f, stats.min!!, 0f)
        assertEquals(3f, stats.average!!, 1e-4f)
    }

    @Test
    fun resetClearsEverything() {
        val stats = LevelStats(historySize = 3)
        listOf(10f, 20f).forEach(stats::add)
        stats.reset()
        assertNull(stats.min)
        assertNull(stats.average)
        assertEquals(emptyList<Float>(), stats.history())
    }
}
