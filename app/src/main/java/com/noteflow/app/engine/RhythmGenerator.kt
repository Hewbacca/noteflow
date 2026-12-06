package com.noteflow.app.engine

import javax.inject.Inject
import kotlin.random.Random

/**
 * Stage 2: Generates measure-by-measure rhythm patterns guaranteed to sum
 * to the exact division count of the configured TimeSignature.
 */
class RhythmGenerator @Inject constructor() {

    fun generate(config: ExerciseConfig, random: Random = Random.Default): List<List<RhythmSlot>> {
        val count = config.measureCount.coerceAtLeast(1)
        val totalDiv = config.timeSignature.divisionsPerMeasure
        return List(count) { index ->
            val isFinal = index == count - 1
            generateMeasure(config.timeSignature, config.level, totalDiv, isFinal, random)
        }
    }

    private fun generateMeasure(
        timeSig: TimeSignature,
        level: DifficultyLevel,
        totalDiv: Int,
        isFinal: Boolean,
        random: Random
    ): List<RhythmSlot> {
        if (isFinal) {
            return buildFinalMeasure(timeSig, totalDiv)
        }

        val cells = cellsFor(timeSig, level)
        val slots = mutableListOf<RhythmSlot>()
        var cursor = 0

        while (cursor < totalDiv) {
            val remaining = totalDiv - cursor
            val validCells = cells.filter { it.sumOf { pair -> pair.first } <= remaining }
            val chosen = if (validCells.isNotEmpty()) {
                validCells[random.nextInt(validCells.size)]
            } else {
                listOf(remaining to false)
            }
            for ((dur, isRest) in chosen) {
                slots.add(RhythmSlot(startDivision = cursor, durationDivisions = dur, isRest = isRest))
                cursor += dur
            }
        }
        return slots
    }

    private fun buildFinalMeasure(timeSig: TimeSignature, totalDiv: Int): List<RhythmSlot> {
        return when (timeSig) {
            TimeSignature.FOUR_FOUR -> listOf(RhythmSlot(0, 16, false))
            TimeSignature.THREE_FOUR -> listOf(RhythmSlot(0, 12, false))
            TimeSignature.TWO_FOUR -> listOf(RhythmSlot(0, 8, false))
            TimeSignature.SIX_EIGHT -> listOf(RhythmSlot(0, 12, false))
        }.also {
            require(it.sumOf { s -> s.durationDivisions } == totalDiv)
        }
    }

    /**
     * Each cell is a list of (durationDivisions, isRest) pairs.
     * Quarter = 4, Eighth = 2, Sixteenth = 1, Dotted Quarter = 6, Half = 8, Dotted Half = 12, Whole = 16.
     */
    private fun cellsFor(
        timeSig: TimeSignature,
        level: DifficultyLevel
    ): List<List<Pair<Int, Boolean>>> {
        if (timeSig == TimeSignature.SIX_EIGHT) {
            return when (level) {
                DifficultyLevel.LEVEL_1 -> listOf(
                    listOf(12 to false),
                    listOf(6 to false, 6 to false)
                )
                DifficultyLevel.LEVEL_2 -> listOf(
                    listOf(6 to false),
                    listOf(4 to false, 2 to false)
                )
                DifficultyLevel.LEVEL_3 -> listOf(
                    listOf(6 to false),
                    listOf(4 to false, 2 to false),
                    listOf(2 to false, 2 to false, 2 to false)
                )
                DifficultyLevel.LEVEL_4 -> listOf(
                    listOf(6 to false),
                    listOf(4 to false, 2 to false),
                    listOf(2 to false, 2 to false, 2 to false),
                    listOf(4 to false, 2 to true)
                )
                DifficultyLevel.LEVEL_5 -> listOf(
                    listOf(2 to false, 2 to false, 2 to false),
                    listOf(4 to false, 2 to false),
                    listOf(2 to false, 4 to false),
                    listOf(6 to false)
                )
                DifficultyLevel.LEVEL_6,
                DifficultyLevel.LEVEL_7,
                DifficultyLevel.LEVEL_8 -> listOf(
                    listOf(2 to false, 2 to false, 2 to false),
                    listOf(3 to false, 1 to false, 2 to false),
                    listOf(2 to false, 1 to false, 1 to false, 2 to false),
                    listOf(4 to false, 2 to false),
                    listOf(6 to false)
                )
            }
        }

        // Level 1: Strictly beat-aligned whole, half, and quarter patterns (no off-beat halves)
        if (level == DifficultyLevel.LEVEL_1) {
            return when (timeSig) {
                TimeSignature.FOUR_FOUR -> listOf(
                    listOf(16 to false),
                    listOf(8 to false, 8 to false),
                    listOf(8 to false, 4 to false, 4 to false),
                    listOf(4 to false, 4 to false, 8 to false),
                    listOf(4 to false, 4 to false, 4 to false, 4 to false)
                )
                TimeSignature.THREE_FOUR -> listOf(
                    listOf(12 to false),
                    listOf(8 to false, 4 to false),
                    listOf(4 to false, 4 to false, 4 to false)
                )
                TimeSignature.TWO_FOUR -> listOf(
                    listOf(8 to false),
                    listOf(4 to false, 4 to false)
                )
                TimeSignature.SIX_EIGHT -> listOf(listOf(6 to false, 6 to false))
            }
        }

        // Simple meters: 4/4, 3/4, 2/4 for Levels 2-8
        return when (level) {
            DifficultyLevel.LEVEL_2 -> listOf(
                listOf(8 to false),
                listOf(4 to false, 4 to false),
                listOf(4 to false, 4 to true),
                listOf(12 to false)
            )
            DifficultyLevel.LEVEL_3 -> listOf(
                listOf(4 to false),
                listOf(8 to false),
                listOf(2 to false, 2 to false)
            )
            DifficultyLevel.LEVEL_4 -> listOf(
                listOf(4 to false),
                listOf(2 to false, 2 to false),
                listOf(6 to false, 2 to false),
                listOf(4 to true),
                listOf(8 to false)
            )
            DifficultyLevel.LEVEL_5 -> listOf(
                listOf(4 to false),
                listOf(2 to false, 2 to false),
                listOf(2 to false, 4 to false, 2 to false), // syncopation
                listOf(6 to false, 2 to false),
                listOf(2 to true, 2 to false)
            )
            DifficultyLevel.LEVEL_6 -> listOf(
                listOf(4 to false),
                listOf(2 to false, 2 to false),
                listOf(1 to false, 1 to false, 1 to false, 1 to false),
                listOf(2 to false, 1 to false, 1 to false),
                listOf(3 to false, 1 to false),
                listOf(6 to false, 2 to false)
            )
            DifficultyLevel.LEVEL_7,
            DifficultyLevel.LEVEL_8 -> listOf(
                listOf(1 to false, 1 to false, 1 to false, 1 to false),
                listOf(1 to false, 2 to false, 1 to false),
                listOf(3 to false, 1 to false),
                listOf(2 to false, 4 to false, 2 to false),
                listOf(2 to true, 2 to false),
                listOf(6 to false, 2 to false),
                listOf(4 to false)
            )
            else -> listOf(listOf(4 to false))
        }
    }
}
