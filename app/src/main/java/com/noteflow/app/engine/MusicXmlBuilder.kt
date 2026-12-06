package com.noteflow.app.engine

import javax.inject.Inject

/**
 * Stage 4: Serializes generated measures into valid MusicXML 3.1
 * compatible with OpenSheetMusicDisplay (OSMD).
 */
class MusicXmlBuilder @Inject constructor() {

    private data class PitchSpelling(val step: String, val alter: Int, val octave: Int)

    fun build(config: ExerciseConfig, measures: List<MeasureData>): String {
        val sb = StringBuilder(4096)
        val isGrandStaff = config.clefType == ClefType.GRAND_STAFF

        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<!DOCTYPE score-partwise PUBLIC "-//Recordare//DTD MusicXML 3.1 Partwise//EN" "http://www.musicxml.org/dtds/partwise.dtd">""")
        sb.appendLine("""<score-partwise version="3.1">""")
        sb.appendLine("""  <work><work-title>NoteFlow ${config.level.label} — ${config.keySignature.displayName}</work-title></work>""")
        sb.appendLine("""  <part-list>""")
        sb.appendLine("""    <score-part id="P1">""")
        sb.appendLine("""      <part-name>${if (isGrandStaff) "Piano" else config.clefType.displayName}</part-name>""")
        sb.appendLine("""    </score-part>""")
        sb.appendLine("""  </part-list>""")
        sb.appendLine("""  <part id="P1">""")

        for ((index, measure) in measures.withIndex()) {
            sb.appendLine("""    <measure number="${measure.measureNumber}">""")
            if (index == 0) {
                appendFirstMeasureAttributes(sb, config, isGrandStaff)
            }

            for (event in measure.rightHandEvents) {
                appendNoteEvent(sb, event, config.keySignature)
            }

            if (isGrandStaff && measure.leftHandEvents.isNotEmpty()) {
                sb.appendLine("""      <backup><duration>${config.timeSignature.divisionsPerMeasure}</duration></backup>""")
                for (event in measure.leftHandEvents) {
                    appendNoteEvent(sb, event, config.keySignature)
                }
            }

            if (index == measures.lastIndex) {
                sb.appendLine("""      <barline location="right"><bar-style>light-heavy</bar-style></barline>""")
            }
            sb.appendLine("""    </measure>""")
        }

        sb.appendLine("""  </part>""")
        sb.appendLine("""</score-partwise>""")
        return sb.toString()
    }

    private fun appendFirstMeasureAttributes(
        sb: StringBuilder,
        config: ExerciseConfig,
        isGrandStaff: Boolean
    ) {
        sb.appendLine("""      <attributes>""")
        sb.appendLine("""        <divisions>${MusicConstants.DIVISIONS_PER_QUARTER}</divisions>""")
        sb.appendLine("""        <key>""")
        sb.appendLine("""          <fifths>${config.keySignature.fifths}</fifths>""")
        sb.appendLine("""          <mode>${config.keySignature.mode}</mode>""")
        sb.appendLine("""        </key>""")
        sb.appendLine("""        <time>""")
        sb.appendLine("""          <beats>${config.timeSignature.beats}</beats>""")
        sb.appendLine("""          <beat-type>${config.timeSignature.beatType}</beat-type>""")
        sb.appendLine("""        </time>""")
        if (isGrandStaff) {
            sb.appendLine("""        <staves>2</staves>""")
            sb.appendLine("""        <clef number="1"><sign>G</sign><line>2</line></clef>""")
            sb.appendLine("""        <clef number="2"><sign>F</sign><line>4</line></clef>""")
        } else if (config.clefType == ClefType.BASS) {
            sb.appendLine("""        <clef><sign>F</sign><line>4</line></clef>""")
        } else {
            sb.appendLine("""        <clef><sign>G</sign><line>2</line></clef>""")
        }
        sb.appendLine("""      </attributes>""")
        sb.appendLine("""      <direction placement="above">""")
        sb.appendLine("""        <direction-type><metronome><beat-unit>quarter</beat-unit><per-minute>${config.tempoBpm}</per-minute></metronome></direction-type>""")
        sb.appendLine("""        <sound tempo="${config.tempoBpm}"/>""")
        sb.appendLine("""      </direction>""")
    }

    private fun appendNoteEvent(sb: StringBuilder, event: NoteEvent, key: KeySignature) {
        val (noteType, dotted) = durationToTypeAndDot(event.durationDivisions)
        sb.appendLine("""      <note>""")
        if (event.midiPitch == null) {
            sb.appendLine("""        <rest/>""")
        } else {
            val spelling = midiToSpelling(event.midiPitch, key.preferFlats)
            sb.appendLine("""        <pitch>""")
            sb.appendLine("""          <step>${spelling.step}</step>""")
            if (spelling.alter != 0) {
                sb.appendLine("""          <alter>${spelling.alter}</alter>""")
            }
            sb.appendLine("""          <octave>${spelling.octave}</octave>""")
            sb.appendLine("""        </pitch>""")
        }
        sb.appendLine("""        <duration>${event.durationDivisions}</duration>""")
        sb.appendLine("""        <voice>${event.voice}</voice>""")
        sb.appendLine("""        <type>$noteType</type>""")
        if (dotted) {
            sb.appendLine("""        <dot/>""")
        }
        sb.appendLine("""        <staff>${event.staff}</staff>""")
        sb.appendLine("""      </note>""")
    }

    private fun durationToTypeAndDot(divisions: Int): Pair<String, Boolean> {
        return when (divisions) {
            16 -> "whole" to false
            12 -> "half" to true
            8 -> "half" to false
            6 -> "quarter" to true
            4 -> "quarter" to false
            3 -> "eighth" to true
            2 -> "eighth" to false
            1 -> "16th" to false
            else -> "quarter" to false
        }
    }

    private fun midiToSpelling(midi: Int, preferFlats: Boolean): PitchSpelling {
        val octave = (midi / 12) - 1
        val pc = ((midi % 12) + 12) % 12
        val (step, alter) = if (preferFlats) {
            when (pc) {
                0 -> "C" to 0
                1 -> "D" to -1
                2 -> "D" to 0
                3 -> "E" to -1
                4 -> "E" to 0
                5 -> "F" to 0
                6 -> "G" to -1
                7 -> "G" to 0
                8 -> "A" to -1
                9 -> "A" to 0
                10 -> "B" to -1
                11 -> "B" to 0
                else -> "C" to 0
            }
        } else {
            when (pc) {
                0 -> "C" to 0
                1 -> "C" to 1
                2 -> "D" to 0
                3 -> "D" to 1
                4 -> "E" to 0
                5 -> "F" to 0
                6 -> "F" to 1
                7 -> "G" to 0
                8 -> "G" to 1
                9 -> "A" to 0
                10 -> "A" to 1
                11 -> "B" to 0
                else -> "C" to 0
            }
        }
        return PitchSpelling(step, alter, octave)
    }
}
