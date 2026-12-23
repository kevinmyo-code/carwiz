package app.otto.cartesia

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.OttoVoice
import app.otto.voice.ReplyAudio
import app.otto.voice.SpeechSound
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalCoroutinesApi::class)
class CartesiaTextToSpeechTest {
    private val sockets = FakeCartesiaSockets()
    private val log = mutableListOf<String>()
    private val wade = checkNotNull(SonicSpeaker.of(OttoVoice.Standard))
    private val another = SonicSpeaker("another-voice", ownPace = 1.1)
    private var speaker = wade
    private val tts = CartesiaTextToSpeech(sockets, { "tts-token" }, VoiceLog { log += it }) { speaker }

    private fun chunk(context: String, vararg bytes: Byte) = """{"type":"chunk","data":"${Base64.encode(bytes)}","done":false,"status_code":206,"step_time":1,"context_id":"$context"}"""

    private fun done(context: String) = """{"type":"done","done":true,"status_code":206,"context_id":"$context"}"""

    private fun JsonObject.voiceId() = getValue("voice").jsonObject.getValue("id").jsonPrimitive.content

    private fun JsonObject.speed() = getValue("generation_config").jsonObject.getValue("speed").jsonPrimitive.content

    private fun flushed(context: String, id: Int) = """{"type":"flush_done","done":false,"flush_done":true,"flush_id":$id,"status_code":206,"context_id":"$context"}"""

    private fun CartesiaTextToSpeech.speak(sentence: String, tone: Tone): Flow<ReplyAudio> =
        speak(flowOf(sentence), tone).filterIsInstance<SpeechSound.Audio>().map { it.audio }

    private fun List<SpeechSound>.heard(): List<List<Short>?> = map { (it as? SpeechSound.Audio)?.audio?.pcm?.toList() }

    private fun JsonObject.text(field: String): String? = get(field)?.jsonPrimitive?.content

    private fun sentTo(context: String): List<JsonObject> =
        sockets.opened.single().texts.map { Json.parseToJsonElement(it).jsonObject }.filter { it.text("context_id") == context }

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
        assertEquals("true", asked.getValue("continue").jsonPrimitive.content)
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
        val settings = mapOf(
            Tone.Advisor to """{"emotion":"confident","speed":1.5}""",
            Tone.Concerned to """{"emotion":"sympathetic","speed":1.5}""",
            Tone.Steady to """{"emotion":"calm","speed":1.5}""",
            Tone.Relaxed to """{"emotion":"happy","speed":1.5}""",
            Tone.Glad to """{"emotion":"enthusiastic","speed":1.5}""",
            Tone.Laughing to """{"emotion":"happy","speed":1.5}""",
            Tone.Guessing to """{"speed":1.5}""",
            Tone.Sorry to """{"emotion":"apologetic","speed":1.5}""",
            Tone.Slower to """{"speed":1.0}""",
        )
        assertEquals(Tone.entries.toSet(), settings.keys)
        val speaking = settings.keys.map { tone -> launch { tts.speak("Once more.", tone).toList() }.also { runCurrent() } }

