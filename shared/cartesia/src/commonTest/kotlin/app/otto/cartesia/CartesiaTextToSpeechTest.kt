package app.otto.cartesia

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.OttoVoice
import app.otto.voice.ReplyAudio
import app.otto.voice.Tone
import app.otto.voice.VoiceLog
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalCoroutinesApi::class)
class CartesiaTextToSpeechTest {
    private val sockets = FakeCartesiaSockets()
    private val wade = checkNotNull(SonicSpeaker.of(OttoVoice.Standard))
    private val another = SonicSpeaker("another-voice", ownPace = 1.1)
    private var speaker = wade
    private val tts = CartesiaTextToSpeech(sockets, { "tts-token" }, VoiceLog {}) { speaker }

    private fun chunk(context: String, vararg bytes: Byte) = """{"type":"chunk","data":"${Base64.encode(bytes)}","done":false,"status_code":206,"step_time":1,"context_id":"$context"}"""

    private fun done(context: String) = """{"type":"done","done":true,"status_code":206,"context_id":"$context"}"""

    private fun JsonObject.voiceId() = getValue("voice").jsonObject.getValue("id").jsonPrimitive.content

    private fun JsonObject.speed() = getValue("generation_config").jsonObject.getValue("speed").jsonPrimitive.content

    private fun sent(n: Int = 0): JsonObject = Json.parseToJsonElement(sockets.opened.single().texts[n]).jsonObject

    @Test
    fun aSentenceIsAskedOfSonicInOttosVoiceAsRawPcmAtTheSpeakersRate() = runTest {
        val audio = async { tts.speak("One code.", Tone.Advisor).toList() }
        runCurrent()

        val socket = sockets.opened.single()
        assertEquals("wss://api.cartesia.ai/tts/websocket?cartesia_version=2026-08-14&access_token=tts-token", socket.url)
        val asked = sent()
        assertEquals("sonic-3.6", asked.getValue("model_id").jsonPrimitive.content)
        assertEquals("One code.", asked.getValue("transcript").jsonPrimitive.content)
        assertEquals(SonicVoice.VOICE, asked.voiceId())
        assertEquals("""{"container":"raw","encoding":"pcm_s16le","sample_rate":${ReplyAudio.SAMPLE_RATE_HZ}}""", asked.getValue("output_format").toString())
        assertEquals("false", asked.getValue("continue").jsonPrimitive.content)
        assertEquals("""{"emotion":"confident","speed":1.5}""", asked.getValue("generation_config").toString())
        socket.listener.heard(done("otto-0"))
        audio.cancel()
    }

    @Test
    fun audioChunksBecomeSamplesEvenWhenASampleIsSplitBetweenChunks() = runTest {
        val audio = async { tts.speak("Hi.", Tone.Advisor).toList() }
        runCurrent()
        val listener = sockets.opened.single().listener

        listener.heard(chunk("otto-0", 1, 0, 2))
        listener.heard(chunk("otto-0", 0))
        listener.heard(done("otto-0"))

        assertEquals(listOf(listOf<Short>(1), listOf<Short>(2)), audio.await().map { it.pcm.toList() })
    }

    @Test
    fun aToneSetsSonicsEmotionOrSpeed() = runTest {
        val first = async { tts.speak("Pull over.", Tone.Steady).toList() }
        runCurrent()
        val second = async { tts.speak("Once more.", Tone.Slower).toList() }
        runCurrent()

        assertEquals("""{"emotion":"calm","speed":1.5}""", sent(0).getValue("generation_config").toString())
        assertEquals("""{"speed":1.0}""", sent(1).getValue("generation_config").toString())
        first.cancel()
        second.cancel()
    }

    @Test
    fun twoSentencesShareOneSocketInTheirOwnContexts() = runTest {
        val first = async { tts.speak("One.", Tone.Advisor).toList() }
        val second = async { tts.speak("Two.", Tone.Advisor).toList() }
        runCurrent()
        val listener = sockets.opened.single().listener

        listener.heard(chunk("otto-1", 2, 0))
        listener.heard(chunk("otto-0", 1, 0))
        listener.heard(done("otto-1"))
        listener.heard(done("otto-0"))

        assertEquals(listOf<Short>(1), first.await().single().pcm.toList())
        assertEquals(listOf<Short>(2), second.await().single().pcm.toList())
    }

