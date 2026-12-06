package com.noteflow.app.engine

import javax.inject.Inject
import kotlin.random.Random

/**
 * Stage 1: Generates a musically coherent diatonic chord progression
 * with functional harmony and authentic cadential closure.
 */
class HarmonyGenerator @Inject constructor() {

    private val majorChords = mapOf(
        0 to ChordInfo(0, "I", listOf(0, 2, 4)),
        1 to ChordInfo(1, "ii", listOf(1, 3, 5)),
        2 to ChordInfo(2, "iii", listOf(2, 4, 6)),
        3 to ChordInfo(3, "IV", listOf(3, 5, 0)),
        4 to ChordInfo(4, "V", listOf(4, 6, 1)),
        5 to ChordInfo(5, "vi", listOf(5, 0, 2))
    )

    private val minorChords = mapOf(
        0 to ChordInfo(0, "i", listOf(0, 2, 4)),
        2 to ChordInfo(2, "III", listOf(2, 4, 6)),
        3 to ChordInfo(3, "iv", listOf(3, 5, 0)),
        4 to ChordInfo(4, "V", listOf(4, 6, 1)),
        5 to ChordInfo(5, "VI", listOf(5, 0, 2)),
        6 to ChordInfo(6, "VII", listOf(6, 1, 3))
    )

    fun generate(config: ExerciseConfig, random: Random = Random.Default): List<ChordInfo> {
        val count = config.measureCount.coerceAtLeast(1)
        val palette = if (config.keySignature.mode == "major") majorChords else minorChords
        val tonic = palette.getValue(0)
        val dominant = palette.getValue(4)

        if (count == 1) return listOf(tonic)
        if (count == 2) return listOf(dominant, tonic)

        val allowedDegrees = when (config.level) {
            DifficultyLevel.LEVEL_1 -> listOf(0, 4)
            DifficultyLevel.LEVEL_2 -> listOf(0, 3, 4)
            DifficultyLevel.LEVEL_3 -> listOf(0, 3, 4, 5)
            else -> palette.keys.toList()
        }

        val transitions = mapOf(
            0 to listOf(3, 4, 5, 1, 2),
            1 to listOf(4, 5),
            2 to listOf(5, 3),
            3 to listOf(4, 1, 0),
            4 to listOf(0, 5),
            5 to listOf(3, 1, 4),
            6 to listOf(2, 3, 0)
        )

        val progression = MutableList(count) { tonic }
        progression[0] = tonic

        for (i in 1 until count - 2) {
            val prev = progression[i - 1].degree
            val candidates = (transitions[prev] ?: allowedDegrees)
                .filter { it in allowedDegrees && it in palette }
            val nextDegree = if (candidates.isNotEmpty()) {
                candidates[random.nextInt(candidates.size)]
            } else {
                allowedDegrees[random.nextInt(allowedDegrees.size)]
            }
            progression[i] = palette.getValue(nextDegree)
        }

        // Penultimate measure: Dominant, final measure: Tonic
        progression[count - 2] = dominant
        progression[count - 1] = tonic
        return progression
    }
}
