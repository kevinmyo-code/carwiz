package app.otto.voice

import app.otto.voice.demo.PlaceholderClips
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FixedLinesTest {
    private val lines = FixedClips.lines { File("src/main/assets/${FixedClips.FOLDER}/$it").readBytes() }

    @Test
    fun theSpokenGreetingsAreThePickupLinesInTheirOrder() {
        assertEquals(lines.words(ClipKind.Pickup), SpokenGreetings.pickups)
    }

    @Test
    fun theSpokenIntroductionIsTheIntroductionLine() {
        assertEquals(listOf(SpokenGreetings.INTRODUCTION), lines.words(ClipKind.Intro))
    }

    @Test
    fun theResetTimeLinesAreEveryHourThePhoneCanSay() {
        assertEquals(ResetHour.all.map { it.words }, lines.words(ClipKind.ResetTime))
    }

    @Test
    fun theQuickSoundsAreTheLinesOfTheirKindsInTheirOrder() {
        for ((kind, sounds) in AckSound.entries.groupBy { it.kind }) assertEquals(lines.words(kind), sounds.map { it.words })
    }

    @Test
    fun everyPlaceholderSaysALineOfItsKind() {
        for (kind in ClipKind.entries) {
            for (clip in PlaceholderClips.variants(kind)) assertTrue(clip.words in lines.words(kind), "$kind placeholder \"${clip.words}\" is not in lines.json")
        }
    }

    @Test
    fun everyKindButTheRingHasLinesTakesAndALengthGate() {
        val kinds = ClipKind.entries - ClipKind.Ring
        assertEquals(kinds.toSet(), lines.lines.map { it.kind }.toSet())
        assertEquals(kinds.toSet(), lines.takes.keys)
        assertEquals(kinds.toSet(), lines.gatesMs.keys)
        assertEquals(kinds.toSet(), lines.tones.keys)
        for ((kind, gate) in lines.gatesMs) assertTrue(gate.size == 2 && gate[0] in 1..<gate[1], "$kind gate $gate")
        assertEquals(lines.lines.size, lines.lines.toSet().size, "a line listed twice")
    }

    @Test
    fun theGreetingsAndGoodbyesAreRelaxedTheSmallSoundsHaveNoMoodBadNewsGetsSympathyAndTheFailureLinesAreSorry() {
        val relaxed = listOf(ClipKind.Pickup, ClipKind.Intro, ClipKind.IdleGoodbye, ClipKind.WrapUp)
        val noMood = listOf(ClipKind.Filler, ClipKind.Ack, ClipKind.NotedAck, ClipKind.QuestionAck, ClipKind.StillThere)
        val sorry = listOf(ClipKind.Apology, ClipKind.AppTurnApology, ClipKind.LimitReached, ClipKind.OutOfMinutes, ClipKind.ResetTime, ClipKind.OutOfMonth, ClipKind.CannotTalk)
        val tones = relaxed.associateWith { Tone.Relaxed } + noMood.associateWith { Tone.Guessing } + (ClipKind.UpsetAck to Tone.Concerned) + sorry.associateWith { Tone.Sorry }
        assertEquals(tones, lines.tones)
    }
}
