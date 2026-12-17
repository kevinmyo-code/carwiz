package app.otto.gemini

import app.otto.voice.Tone
import app.otto.voice.TurnMark
import app.otto.voice.TurnTimer
import app.otto.voice.VendorWait
import app.otto.voice.eachWithin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalCoroutinesApi::class)
class GeminiTextToSpeechTest {
    @Test
    fun audioStreamsAsWholeLittleEndianSamplesWithASplitSampleJoined() = runTest {
        val audio = GeminiTextToSpeech(FakeGeminiStream("tts/speech.sse"), backgroundScope) {}.speak("One code.", Tone.Advisor).toList()
        assertEquals(listOf(listOf<Short>(1), listOf<Short>(2, Short.MAX_VALUE, Short.MIN_VALUE)), audio.map { it.pcm.toList() })
    }

    @Test
    fun audioAtAnotherRateFailsLoudlyInsteadOfPlayingAtTheWrongPitch() = runTest {
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(FakeGeminiStream("tts/wrong-rate.sse"), backgroundScope) {}.speak("Hi.", Tone.Advisor).toList() }
        assertEquals("text to speech sent 16000 Hz audio, the speaker plays 24000 Hz", failed.message)
    }

    @Test
    fun audioThatEndsMidSampleFailsLoudly() = runTest {
        assertFailsWith<GeminiFailed> { GeminiTextToSpeech(FakeGeminiStream("tts/cut-mid-sample.sse"), backgroundScope) {}.speak("Hi.", Tone.Advisor).toList() }
    }

    @Test
    fun aSentenceThatEndsWithNoAudioFailsLoudlyWithItsFinishReason() = runTest {
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(FakeGeminiStream("tts/no-audio.sse"), backgroundScope) {}.speak("Hi.", Tone.Advisor).toList() }
        assertEquals("text to speech sent no audio, finish reason OTHER", failed.message)
    }

    @Test
    fun anErrorEventFailsLoudly() = runTest {
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(FakeGeminiStream("text/error.sse"), backgroundScope) {}.speak("Hi.", Tone.Advisor).toList() }
        assertEquals("text to speech refused: server_error_unavailable", failed.message)
    }

    @Test
    fun aSlowTurnCountNeverHoldsBackTheFirstAudioAndStillCountsTheTurn() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse").apply { countMs = 2_000 }
        stream.startTurn(GeminiTurn("call-1"))
        var firstAudioAtMs: Long? = null
        GeminiTextToSpeech(stream, backgroundScope) {}.speak("Hi, this is Otto.", Tone.Advisor).collect { if (firstAudioAtMs == null) firstAudioAtMs = currentTime }
        assertEquals(0L, firstAudioAtMs)
        delay(2_000)
        assertEquals(listOf("events ${GeminiSpeechWire.MODEL}", "count call-1"), stream.calls)
    }

    @Test
    fun aSlowTurnCountNeitherHoldsBackTheNextSentenceNorTripsTheNextAudioWait() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse").apply { countMs = 5_000 }
        stream.startTurn(GeminiTurn("call-1"))
        val speech = GeminiTextToSpeech(stream, backgroundScope) {}
        val marks = mutableListOf<TurnMark>()
        val timer = TurnTimer(testScheduler.timeSource) { marks += it }
        val doneAtMs = listOf("Hi, this is Otto.", "Let's set up your car.").map { sentence ->
            speech.speak(sentence, Tone.Advisor).eachWithin(VendorWait.TextToSpeechFirstAudio, VendorWait.TextToSpeechNextAudio, timer).toList()
            currentTime
        }
        assertEquals(listOf(0L, 0L), doneAtMs)
        assertEquals(emptyList(), marks)
    }

    @Test
    fun aTurnCountRefusedWhileTheSentenceStreamsFailsTheSpeech() = runTest {
        val fixture = FakeGeminiStream("tts/speech.sse")
        val stream = object : GeminiStream by fixture {
            override suspend fun countTurn() {
                delay(100)
                throw GeminiFailed("turn count refused: server_error_quota")
            }

            override fun events(model: String, body: JsonObject): Flow<JsonObject> = flow {
                delay(1_000)
                emitAll(fixture.events(model, body))
            }
        }
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(stream, backgroundScope) {}.speak("Hi.", Tone.Advisor).toList() }
        assertEquals("turn count refused: server_error_quota", failed.message)
    }

    @Test
    fun aRefusedTurnCountStillFailsTheSpeech() = runTest {
        val stream = object : GeminiStream by FakeGeminiStream("tts/speech.sse") {
            override suspend fun countTurn() = throw GeminiFailed("turn count refused: server_error_quota")
        }
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(stream, backgroundScope) {}.speak("Hi.", Tone.Advisor).toList() }
        assertEquals("turn count refused: server_error_quota", failed.message)
    }

    @Test
    fun theRequestAsksFlashLiteTtsForAudioOfTheSentenceInOttosVoice() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse")
        GeminiTextToSpeech(stream, backgroundScope) {}.speak("One code.", Tone.Advisor).toList()
        val (model, body) = stream.asked.single()
        assertEquals("gemini-3.8-flash-lite-tts", model)
        val part = body.getValue("contents").jsonArray.single().jsonObject.getValue("parts").jsonArray.single().jsonObject
        assertEquals("One code.", part.getValue("text").jsonPrimitive.content)
        val config = body.getValue("generationConfig").jsonObject
        assertEquals(listOf("AUDIO"), config.getValue("responseModalities").jsonArray.map { it.jsonPrimitive.content })
        val voice = config.getValue("speechConfig").jsonObject.getValue("voiceConfig").jsonObject.getValue("voice")
        assertEquals("Charon", voice.jsonPrimitive.content)
    }

    @Test
    fun warmingUpOpensTheConnection() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse")
        GeminiTextToSpeech(stream, backgroundScope) {}.warmUp()
        assertEquals(1, stream.warmUps)
    }
}
