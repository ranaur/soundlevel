package com.example.soundlevel.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.soundlevel.R

val LevelGreen = Color(0xFF2E7D32)
val LevelAmber = Color(0xFFF9A825)
val LevelRed = Color(0xFFC62828)

/** Above this level, long exposure starts to risk hearing damage. */
const val LOUD_THRESHOLD = 85f
const val MODERATE_THRESHOLD = 60f
const val QUIET_THRESHOLD = 40f

fun levelColor(db: Float): Color = when {
    db >= LOUD_THRESHOLD -> LevelRed
    db >= MODERATE_THRESHOLD -> LevelAmber
    else -> LevelGreen
}

@StringRes
fun levelLabel(db: Float): Int = when {
    db >= LOUD_THRESHOLD -> R.string.level_very_loud
    db >= MODERATE_THRESHOLD -> R.string.level_loud
    db >= QUIET_THRESHOLD -> R.string.level_moderate
    else -> R.string.level_quiet
}