    @Test
    fun aSentenceCutOffMidwayCancelsItsContext() = runTest {
        val audio = async { tts.speak("A long answer.", Tone.Advisor).take(1).toList() }
        runCurrent()
        val socket = sockets.opened.single()

        socket.listener.heard(chunk("otto-0", 1, 0))
        audio.await()

        assertEquals("""{"context_id":"otto-0","cancel":true}""", socket.texts.last())
    }

    @Test
    fun anErrorForTheContextFailsTheSentence() = runTest {
        val audio = async { runCatching { tts.speak("Hi.", Tone.Advisor).toList() } }
        runCurrent()

        sockets.opened.single().listener.heard("""{"type":"error","status_code":400,"title":"Bad","message":"voice not found","context_id":"otto-0"}""")

        val failed = audio.await().exceptionOrNull() as CartesiaFailed
        assertEquals("text to speech refused: voice not found", failed.message)
    }

    @Test
    fun aContextRefusedForCreditsFailsTheSentenceAsAnAccountStop() = runTest {
        val audio = async { runCatching { tts.speak("Hi.", Tone.Advisor).toList() } }
        runCurrent()

        sockets.opened.single().listener.heard("""{"type":"error","status_code":402,"message":"Generation stopped because this request ran out of credits.","context_id":"otto-0"}""")

        assertEquals(AccountStop.CartesiaCredits, (audio.await().exceptionOrNull() as AccountRefused).stop)
    }

    @Test
    fun aSocketRefusedForCreditsFailsTheWarmUpAsAnAccountStop() = runTest {
        val warming = async { runCatching { tts.warmUp() } }
        runCurrent()

        sockets.opened.single().listener.failed(CartesiaFailed.refused(CartesiaWire.TEXT_TO_SPEECH, 402, """{"error_code":"quota_exceeded"}"""))

        assertEquals(AccountStop.CartesiaCredits, (warming.await().exceptionOrNull() as AccountRefused).stop)
    }

    @Test
    fun aLateErrorForASentenceCutOffLeavesTheSocketAndTheNextSentenceAlone() = runTest {
        val cut = async { tts.speak("One code.", Tone.Advisor).toList() }
        runCurrent()
        cut.cancel()
        runCurrent()
        val next = async { tts.speak("Hi.", Tone.Advisor).toList() }
        runCurrent()
        val socket = sockets.opened.single()

        socket.listener.heard("""{"type":"error","status_code":400,"message":"context was cancelled","context_id":"otto-0"}""")
        socket.listener.heard(chunk("otto-1", 1, 0))
        socket.listener.heard(done("otto-1"))

        assertEquals(listOf(listOf<Short>(1)), next.await().map { it.pcm.toList() })
        assertFalse(socket.closed)
    }

    @Test
    fun anErrorWithNoContextStillFailsEverySentenceOnTheSocket() = runTest {
        val audio = async { runCatching { tts.speak("One code.", Tone.Advisor).toList() } }
        runCurrent()
        sockets.opened.single().listener.heard("""{"type":"error","status_code":500,"message":"internal error"}""")

        assertEquals("text to speech refused: internal error", audio.await().exceptionOrNull()?.message)
        assertTrue(sockets.opened.single().closed)
    }

    @Test
    fun closingTheVoiceClosesItsSocket() = runTest {
        val audio = async { tts.speak("One code.", Tone.Advisor).toList() }
        runCurrent()
        tts.close()

        assertTrue(sockets.opened.single().closed)
        audio.cancel()
    }

    @Test
    fun closingAVoiceThatNeverSpokeOpensNoSocket() = runTest {
        tts.close()

        assertEquals(emptyList(), sockets.opened)
    }

    @Test
    fun aSentenceWithNoAudioFailsLoudly() = runTest {
        val audio = async { runCatching { tts.speak("Hi.", Tone.Advisor).toList() } }
        runCurrent()

        sockets.opened.single().listener.heard(done("otto-0"))

        assertEquals("text to speech sent no audio", audio.await().exceptionOrNull()?.message)
    }

