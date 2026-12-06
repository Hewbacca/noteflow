package com.noteflow.app.engine

enum class DifficultyLevel(
    val number: Int,
    val label: String,
    val description: String,
    val maxLeapSemitones: Int,
    val defaultTempoBpm: Int
) {
    LEVEL_1(1, "Level 1", "5-finger position, strictly stepwise, whole/half/quarter notes", 2, 60),
    LEVEL_2(2, "Level 2", "5-finger position, steps & 3rds, basic rests & dotted halves", 4, 66),
    LEVEL_3(3, "Level 3", "1-octave range, leaps to 4th, eighth-note pairs", 5, 74),
    LEVEL_4(4, "Level 4", "1-octave range, leaps to 5th, dotted quarters & rests", 7, 82),
    LEVEL_5(5, "Level 5", "Wider range, leaps to 6th, syncopation & 6/8 fluency", 9, 90),
    LEVEL_6(6, "Level 6", "Full staff range, octave leaps, sixteenth-note groups", 12, 98),
    LEVEL_7(7, "Level 7", "Extended range, wide leaps, complex mixed rhythms", 15, 106),
    LEVEL_8(8, "Level 8", "Advanced range, chromatic-style leaps & intricate rhythms", 16, 114)
}

enum class KeySignature(
    val displayName: String,
    val fifths: Int,
    val mode: String,
    val tonicPitchClass: Int,
    val preferFlats: Boolean
) {
    C_MAJOR("C Major", 0, "major", 0, false),
    G_MAJOR("G Major", 1, "major", 7, false),
    D_MAJOR("D Major", 2, "major", 2, false),
    A_MAJOR("A Major", 3, "major", 9, false),
    F_MAJOR("F Major", -1, "major", 5, true),
    BB_MAJOR("Bb Major", -2, "major", 10, true),
    EB_MAJOR("Eb Major", -3, "major", 3, true),
    A_MINOR("A Minor", 0, "minor", 9, false),
    E_MINOR("E Minor", 1, "minor", 4, false),
    D_MINOR("D Minor", -1, "minor", 2, true);

    val scaleIntervals: List<Int>
        get() = if (mode == "major") {
            listOf(0, 2, 4, 5, 7, 9, 11)
        } else {
            listOf(0, 2, 3, 5, 7, 8, 10)
        }

    fun scalePitchClasses(): List<Int> = scaleIntervals.map { (tonicPitchClass + it) % 12 }
}

enum class TimeSignature(
    val displayName: String,
    val beats: Int,
    val beatType: Int
) {
    FOUR_FOUR("4/4", 4, 4),
    THREE_FOUR("3/4", 3, 4),
    TWO_FOUR("2/4", 2, 4),
    SIX_EIGHT("6/8", 6, 8);

    /** Divisions per measure using DIVISIONS = 4 per quarter note. */
    val divisionsPerMeasure: Int
        get() = beats * (16 / beatType)

    val divisionsPerBeat: Int
        get() = 16 / beatType
}

enum class ClefType(val displayName: String) {
    TREBLE("Treble"),
    BASS("Bass"),
    GRAND_STAFF("Grand Staff")
}

data class ExerciseConfig(
    val level: DifficultyLevel = DifficultyLevel.LEVEL_1,
    val measureCount: Int = 8,
    val keySignature: KeySignature = KeySignature.C_MAJOR,
    val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
    val selectedKeys: Set<KeySignature> = setOf(keySignature),
    val selectedTimeSignatures: Set<TimeSignature> = setOf(timeSignature),
    val clefType: ClefType = ClefType.TREBLE,
    val tempoBpm: Int = 80,
    val disappearingMeasures: Boolean = false,
    val countInEnabled: Boolean = true,
    val metronomeEnabled: Boolean = true
)

data class ChordInfo(
    val degree: Int, // 0..6 scale degree
    val romanNumeral: String,
    val chordToneDegrees: List<Int>
)

data class RhythmSlot(
    val startDivision: Int,
    val durationDivisions: Int,
    val isRest: Boolean = false
)

data class NoteEvent(
    val midiPitch: Int?, // null represents a rest
    val startDivision: Int,
    val durationDivisions: Int,
    val staff: Int = 1,
    val voice: Int = 1,
    val chordPitches: List<Int> = emptyList() // optional simultaneous notes (e.g. LH chord)
) {
    val isRest: Boolean get() = midiPitch == null && chordPitches.isEmpty()
}

data class MeasureData(
    val measureNumber: Int, // 1-based
    val chord: ChordInfo,
    val rightHandEvents: List<NoteEvent>,
    val leftHandEvents: List<NoteEvent> = emptyList()
)

data class PlaybackStep(
    val measureIndex: Int, // 0-based
    val startDivisionInMeasure: Int,
    val globalStartDivision: Int,
    val durationDivisions: Int,
    val midiNotes: List<Int>
)

data class GeneratedScore(
    val config: ExerciseConfig,
    val measures: List<MeasureData>,
    val musicXml: String,
    val playbackSteps: List<PlaybackStep>,
    val totalDivisions: Int
)

object MusicConstants {
    const val DIVISIONS_PER_QUARTER = 4
}
