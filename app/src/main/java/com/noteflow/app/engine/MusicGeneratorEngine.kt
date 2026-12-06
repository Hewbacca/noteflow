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

        val keyPool = config.selectedKeys.ifEmpty { setOf(config.keySignature) }.toList()
        val timePool = config.selectedTimeSignatures.ifEmpty { setOf(config.timeSignature) }.toList()
        val chosenKey = keyPool[random.nextInt(keyPool.size)]
        val chosenTimeSig = timePool[random.nextInt(timePool.size)]
        val resolvedConfig = config.copy(
            keySignature = chosenKey,
            timeSignature = chosenTimeSig
        )

        val chords = harmonyGenerator.generate(resolvedConfig, random)
        val rhythms = rhythmGenerator.generate(resolvedConfig, random)
        val measures = melodyGenerator.generate(resolvedConfig, chords, rhythms, random)
        val xml = musicXmlBuilder.build(resolvedConfig, measures)

        val divPerMeasure = resolvedConfig.timeSignature.divisionsPerMeasure
        val steps = buildPlaybackSteps(measures, divPerMeasure)

        return GeneratedScore(
            config = resolvedConfig,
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