    @Test
    fun aClosedSocketFailsItsSentencesAndTheNextSentenceOpensANewOne() = runTest {
        val audio = async { runCatching { tts.speak("Hi.", Tone.Advisor).toList() } }
        runCurrent()
        sockets.opened.single().listener.closed(1011)
        assertTrue(audio.await().exceptionOrNull() is CartesiaFailed)

        val next = async { tts.speak("Again.", Tone.Advisor).toList() }
        runCurrent()

        assertEquals(2, sockets.opened.size)
        sockets.opened[1].listener.heard(chunk("otto-0", 3, 0))
        sockets.opened[1].listener.heard(done("otto-0"))
        assertContentEquals(shortArrayOf(3), next.await().single().pcm)
    }

    @Test
    fun warmingUpOpensTheSocketAndWaitsForIt() = runTest {
        val warming = async { tts.warmUp() }
        runCurrent()
        assertTrue(warming.isActive)

        sockets.opened.single().listener.opened()
        warming.await()
        assertEquals(1, sockets.opened.size)
    }

    @Test
    fun writtenPiecesGoToOneContextTheFirstUnbufferedAndAnEmptyLastPieceClosesIt() = runTest {
        val pieces = Channel<String>(Channel.UNLIMITED)
        val writer = checkNotNull(tts.writing)
        val audio = async { writer.speak(pieces.consumeAsFlow(), Tone.Advisor).toList() }
        pieces.send("Your car ")
        runCurrent()
        val listener = sockets.opened.single().listener
        listener.heard(chunk("otto-0", 1, 0))
        pieces.send("has one code.")
        pieces.close()
        runCurrent()

        val sentTexts = sockets.opened.single().texts.map { Json.parseToJsonElement(it).jsonObject }
        assertEquals(listOf("Your car ", "has one code.", ""), sentTexts.map { it.getValue("transcript").jsonPrimitive.content })
        assertEquals(listOf("true", "true", "false"), sentTexts.map { it.getValue("continue").jsonPrimitive.content })
        assertEquals(setOf("otto-0"), sentTexts.map { it.getValue("context_id").jsonPrimitive.content }.toSet())
        assertEquals(
            listOf("${SonicWire.FIRST_PIECE_BUFFER_MS}", "${SonicWire.WRITING_BUFFER_MS}", "${SonicWire.WRITING_BUFFER_MS}"),
            sentTexts.map { it.getValue("max_buffer_delay_ms").jsonPrimitive.content },
        )
        listener.heard(chunk("otto-0", 2, 0))
        listener.heard(done("otto-0"))
        assertEquals(listOf(listOf<Short>(1), listOf<Short>(2)), audio.await().map { it.pcm.toList() })
    }

    @Test
    fun aVoiceChosenMidCallIsHeardOnTheNextSentenceAtItsOwnPace() = runTest {
        val first = async { tts.speak("One code.", Tone.Advisor).toList() }
        runCurrent()
        speaker = another
        val second = async { tts.speak("It is P0420.", Tone.Concerned).toList() }
        val slower = async { tts.speak("Once more.", Tone.Slower).toList() }
        runCurrent()

        assertEquals(listOf(SonicVoice.VOICE, "another-voice", "another-voice"), List(3) { sent(it).voiceId() })
        assertEquals(listOf(SonicVoice.Advisor.speed.toString(), "1.1", "1.0"), List(3) { sent(it).speed() })
        assertEquals("sympathetic", sent(1).getValue("generation_config").jsonObject.getValue("emotion").jsonPrimitive.content)
        listOf(first, second, slower).forEach { it.cancel() }
    }

    @Test
    fun aVoiceChosenWhileASentenceIsWrittenWaitsForTheNextOne() = runTest {
        val pieces = Channel<String>(Channel.UNLIMITED)
        val writer = checkNotNull(tts.writing)
        val audio = async { writer.speak(pieces.consumeAsFlow(), Tone.Advisor).toList() }
        pieces.send("Your car ")
        runCurrent()
        speaker = another
        pieces.send("has one code.")
        pieces.close()
        runCurrent()
        val next = async { tts.speak("Clear it?", Tone.Advisor).toList() }
        runCurrent()

        assertEquals(List(3) { SonicVoice.VOICE } + "another-voice", List(4) { sent(it).voiceId() })
        listOf(audio, next).forEach { it.cancel() }
    }

    @Test
    fun aWholeSentenceAsksForNoBuffering() = runTest {
        val audio = async { tts.speak("One code.", Tone.Advisor).toList() }
        runCurrent()
        assertFalse("max_buffer_delay_ms" in sent())
        sockets.opened.single().listener.heard(done("otto-0"))
        audio.cancel()
    }
}
