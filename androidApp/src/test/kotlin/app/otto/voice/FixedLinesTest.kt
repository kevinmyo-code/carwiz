package app.otto.voice

import app.otto.gemini.GeminiSpeechWire
import app.otto.gemini.GeminiToneStyle
import app.otto.voice.demo.PlaceholderClips
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class FixedLinesTest {
    private val lines = FixedClips.lines { File("src/main/assets/${ClipSet.Gemini.path(it)}").readBytes() }
    private val speechRequest = Json.parseToJsonElement(File("../shared/gemini/speech-request.json").readText()).jsonObject
    private val toneStyles = Json.parseToJsonElement(File("../shared/gemini/tone-styles.json").readText()).jsonObject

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
    fun theGreetingsAndFillersAreTheAdvisorAndTheFailureLinesAreSorry() {
        val advisor = listOf(ClipKind.Pickup, ClipKind.Intro, ClipKind.Filler, ClipKind.Ack, ClipKind.QuestionAck, ClipKind.StillThere, ClipKind.IdleGoodbye, ClipKind.WrapUp)
        val sorry = listOf(ClipKind.Apology, ClipKind.AppTurnApology, ClipKind.LimitReached, ClipKind.OutOfMinutes, ClipKind.ResetTime)
        val tones = advisor.associateWith { Tone.Advisor } + sorry.associateWith { Tone.Sorry }
        assertEquals(tones, lines.tones)
    }

    @Test
    fun theToneStylesFileIsThePhonesStyleForEveryTone() {
        assertEquals(Tone.entries.associate { it.name to GeminiToneStyle.of(it) }, toneStyles.mapValues { it.value.jsonPrimitive.content })
    }

    @Test
    fun theRenderScriptAsksForSpeechExactlyAsThePhoneDoes() {
        assertEquals(GeminiSpeechWire.MODEL, speechRequest.getValue("model").jsonPrimitive.content)
        assertEquals(ReplyAudio.SAMPLE_RATE_HZ, speechRequest.getValue("rate").jsonPrimitive.int)
        val sentence = speechRequest.getValue("sentence").jsonPrimitive.content
        val style = speechRequest.getValue("style").jsonPrimitive.content
        assertEquals(GeminiSpeechWire.body(sentence, style), speechRequest.getValue("body"))
    }
}
