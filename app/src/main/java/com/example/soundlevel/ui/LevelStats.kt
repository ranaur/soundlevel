package com.example.soundlevel.ui

/** Running min / max / average over a session, plus a bounded history of recent samples. */
class LevelStats(private val historySize: Int) {

    var min: Float? = null
        private set
    var max: Float? = null
        private set

    private var sum = 0.0
    private var count = 0L
    private val history = ArrayDeque<Float>(historySize)

    val average: Float?
        get() = if (count == 0L) null else (sum / count).toFloat()

    fun add(db: Float) {
        min = min?.coerceAtMost(db) ?: db
        max = max?.coerceAtLeast(db) ?: db
        sum += db
        count++
        if (history.size == historySize) history.removeFirst()
        history.addLast(db)
    }

    fun history(): List<Float> = history.toList()

    fun reset() {
        min = null
        max = null
        sum = 0.0
        count = 0
        history.clear()
    }
}
