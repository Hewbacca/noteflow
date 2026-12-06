package com.noteflow.app.engine

import javax.inject.Inject
import kotlin.math.abs
import kotlin.random.Random

/**
 * Stage 3: Realizes diatonic melodies (and Grand Staff left-hand accompaniment)
 * over the chord progression and rhythm skeleton using voice-leading constraints.
 */
class MelodyGenerator @Inject constructor() {

    fun generate(
        config: ExerciseConfig,
        chords: List<ChordInfo>,
        rhythms: List<List<RhythmSlot>>,
        random: Random = Random.Default
    ): List<MeasureData> {
        val scalePitches = buildPrimaryScalePitches(config)
        val bassScalePitches = buildScalePitches(config.keySignature, 40..60) // E2..C4
        val tonicClass = config.keySignature.tonicPitchClass

        var lastPitch = scalePitches.minByOrNull { abs(it - (scalePitches.first() + scalePitches.last()) / 2) }
            ?: scalePitches.first()

        // Start near tonic in the comfortable middle of the staff
        val startingTonic = scalePitches
            .filter { it % 12 == tonicClass }
            .minByOrNull { abs(it - lastPitch) }
        if (startingTonic != null) {
            lastPitch = startingTonic
        }

        val measures = mutableListOf<MeasureData>()
        val totalMeasures = chords.size

        for (m in 0 until totalMeasures) {
            val chord = chords[m]
            val slots = rhythms[m]
            val isFinalMeasure = m == totalMeasures - 1
            val chordPitchClasses = chord.chordToneDegrees.map { deg ->
                (tonicClass + config.keySignature.scaleIntervals[deg % 7]) % 12
            }.toSet()

            val rhEvents = mutableListOf<NoteEvent>()
            val primaryStaff = if (config.clefType == ClefType.BASS) 1 else 1

            for ((slotIdx, slot) in slots.withIndex()) {
                if (slot.isRest) {
                    rhEvents.add(
                        NoteEvent(
                            midiPitch = null,
                            startDivision = slot.startDivision,
                            durationDivisions = slot.durationDivisions,
                            staff = primaryStaff,
                            voice = 1
                        )
                    )
                    continue
                }

                val isFirstNoteOfPiece = m == 0 && slotIdx == 0
                val isFinalNoteOfPiece = isFinalMeasure && slotIdx == slots.lastIndex
                val isStrongBeat = slot.startDivision == 0 ||
                    (config.timeSignature == TimeSignature.FOUR_FOUR && slot.startDivision == 8) ||
                    (config.timeSignature == TimeSignature.SIX_EIGHT && slot.startDivision == 6)

                val chosenPitch = when {
                    isFirstNoteOfPiece -> {
                        scalePitches
                            .filter { it % 12 == tonicClass }
                            .minByOrNull { abs(it - lastPitch) } ?: lastPitch
                    }
                    isFinalNoteOfPiece -> {
                        val targetTonic = scalePitches
                            .filter { it % 12 == tonicClass }
                            .minByOrNull { abs(it - lastPitch) } ?: lastPitch
                        if (abs(targetTonic - lastPitch) <= config.level.maxLeapSemitones) {
                            targetTonic
                        } else {
                            scalePitches
                                .filter { abs(it - lastPitch) <= config.level.maxLeapSemitones }
                                .minByOrNull { abs(it - targetTonic) } ?: lastPitch
                        }
                    }
                    else -> pickNextPitch(
                        scalePitches = scalePitches,
                        lastPitch = lastPitch,
                        chordPitchClasses = chordPitchClasses,
                        isStrongBeat = isStrongBeat,
                        maxLeap = config.level.maxLeapSemitones,
                        random = random
                    )
                }

                lastPitch = chosenPitch
                rhEvents.add(
                    NoteEvent(
                        midiPitch = chosenPitch,
                        startDivision = slot.startDivision,
                        durationDivisions = slot.durationDivisions,
                        staff = primaryStaff,
                        voice = 1
                    )
                )
            }

            val lhEvents = if (config.clefType == ClefType.GRAND_STAFF) {
                buildLeftHandAccompaniment(
                    config = config,
                    chord = chord,
                    bassScalePitches = bassScalePitches,
                    isFinalMeasure = isFinalMeasure
                )
            } else {
                emptyList()
            }

            measures.add(
                MeasureData(
                    measureNumber = m + 1,
                    chord = chord,
                    rightHandEvents = rhEvents,
                    leftHandEvents = lhEvents
                )
            )
        }

        return measures
    }

