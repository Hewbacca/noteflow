package com.noteflow.app.engine

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Coordinates the 4-stage algorithmic music generation pipeline:
 * 1. HarmonyGenerator -> 2. RhythmGenerator -> 3. MelodyGenerator -> 4. MusicXmlBuilder
 */
@Singleton
class MusicGeneratorEngine @Inject constructor(
    private val harmonyGenerator: HarmonyGenerator,
    private val rhythmGenerator: RhythmGenerator,
    private val melodyGenerator: MelodyGenerator,
    private val musicXmlBuilder: MusicXmlBuilder
) {

    fun generate(config: ExerciseConfig, seed: Long? = null): GeneratedScore {
        val random = if (seed != null) Random(seed) else Random.Default

        val chords = harmonyGenerator.generate(config, random)
        val rhythms = rhythmGenerator.generate(config, random)
        val measures = melodyGenerator.generate(config, chords, rhythms, random)
        val xml = musicXmlBuilder.build(config, measures)

        val divPerMeasure = config.timeSignature.divisionsPerMeasure
        val steps = buildPlaybackSteps(measures, divPerMeasure)

        return GeneratedScore(
            config = config,
            measures = measures,
            musicXml = xml,
            playbackSteps = steps,
            totalDivisions = measures.size * divPerMeasure
        )
    }

    private fun buildPlaybackSteps(
        measures: List<MeasureData>,
        divPerMeasure: Int
    ): List<PlaybackStep> {
        val steps = mutableListOf<PlaybackStep>()
        for ((mIdx, measure) in measures.withIndex()) {
            val allEvents = measure.rightHandEvents + measure.leftHandEvents
            val groupedByStart = allEvents.groupBy { it.startDivision }.toSortedMap()

            for ((startDiv, eventsAtStart) in groupedByStart) {
                val pitches = eventsAtStart.mapNotNull { it.midiPitch } +
                    eventsAtStart.flatMap { it.chordPitches }
                val minDur = eventsAtStart.minOf { it.durationDivisions }
                steps.add(
                    PlaybackStep(
                        measureIndex = mIdx,
                        startDivisionInMeasure = startDiv,
                        globalStartDivision = mIdx * divPerMeasure + startDiv,
                        durationDivisions = minDur,
                        midiNotes = pitches.distinct()
                    )
                )
            }
        }
        return steps
    }
}
