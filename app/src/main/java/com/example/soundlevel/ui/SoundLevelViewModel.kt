package com.example.soundlevel.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.soundlevel.audio.SoundMeter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

data class UiState(
    /** Smoothed current level, or null before the first sample. */
    val current: Float? = null,
    val min: Float? = null,
    val avg: Float? = null,
    val max: Float? = null,
    val history: List<Float> = emptyList(),
    val isRunning: Boolean = false,
    val userPaused: Boolean = false,
    val error: String? = null,
)

class SoundLevelViewModel(app: Application) : AndroidViewModel(app) {

    private val meter = SoundMeter(app)
    private val stats = LevelStats(HISTORY_SIZE)
    private var job: Job? = null
    private var smoothed: Float? = null

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Starts measuring unless already running, paused by the user, or lacking permission. */
    @SuppressLint("MissingPermission") // checked just below
    fun start() {
        if (job?.isActive == true || _state.value.userPaused) return
        if (!hasMicPermission(getApplication<Application>())) return
        _state.update { it.copy(isRunning = true, error = null) }
        job = viewModelScope.launch {
            try {
                meter.levels().collect { onSample(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isRunning = false, error = e.message ?: "Measurement failed") }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _state.update { it.copy(isRunning = false) }
    }

    fun togglePause() {
        if (_state.value.userPaused) {
            _state.update { it.copy(userPaused = false) }
            start()
        } else {
            stop()
            _state.update { it.copy(userPaused = true) }
        }
    }

    fun reset() {
        stats.reset()
        smoothed = null
        _state.update { it.copy(current = null, min = null, avg = null, max = null, history = emptyList()) }
    }

    private fun onSample(db: Float) {
        stats.add(db)
        val s = smoothed?.let { it + SMOOTHING * (db - it) } ?: db
        smoothed = s
        _state.update {
            it.copy(
                current = s,
                min = stats.min,
                avg = stats.average,
                max = stats.max,
                history = stats.history(),
            )
        }
    }

    companion object {
        /** 30 seconds at ~10 samples per second. */
        const val HISTORY_SIZE = 300
        private const val SMOOTHING = 0.3f
    }
}
