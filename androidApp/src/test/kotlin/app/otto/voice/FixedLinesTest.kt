package app.otto.voice

import app.otto.gemini.GeminiSpeechWire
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
    private val lines = FixedClips.lines { File("src/main/assets/${FixedClips.FOLDER}/$it").readBytes() }
    private val speechRequest = Json.parseToJsonElement(File("../shared/gemini/speech-request.json").readText()).jsonObject

    @Test
    fun theSpokenGreetingsAreThePickupLinesInTheirOrder() {
        val spoken = SpokenGreetings.fitting(Opening.OttoAsks("What do you drive?")) + SpokenGreetings.fitting(Opening.UserLeads(car = null))
        assertEquals(lines.words(ClipKind.Pickup), spoken)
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
        for ((kind, gate) in lines.gatesMs) assertTrue(gate.size == 2 && gate[0] in 1..<gate[1], "$kind gate $gate")
        assertEquals(lines.lines.size, lines.lines.toSet().size, "a line listed twice")
    }

    @Test
    fun theRenderScriptAsksForSpeechExactlyAsThePhoneDoes() {
        assertEquals(GeminiSpeechWire.MODEL, speechRequest.getValue("model").jsonPrimitive.content)
        assertEquals(ReplyAudio.SAMPLE_RATE_HZ, speechRequest.getValue("rate").jsonPrimitive.int)
        val sentence = speechRequest.getValue("sentence").jsonPrimitive.content
        assertEquals(GeminiSpeechWire.body(sentence), speechRequest.getValue("body"))
    }
}
