package com.noteflow.app.ui

import androidx.lifecycle.ViewModel
import com.noteflow.app.audio.PlaybackState
import com.noteflow.app.audio.ScorePlaybackEngine
import com.noteflow.app.engine.ClefType
import com.noteflow.app.engine.DifficultyLevel
import com.noteflow.app.engine.ExerciseConfig
import com.noteflow.app.engine.GeneratedScore
import com.noteflow.app.engine.KeySignature
import com.noteflow.app.engine.MusicGeneratorEngine
import com.noteflow.app.engine.TimeSignature
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class NoteFlowViewModel @Inject constructor(
    private val generatorEngine: MusicGeneratorEngine,
    private val playbackEngine: ScorePlaybackEngine
) : ViewModel() {

    private val _config = MutableStateFlow(ExerciseConfig())
    val config: StateFlow<ExerciseConfig> = _config.asStateFlow()

    private val _currentScore = MutableStateFlow<GeneratedScore?>(null)
    val currentScore: StateFlow<GeneratedScore?> = _currentScore.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = playbackEngine.state

    fun updateLevel(level: DifficultyLevel) {
        _config.update { it.copy(level = level, tempoBpm = level.defaultTempoBpm) }
    }

    fun updateClef(clef: ClefType) {
        _config.update { it.copy(clefType = clef) }
    }

    fun toggleKey(key: KeySignature) {
        _config.update { current ->
            val updated = if (key in current.selectedKeys) {
                if (current.selectedKeys.size > 1) current.selectedKeys - key else current.selectedKeys
            } else {
                current.selectedKeys + key
            }
            current.copy(selectedKeys = updated, keySignature = updated.first())
        }
    }

    fun selectAllKeys() {
        _config.update { current ->
            val all = KeySignature.entries.toSet()
            current.copy(selectedKeys = all, keySignature = all.first())
        }
    }

    fun toggleTimeSignature(timeSignature: TimeSignature) {
        _config.update { current ->
            val updated = if (timeSignature in current.selectedTimeSignatures) {
                if (current.selectedTimeSignatures.size > 1) {
                    current.selectedTimeSignatures - timeSignature
                } else {
                    current.selectedTimeSignatures
                }
            } else {
                current.selectedTimeSignatures + timeSignature
            }
            current.copy(selectedTimeSignatures = updated, timeSignature = updated.first())
        }
    }

    fun selectAllTimeSignatures() {
        _config.update { current ->
            val all = TimeSignature.entries.toSet()
            current.copy(selectedTimeSignatures = all, timeSignature = all.first())
        }
    }

    fun updateMeasureCount(count: Int) {
        _config.update { it.copy(measureCount = count.coerceIn(4, 32)) }
    }

    fun updateTempo(bpm: Int) {
        _config.update { it.copy(tempoBpm = bpm.coerceIn(40, 200)) }
    }

    fun toggleDisappearingMeasures(enabled: Boolean) {
        _config.update { it.copy(disappearingMeasures = enabled) }
    }

    fun toggleMetronome(enabled: Boolean) {
        _config.update { it.copy(metronomeEnabled = enabled) }
    }

    fun toggleCountIn(enabled: Boolean) {
        _config.update { it.copy(countInEnabled = enabled) }
    }

    fun generateNewExercise() {
        playbackEngine.stop()
        _currentScore.value = generatorEngine.generate(_config.value)
    }

    fun togglePlayStop() {
        val score = _currentScore.value ?: return
        if (playbackState.value.isPlaying) {
            playbackEngine.stop()
        } else {
            val cfg = _config.value
            playbackEngine.play(
                score = score,
                tempoBpm = cfg.tempoBpm,
                metronomeEnabled = cfg.metronomeEnabled,
                countInEnabled = cfg.countInEnabled
            )
        }
    }

    fun stopPlayback() {
        playbackEngine.stop()
    }

    override fun onCleared() {
        super.onCleared()
        playbackEngine.stop()
    }
}
