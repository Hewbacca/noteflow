package com.noteflow.app.audio

import com.noteflow.app.engine.GeneratedScore
import com.noteflow.app.engine.MusicConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentMeasureIndex: Int = 0,
    val currentBeatInMeasure: Int = 0,
    val currentStepIndex: Int = -1,
    val countInRemaining: Int = 0,
    val isFinished: Boolean = false
)

/**
 * Tempo clock that drives SynthesizerEngine audio, metronome clicks,
 * and OSMD cursor / Disappearing Measures state updates.
 */
@Singleton
class ScorePlaybackEngine @Inject constructor(
    private val synthesizer: SynthesizerEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun play(
        score: GeneratedScore,
        tempoBpm: Int,
        metronomeEnabled: Boolean,
        countInEnabled: Boolean
    ) {
        stop()
        val safeBpm = tempoBpm.coerceIn(40, 200)
        val msPerQuarter = 60_000.0 / safeBpm
        val msPerDivision = msPerQuarter / MusicConstants.DIVISIONS_PER_QUARTER
        val timeSig = score.config.timeSignature
        val divPerMeasure = timeSig.divisionsPerMeasure
        val divPerBeat = timeSig.divisionsPerBeat

        val stepIndexByGlobalDiv = score.playbackSteps
            .withIndex()
            .associate { (idx, step) -> step.globalStartDivision to (idx to step) }

        playbackJob = scope.launch {
            _state.value = PlaybackState(isPlaying = true)

            if (countInEnabled) {
                val countBeats = timeSig.beats
                val beatMs = (divPerBeat * msPerDivision).toLong()
                for (b in countBeats downTo 1) {
                    if (!isActive) return@launch
                    _state.value = _state.value.copy(countInRemaining = b)
                    if (metronomeEnabled) {
                        synthesizer.playMetronomeClick(isDownbeat = b == countBeats)
                    }
                    delay(beatMs)
                }
                _state.value = _state.value.copy(countInRemaining = 0)
            }

            val startNs = System.nanoTime()
            for (div in 0 until score.totalDivisions) {
                if (!isActive) return@launch

                val targetMs = (div * msPerDivision).toLong()
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                val waitMs = targetMs - elapsedMs
                if (waitMs > 0) delay(waitMs)
                if (!isActive) return@launch

                val measureIdx = div / divPerMeasure
                val divInMeasure = div % divPerMeasure
                val beatInMeasure = divInMeasure / divPerBeat

                if (metronomeEnabled && divInMeasure % divPerBeat == 0) {
                    synthesizer.playMetronomeClick(isDownbeat = divInMeasure == 0)
                }

                val matched = stepIndexByGlobalDiv[div]
                if (matched != null) {
                    val (stepIdx, step) = matched
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        currentMeasureIndex = measureIdx,
                        currentBeatInMeasure = beatInMeasure,
                        currentStepIndex = stepIdx
                    )
                    if (step.midiNotes.isNotEmpty()) {
                        val noteMs = (step.durationDivisions * msPerDivision * 0.92).toLong()
                        synthesizer.playNotes(step.midiNotes, noteMs)
                    }
                } else {
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        currentMeasureIndex = measureIdx,
                        currentBeatInMeasure = beatInMeasure
                    )
                }
            }

            // Wait for the final division to finish ringing
            delay(msPerDivision.toLong().coerceAtLeast(150L))
            _state.value = _state.value.copy(isPlaying = false, isFinished = true)
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        _state.value = PlaybackState()
    }
}
