package com.noteflow.app.engine

enum class DifficultyLevel(
    val number: Int,
    val label: String,
    val description: String,
    val maxLeapSemitones: Int,
    val defaultTempoBpm: Int
) {
    LEVEL_1(1, "Level 1", "Stepwise motion, quarters & halves", 4, 72),
    LEVEL_2(2, "Level 2", "Skips up to 5th, eighth-note pairs", 7, 80),
    LEVEL_3(3, "Level 3", "Dotted rhythms, rests, wider range", 9, 88),
    LEVEL_4(4, "Level 4", "Syncopation, compound meter fluency", 12, 96),
    LEVEL_5(5, "Level 5", "Sixteenth-note groups & chromatics", 12, 104),
    LEVEL_6(6, "Level 6", "Full range, complex rhythms & leaps", 15, 112)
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
