package com.noteflow.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MusicGeneratorEngineTest {

    private lateinit var engine: MusicGeneratorEngine

    @Before
    fun setUp() {
        engine = MusicGeneratorEngine(
            harmonyGenerator = HarmonyGenerator(),
            rhythmGenerator = RhythmGenerator(),
            melodyGenerator = MelodyGenerator(),
            musicXmlBuilder = MusicXmlBuilder()
        )
    }

    @Test
    fun allDifficultyLevelsGenerateValidScores() {
        for (level in DifficultyLevel.entries) {
            val config = ExerciseConfig(level = level, measureCount = 8)
            val score = engine.generate(config, seed = 42L + level.number)

            assertEquals(8, score.measures.size)
            assertTrue(score.musicXml.contains("<score-partwise"))
            assertTrue(score.musicXml.contains("</score-partwise>"))
            assertFalse(score.playbackSteps.isEmpty())
        }
    }

    @Test
    fun measureDurationsMatchExactTimeSignatureCapacity() {
        for (timeSig in TimeSignature.entries) {
            for (level in DifficultyLevel.entries) {
                val config = ExerciseConfig(
                    level = level,
                    measureCount = 8,
                    timeSignature = timeSig,
                    clefType = ClefType.TREBLE
                )
                val score = engine.generate(config, seed = 100L)
                val expectedDivisions = timeSig.divisionsPerMeasure

                for (measure in score.measures) {
                    val actual = measure.rightHandEvents.sumOf { it.durationDivisions }
                    assertEquals(
                        "Measure ${measure.measureNumber} in ${timeSig.displayName} L${level.number}",
                        expectedDivisions,
                        actual
                    )
                }
            }
        }
    }

    @Test
    fun grandStaffGeneratesBothStavesAndValidXml() {
        val config = ExerciseConfig(
            level = DifficultyLevel.LEVEL_3,
            measureCount = 4,
            keySignature = KeySignature.G_MAJOR,
            timeSignature = TimeSignature.FOUR_FOUR,
            clefType = ClefType.GRAND_STAFF
        )
        val score = engine.generate(config, seed = 7L)

        assertTrue(score.musicXml.contains("<staves>2</staves>"))
        assertTrue(score.musicXml.contains("<fifths>1</fifths>"))
        assertTrue(score.musicXml.contains("<backup>"))
        for (measure in score.measures) {
            assertTrue(measure.rightHandEvents.isNotEmpty())
            assertTrue(measure.leftHandEvents.isNotEmpty())
            assertEquals(16, measure.leftHandEvents.sumOf { it.durationDivisions })
        }
    }

    @Test
    fun seededGenerationIsDeterministic() {
        val config = ExerciseConfig(
            level = DifficultyLevel.LEVEL_4,
            measureCount = 8,
            keySignature = KeySignature.F_MAJOR,
            timeSignature = TimeSignature.THREE_FOUR
        )
        val first = engine.generate(config, seed = 999L)
        val second = engine.generate(config, seed = 999L)

        assertEquals(first.musicXml, second.musicXml)
        assertEquals(first.playbackSteps, second.playbackSteps)
    }

    @Test
    fun bassClefUsesFClefInXml() {
        val config = ExerciseConfig(
            level = DifficultyLevel.LEVEL_2,
            measureCount = 4,
            clefType = ClefType.BASS
        )
        val score = engine.generate(config, seed = 12L)
        assertTrue(score.musicXml.contains("<clef><sign>F</sign><line>4</line></clef>"))
    }

    @Test
    fun multiSelectKeysAndTimeSignaturesGenerateFromSelectedPool() {
        val keys = setOf(KeySignature.C_MAJOR, KeySignature.G_MAJOR, KeySignature.F_MAJOR)
        val timeSigs = setOf(TimeSignature.FOUR_FOUR, TimeSignature.THREE_FOUR, TimeSignature.SIX_EIGHT)
        val config = ExerciseConfig(
            level = DifficultyLevel.LEVEL_2,
            measureCount = 4,
            selectedKeys = keys,
            selectedTimeSignatures = timeSigs
        )

        val seenKeys = mutableSetOf<KeySignature>()
        val seenTimes = mutableSetOf<TimeSignature>()
        for (seed in 1L..30L) {
            val score = engine.generate(config, seed = seed)
            assertTrue(score.config.keySignature in keys)
            assertTrue(score.config.timeSignature in timeSigs)
            seenKeys.add(score.config.keySignature)
            seenTimes.add(score.config.timeSignature)
        }
        assertTrue("Expected multiple keys sampled", seenKeys.size > 1)
        assertTrue("Expected multiple time signatures sampled", seenTimes.size > 1)
    }

    @Test
    fun level1StaysInFiveFingerPositionAndStepwise() {
        val config = ExerciseConfig(
            level = DifficultyLevel.LEVEL_1,
            measureCount = 8,
            keySignature = KeySignature.C_MAJOR,
            timeSignature = TimeSignature.FOUR_FOUR,
            clefType = ClefType.TREBLE
        )
        val score = engine.generate(config, seed = 42L)
        val pitches = score.measures.flatMap { it.rightHandEvents }.mapNotNull { it.midiPitch }

        assertTrue(pitches.isNotEmpty())
        assertTrue("All Level 1 C Major notes should stay in C4..G4", pitches.all { it in 60..67 })
        for (i in 1 until pitches.size) {
            val interval = kotlin.math.abs(pitches[i] - pitches[i - 1])
            assertTrue("Level 1 must be strictly stepwise (got $interval semitones)", interval <= 2)
        }
    }
}
