package app.otto.voice.gemini

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.toList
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
    fun speechHasItsTurnCountedBeforeItAsksForAudio() = runTest {
        val stream = FakeGeminiStream("tts/speech.sse")
        stream.startTurn("call-1")
        GeminiTextToSpeech(stream).speak("Otto here.").toList()
        assertEquals(listOf("count call-1", "events ${GeminiSpeechWire.MODEL}"), stream.calls)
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