    private fun pickNextPitch(
        scalePitches: List<Int>,
        lastPitch: Int,
        chordPitchClasses: Set<Int>,
        isStrongBeat: Boolean,
        maxLeap: Int,
        random: Random
    ): Int {
        val inReach = scalePitches.filter { abs(it - lastPitch) <= maxLeap }
        if (inReach.isEmpty()) return lastPitch

        val preferred = if (isStrongBeat) {
            inReach.filter { (it % 12) in chordPitchClasses }.ifEmpty { inReach }
        } else {
            inReach
        }

        // Weight stepwise motion strongly for singable sight-reading lines
        val weighted = preferred.flatMap { pitch ->
            val dist = abs(pitch - lastPitch)
            val weight = when {
                dist == 0 -> 1
                dist <= 2 -> 6
                dist <= 4 -> 4
                dist <= 7 -> 2
                else -> 1
            }
            List(weight) { pitch }
        }

        return weighted[random.nextInt(weighted.size)]
    }

    private fun buildLeftHandAccompaniment(
        config: ExerciseConfig,
        chord: ChordInfo,
        bassScalePitches: List<Int>,
        isFinalMeasure: Boolean
    ): List<NoteEvent> {
        val tonicClass = config.keySignature.tonicPitchClass
        val rootClass = (tonicClass + config.keySignature.scaleIntervals[chord.degree % 7]) % 12
        val fifthClass = (tonicClass + config.keySignature.scaleIntervals[(chord.degree + 4) % 7]) % 12

        val rootPitch = bassScalePitches.firstOrNull { it % 12 == rootClass && it in 43..55 }
            ?: bassScalePitches.firstOrNull { it % 12 == rootClass }
            ?: 48
        val fifthPitch = bassScalePitches.firstOrNull { it % 12 == fifthClass && it > rootPitch && it <= 59 }
            ?: (rootPitch + 7)

        val totalDiv = config.timeSignature.divisionsPerMeasure

        if (isFinalMeasure || config.level.number <= 3) {
            return listOf(
                NoteEvent(
                    midiPitch = rootPitch,
                    startDivision = 0,
                    durationDivisions = totalDiv,
                    staff = 2,
                    voice = 2
                )
            )
        }

        // Split measure cleanly into root + fifth or half-measure blocks
        return when (config.timeSignature) {
            TimeSignature.FOUR_FOUR -> listOf(
                NoteEvent(rootPitch, 0, 8, staff = 2, voice = 2),
                NoteEvent(fifthPitch, 8, 8, staff = 2, voice = 2)
            )
            TimeSignature.THREE_FOUR -> listOf(
                NoteEvent(rootPitch, 0, 4, staff = 2, voice = 2),
                NoteEvent(fifthPitch, 4, 8, staff = 2, voice = 2)
            )
            TimeSignature.TWO_FOUR -> listOf(
                NoteEvent(rootPitch, 0, 4, staff = 2, voice = 2),
                NoteEvent(fifthPitch, 4, 4, staff = 2, voice = 2)
            )
            TimeSignature.SIX_EIGHT -> listOf(
                NoteEvent(rootPitch, 0, 6, staff = 2, voice = 2),
                NoteEvent(fifthPitch, 6, 6, staff = 2, voice = 2)
            )
        }
    }

    private fun buildPrimaryScalePitches(config: ExerciseConfig): List<Int> {
        val fullRange = primaryRangeFor(config)
        val allInRange = buildScalePitches(config.keySignature, fullRange)
        // Levels 1-2 stay in a true 5-finger position starting from the tonic
        if (config.level == DifficultyLevel.LEVEL_1 || config.level == DifficultyLevel.LEVEL_2) {
            val tonicClass = config.keySignature.tonicPitchClass
            val startIdx = allInRange.indexOfFirst { it % 12 == tonicClass }
            if (startIdx >= 0 && startIdx + 5 <= allInRange.size) {
                return allInRange.subList(startIdx, startIdx + 5)
            }
        }
        return allInRange
    }

    private fun primaryRangeFor(config: ExerciseConfig): IntRange {
        return when (config.clefType) {
            ClefType.BASS -> when (config.level) {
                DifficultyLevel.LEVEL_1, DifficultyLevel.LEVEL_2 -> 43..59 // G2..B3
                DifficultyLevel.LEVEL_3, DifficultyLevel.LEVEL_4 -> 43..57 // G2..A3
                else -> 40..60 // E2..C4
            }
            ClefType.TREBLE, ClefType.GRAND_STAFF -> when (config.level) {
                DifficultyLevel.LEVEL_1, DifficultyLevel.LEVEL_2 -> 60..76 // C4..E5
                DifficultyLevel.LEVEL_3, DifficultyLevel.LEVEL_4 -> 60..72 // C4..C5
                DifficultyLevel.LEVEL_5 -> 60..76 // C4..E5
                else -> 57..79 // A3..G5
            }
        }
    }

    private fun buildScalePitches(key: KeySignature, range: IntRange): List<Int> {
        val allowedClasses = key.scalePitchClasses().toSet()
        return range.filter { (it % 12) in allowedClasses }
    }
}
