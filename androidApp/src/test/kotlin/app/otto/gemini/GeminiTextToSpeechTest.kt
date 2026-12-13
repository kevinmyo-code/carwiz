package app.otto.gemini

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiTextToSpeechTest {
    @Test
    fun audioStreamsAsWholeLittleEndianSamplesWithASplitSampleJoined() = runTest {
        val audio = GeminiTextToSpeech(FakeGeminiStream("tts/speech.sse")).speak("One code.").toList()
        assertEquals(listOf(listOf<Short>(1), listOf<Short>(2, Short.MAX_VALUE, Short.MIN_VALUE)), audio.map { it.pcm.toList() })
    }

    @Test
    fun audioAtAnotherRateFailsLoudlyInsteadOfPlayingAtTheWrongPitch() = runTest {
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(FakeGeminiStream("tts/wrong-rate.sse")).speak("Hi.").toList() }
        assertEquals("text to speech sent 16000 Hz audio, the speaker plays 24000 Hz", failed.message)
    }

    @Test
    fun audioThatEndsMidSampleFailsLoudly() = runTest {
        assertFailsWith<GeminiFailed> { GeminiTextToSpeech(FakeGeminiStream("tts/cut-mid-sample.sse")).speak("Hi.").toList() }
    }

    @Test
    fun anErrorEventFailsLoudly() = runTest {
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(FakeGeminiStream("text/error.sse")).speak("Hi.").toList() }
        assertEquals("text to speech refused: server_error_unavailable", failed.message)
    }

    @Test
    fun aSlowTurnCountNeverHoldsBackTheFirstAudioAndStillCountsTheTurn() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse").apply { countMs = 2_000 }
        stream.startTurn("call-1")
        var firstAudioAtMs: Long? = null
        GeminiTextToSpeech(stream).speak("Hi, this is Otto.").collect { if (firstAudioAtMs == null) firstAudioAtMs = currentTime }
        assertEquals(0L, firstAudioAtMs)
        assertEquals(listOf("events ${GeminiSpeechWire.MODEL}", "count call-1"), stream.calls)
    }

    @Test
    fun aRefusedTurnCountStillFailsTheSpeech() = runTest {
        val stream = object : GeminiStream by FakeGeminiStream("tts/speech.sse") {
            override suspend fun countTurn() = throw GeminiFailed("turn count refused: server_error_quota")
        }
        val failed = assertFailsWith<GeminiFailed> { GeminiTextToSpeech(stream).speak("Hi.").toList() }
        assertEquals("turn count refused: server_error_quota", failed.message)
    }

    @Test
    fun theRequestAsksFlashTtsForAudioOfTheSentenceInOttosVoice() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse")
        GeminiTextToSpeech(stream).speak("One code.").toList()
        val (model, body) = stream.asked.single()
        assertEquals("gemini-3.8-flash-tts", model)
        val part = body.getValue("contents").jsonArray.single().jsonObject.getValue("parts").jsonArray.single().jsonObject
        assertEquals("One code.", part.getValue("text").jsonPrimitive.content)
        val config = body.getValue("generationConfig").jsonObject
        assertEquals(listOf("AUDIO"), config.getValue("responseModalities").jsonArray.map { it.jsonPrimitive.content })
        val voice = config.getValue("speechConfig").jsonObject.getValue("voiceConfig").jsonObject.getValue("voice")
        assertEquals("Puck", voice.jsonPrimitive.content)
    }

    @Test
    fun warmingUpOpensTheConnection() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse")
        GeminiTextToSpeech(stream).warmUp()
        assertEquals(1, stream.warmUps)
    }
}
