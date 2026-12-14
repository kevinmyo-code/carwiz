package app.otto.gemini

import app.otto.voice.Tone
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiToneStyleTest {
    private val base = "a seasoned, down-to-earth mechanic with a deep, warm voice, confident and to the point, talking fast, like a busy mechanic between jobs"

    private fun styleOf(body: JsonObject): String? {
        val part = body.getValue("contents").jsonArray.single().jsonObject.getValue("parts").jsonArray.single().jsonObject
        return part["speechMetadata"]?.jsonObject?.getValue("style")?.jsonPrimitive?.content
    }

    private class RefusesStyles(
        private val status: Int,
        private val plainToo: Boolean = false,
        private val fixture: FakeGeminiStream = FakeGeminiStream("tts/speech.sse"),
    ) : GeminiStream by fixture {
        val asked = mutableListOf<JsonObject>()

        override suspend fun countTurn() = Unit

        override fun events(model: String, body: JsonObject): Flow<JsonObject> {
            asked += body
            val refused = plainToo || "speechMetadata" in body.toString()
            return if (refused) flow { throw GeminiRefusal.of(model, status, "{\"error\":{\"code\":$status}}") } else fixture.events(model, body)
        }
    }

    @Test
    fun eachToneHasItsStyleOnTheSameBase() {
        val styles = mapOf(
            Tone.Advisor to base,
            Tone.Concerned to "$base, with gentle concern",
            Tone.Steady to "$base, firm, unhurried and very clear",
            Tone.Relaxed to "$base, relaxed and easygoing",
            Tone.Sorry to "$base, sincere and apologetic",
            Tone.Slower to "$base, speaking slowly and simply",
        )
        assertEquals(Tone.entries.toSet(), styles.keys)
        styles.forEach { (tone, style) -> assertEquals(style, GeminiToneStyle.of(tone), tone.name) }
    }

    @Test
    fun theStyleRidesOnTheTextPartAndNoStyleLeavesTheBodyAsBefore() {
        assertEquals("$base, with gentle concern", styleOf(GeminiSpeechWire.body("Hi.", GeminiToneStyle.of(Tone.Concerned))))
        assertNull(styleOf(GeminiSpeechWire.body("Hi.", style = null)))
    }

    @Test
    fun eachSentenceAsksForTheStyleOfItsTone() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse")
        val speech = GeminiTextToSpeech(stream, backgroundScope) {}
        speech.speak("Your light is on.", Tone.Concerned).toList()
        speech.speak("Sure.", Tone.Advisor).toList()
        assertEquals(listOf("$base, with gentle concern", base), stream.asked.map { styleOf(it.second) })
    }

    @Test
    fun aStyleRefusedWithA400IsSentOnceWithoutItAndStaysOffForTheCall() = runTest {
        val stream = RefusesStyles(status = 400)
        val log = mutableListOf<String>()
        val speech = GeminiTextToSpeech(stream, backgroundScope, VoiceLog { log += it })
        val audio = speech.speak("Your light is on.", Tone.Concerned).toList()
        speech.speak("Let's take a look.", Tone.Concerned).toList()
        assertTrue(audio.isNotEmpty())
        assertEquals(listOf("$base, with gentle concern", null, null), stream.asked.map(::styleOf))
        assertEquals(listOf("tts_style_refused tone=concerned"), log)
    }

    @Test
    fun aRequestRefusedWithAndWithoutTheStyleFailsAndKeepsTheStyleForTheNextSentence() = runTest {
        val stream = RefusesStyles(status = 400, plainToo = true)
        val log = mutableListOf<String>()
        val speech = GeminiTextToSpeech(stream, backgroundScope, VoiceLog { log += it })
        repeat(2) { assertFailsWith<GeminiFailed> { speech.speak("Hi.", Tone.Concerned).toList() } }
        assertEquals(listOf("$base, with gentle concern", null, "$base, with gentle concern", null), stream.asked.map(::styleOf))
        assertEquals(emptyList(), log)
    }

    @Test
    fun aRefusalThatIsNotA400IsNotRetried() = runTest {
        val stream = RefusesStyles(status = 503)
        assertFailsWith<GeminiFailed> { GeminiTextToSpeech(stream, backgroundScope) {}.speak("Hi.", Tone.Advisor).toList() }
        assertEquals(1, stream.asked.size)
    }
}