        assertEquals(settings.values.toList(), settings.values.indices.map { sentTo("otto-$it").first().getValue("generation_config").toString() })
        speaking.forEach { it.cancel() }
    }

    @Test
    fun onlyALaughingSentenceOpensWithSonicsLaugh() = runTest {
        val speaking = Tone.entries.map { tone -> launch { tts.speak("It can wait.", tone).toList() }.also { runCurrent() } }

        val transcripts = Tone.entries.associateWith { sentTo("otto-${it.ordinal}").first().getValue("transcript").jsonPrimitive.content }
        assertEquals("[laughter] It can wait.", transcripts[Tone.Laughing])
        assertEquals(setOf("It can wait."), transcripts.filterKeys { it != Tone.Laughing }.values.toSet())
        speaking.forEach { it.cancel() }
    }

    @Test
    fun aLaughingRunLaughsOnlyBeforeItsFirstSentence() = runTest {
        val speaking = launch { tts.speak(flowOf("Oh, yeah, easy one.", "It's the gas cap."), Tone.Laughing).toList() }
        runCurrent()

        assertEquals(listOf("[laughter] Oh, yeah, easy one.", "", " It's the gas cap.", "", ""), sentTo("otto-0").map { it.text("transcript") })
        speaking.cancel()
    }

    @Test
    fun aLaughingRunThatNeverGotAWordAsksForNoLaugh() = runTest {
        val speaking = launch { tts.speak(emptyFlow(), Tone.Laughing).toList() }
        runCurrent()

        assertEquals("", sent().getValue("transcript").jsonPrimitive.content)
        speaking.cancel()
    }

    @Test
    fun twoRunsShareOneSocketInTheirOwnContexts() = runTest {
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
    fun aRunIsOneContextWithTheFirstSentenceUnbufferedAFlushAfterEachSentenceAndAnEmptyEnd() = runTest {
        val audio = async { tts.speak(flowOf("Your car has one code.", "It is P0420.", "Want more?"), Tone.Advisor).toList() }
        runCurrent()

        val first = "${SonicWire.FIRST_PIECE_BUFFER_MS}"
        val later = "${SonicWire.WRITING_BUFFER_MS}"
        val sent = sentTo("otto-0")
        assertEquals(sockets.opened.single().texts.size, sent.size)
        assertEquals(
            listOf(
                listOf("Your car has one code.", "true", null, first),
                listOf("", "true", "true", later),
                listOf(" It is P0420.", "true", null, later),
                listOf("", "true", "true", later),
                listOf(" Want more?", "true", null, later),
                listOf("", "true", "true", later),
                listOf("", "false", null, later),
            ),
            sent.map { listOf(it.text("transcript"), it.text("continue"), it.text("flush"), it.text("max_buffer_delay_ms")) },
        )
        val changing = setOf("transcript", "continue", "flush", "max_buffer_delay_ms")
        assertEquals(1, sent.map { it - changing }.toSet().size)
        audio.cancel()
    }

    @Test
    fun aVoiceChosenBetweenRunsIsHeardOnTheNextRunAtItsOwnPace() = runTest {
        val first = async { tts.speak("One code.", Tone.Advisor).toList() }
        runCurrent()
        speaker = another
        val second = async { tts.speak("It is P0420.", Tone.Concerned).toList() }
        val slower = async { tts.speak("Once more.", Tone.Slower).toList() }
        runCurrent()

        val opened = List(3) { sentTo("otto-$it").first() }
        assertEquals(listOf(SonicVoice.VOICE, "another-voice", "another-voice"), opened.map { it.voiceId() })
        assertEquals(listOf(SonicVoice.Advisor.speed.toString(), "1.1", "1.0"), opened.map { it.speed() })
        assertEquals("sympathetic", opened[1].getValue("generation_config").jsonObject.getValue("emotion").jsonPrimitive.content)
        listOf(first, second, slower).forEach { it.cancel() }
    }

    @Test
    fun aVoiceChosenWhileARunIsWrittenWaitsForTheNextOne() = runTest {
        val sentences = Channel<String>(Channel.UNLIMITED)
        val audio = async { tts.speak(sentences.consumeAsFlow(), Tone.Advisor).toList() }
        sentences.send("Your car has one code.")
        runCurrent()
        speaker = another
        sentences.send("It is P0420.")
        sentences.close()
        runCurrent()
        val next = async { tts.speak("Clear it?", Tone.Advisor).toList() }
        runCurrent()

        assertEquals(setOf(SonicVoice.VOICE), sentTo("otto-0").map { it.voiceId() }.toSet())
        assertEquals(setOf("another-voice"), sentTo("otto-1").map { it.voiceId() }.toSet())
        listOf(audio, next).forEach { it.cancel() }
    }

    @Test
    fun aSentenceIsSentAsItComesAndItsAudioIsHeardWhileTheRunIsStillWritten() = runTest {
        val sentences = Channel<String>(Channel.UNLIMITED)
        val heard = mutableListOf<SpeechSound>()
        val speaking = launch { tts.speak(sentences.consumeAsFlow(), Tone.Advisor).toList(heard) }
        sentences.send("Your car has one code.")
        runCurrent()
        val listener = sockets.opened.single().listener
        listener.heard(chunk("otto-0", 1, 0))
        runCurrent()
        assertEquals(listOf<List<Short>?>(listOf(1)), heard.heard())

        sentences.send("It is P0420.")
        sentences.close()
        runCurrent()
        assertEquals(listOf("Your car has one code.", "", " It is P0420.", "", ""), sentTo("otto-0").map { it.text("transcript") })
        listener.heard(done("otto-0"))
        speaking.join()
    }

    @Test
    fun aFlushThatIsDoneEndsTheSentenceBetweenItsAudioAndTheNext() = runTest {
        val sounds = async { tts.speak(flowOf("One.", "Two."), Tone.Advisor).toList() }
        runCurrent()
        val listener = sockets.opened.single().listener

        listener.heard(chunk("otto-0", 1, 0))
        listener.heard(chunk("otto-0", 2, 0))
        listener.heard(flushed("otto-0", 0))
        listener.heard(chunk("otto-0", 3, 0))
        listener.heard(flushed("otto-0", 1))
        listener.heard(done("otto-0"))

        assertEquals(listOf(listOf<Short>(1), listOf<Short>(2), null, listOf<Short>(3), null), sounds.await().heard())
    }

    @Test
    fun aSecondFlushThatIsDoneWithNoSoundSinceTheFirstEndsNoOtherSentence() = runTest {
        val sounds = async { tts.speak(flowOf("Oh, yeah, easy one.", "It's the gas cap."), Tone.Laughing).toList() }
        runCurrent()
        val listener = sockets.opened.single().listener

        listener.heard(chunk("otto-0", 1, 0))
        listener.heard(flushed("otto-0", 0))
        listener.heard(flushed("otto-0", 1))
        listener.heard(chunk("otto-0", 2, 0))
        listener.heard(flushed("otto-0", 2))
        listener.heard(done("otto-0"))

        assertEquals(listOf(listOf<Short>(1), null, listOf<Short>(2), null), sounds.await().heard())
    }

    @Test
    fun aContextThatIsDoneBeforeItsLastFlushEndsTheRun() = runTest {
        val sounds = async { tts.speak(flowOf("One.", "Two."), Tone.Advisor).toList() }
        runCurrent()
        val listener = sockets.opened.single().listener

        listener.heard(chunk("otto-0", 1, 0))
        listener.heard(done("otto-0"))

        assertEquals(listOf<List<Short>?>(listOf(1)), sounds.await().heard())
        assertEquals(emptyList(), log)
    }

    @Test
    fun aContextThatIsDoneWhileWordsAreStillToComeIsLogged() = runTest {
        val sentences = Channel<String>(Channel.UNLIMITED)
        val sounds = async { tts.speak(sentences.consumeAsFlow(), Tone.Advisor).toList() }
        sentences.send("One.")
        runCurrent()
        val listener = sockets.opened.single().listener

        listener.heard(chunk("otto-0", 1, 0))
        listener.heard(done("otto-0"))

        assertEquals(listOf<List<Short>?>(listOf(1)), sounds.await().heard())
        assertEquals(listOf("tts_context ended_early"), log)
    }

    @Test
    fun anErrorAfterTheFirstSentenceFailsTheRun() = runTest {
        val heard = mutableListOf<SpeechSound>()
        val failure = async { runCatching { tts.speak(flowOf("One.", "Two."), Tone.Advisor).toList(heard) }.exceptionOrNull() }
        runCurrent()
        val listener = sockets.opened.single().listener

        listener.heard(chunk("otto-0", 1, 0))
        listener.heard(flushed("otto-0", 0))
        listener.heard("""{"type":"error","status_code":500,"message":"internal error","context_id":"otto-0"}""")

        assertTrue(failure.await() is CartesiaFailed)
        assertEquals(listOf(listOf<Short>(1), null), heard.heard())
    }
}
