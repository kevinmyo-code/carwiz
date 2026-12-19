package app.otto.cartesia

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.AudioWindow
import app.otto.voice.DailyLimitReached
import app.otto.voice.SpeechToTextStep
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CartesiaSpeechToTextTest {
    private val sockets = FakeCartesiaSockets()
    private val logged = mutableListOf<String>()

    private fun TestScope.speechToText(tokens: CartesiaTokens = CartesiaTokens { "token/1+" }) = CartesiaSpeechToText(sockets, tokens, backgroundScope, VoiceLog { logged += it })

    private fun window(vararg samples: Short) = AudioWindow(samples, TimeSource.Monotonic.markNow())

    private fun transcript(text: String, final: Boolean) = """{"type":"transcript","is_final":$final,"request_id":"r","text":"$text"}"""

    @Test
    fun aTurnStreamsLittleEndianAudioToInkTwoWithTheTokenInTheQuery() = runTest {
        val stt = speechToText()

        stt.send(window(1, -2))
        runCurrent()

        val socket = sockets.opened.single()
        assertEquals("wss://api.cartesia.ai/stt/websocket?model=ink-2&encoding=pcm_s16le&sample_rate=16000&cartesia_version=2026-08-14&access_token=token%2F1%2B", socket.url)
        assertContentEquals(byteArrayOf(1, 0, -2, -1), socket.bytes.single())
    }

    @Test
    fun partialWordsShowWhileTheUserTalks() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        val socket = sockets.opened.single()
        val shown = async(start = CoroutineStart.UNDISPATCHED) { stt.heardSoFar.first { it == "Is my car okay" } }

        socket.listener.heard(transcript("Is my ", final = true))
        socket.listener.heard(transcript("car okay", final = false))

        assertEquals("Is my car okay", shown.await())
    }

    @Test
    fun finishingATurnFinalizesAndReturnsTheFinalTextAtFlushDone() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        val socket = sockets.opened.single()
        socket.listener.opened()
        socket.listener.heard(transcript("Any ", final = true))
        val steps = mutableListOf<SpeechToTextStep>()

        val words = async { stt.finishTurn { steps += it } }
        runCurrent()
        assertEquals(InkWire.FINALIZE, socket.texts.single())
        socket.listener.heard(transcript("codes", final = false))
        socket.listener.heard(transcript("codes?", final = true))
        socket.listener.heard("""{"type":"flush_done","request_id":"r"}""")

        assertEquals("Any codes?", words.await())
        assertEquals(listOf(SpeechToTextStep.EndSent, SpeechToTextStep.Interim(1), SpeechToTextStep.FinalPiece(6), SpeechToTextStep.Final(10)), steps)
        assertTrue(socket.closed)
    }

    @Test
    fun theWordsAfterFinalizeArePassedOnBeforeFlushDone() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        val socket = sockets.opened.single()
        socket.listener.opened()
        socket.listener.heard(transcript("Any ", final = true))
        val soFar = mutableListOf<String>()

        val words = async { stt.finishTurn(soFar::add) {} }
        runCurrent()
        socket.listener.heard(transcript("codes", final = false))
        socket.listener.heard(transcript("codes?", final = true))
        socket.listener.heard("""{"type":"flush_done","request_id":"r"}""")

        assertEquals("Any codes?", words.await())
        assertEquals(listOf("Any codes", "Any codes?"), soFar)
    }

    @Test
    fun theNextTurnGetsAFreshSocketOpenedAsTheLastOneFinishes() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        val first = sockets.opened.single()

        val words = async { stt.finishTurn {} }
        runCurrent()
        first.listener.heard("""{"type":"flush_done","request_id":"r"}""")
        words.await()

        assertEquals(2, sockets.opened.size)
        stt.send(window(2))
        assertEquals(1, sockets.opened[1].bytes.size)
    }

    @Test
    fun audioHeardBeforeTheTokenArrivesIsSentOnceTheSocketOpens() = runTest {
        val stt = speechToText()

        stt.send(window(1))
        stt.send(window(2))
        assertTrue(sockets.opened.isEmpty())
        runCurrent()

        assertEquals(2, sockets.opened.single().bytes.size)
    }

    @Test
    fun setUpWaitsForTheSocketToOpen() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()

        val setUp = async { stt.awaitSetUp() }
        runCurrent()
        assertTrue(setUp.isActive)
        sockets.opened.single().listener.opened()
        setUp.await()
    }

    @Test
    fun anErrorMessageFailsTheTurnLoudly() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        sockets.opened.single().listener.heard("""{"type":"error","status_code":401,"title":"Unauthorized","message":"token expired","request_id":"r"}""")

        val failed = assertFailsWith<CartesiaFailed> { stt.finishTurn {} }

        assertEquals("speech to text refused: token expired", failed.message)
        assertEquals(401, failed.status)
    }

    @Test
    fun aHandshakeRefusedForCreditsFailsTheTurnAsAnAccountStop() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        sockets.opened.single().listener.failed(CartesiaFailed.refused(CartesiaWire.SPEECH_TO_TEXT, 402, """{"error_code":"quota_exceeded","title":"Model credits limit reached"}"""))

        val refused = assertFailsWith<AccountRefused> { stt.finishTurn {} }

        assertEquals(AccountStop.CartesiaCredits, refused.stop)
    }

    @Test
    fun aWarmUpRefusedForCreditsFailsAsAnAccountStop() = runTest {
        val stt = speechToText()
        val warming = async { runCatching { stt.warmUp() } }
        runCurrent()
        sockets.opened.single().listener.failed(CartesiaFailed.refused(CartesiaWire.SPEECH_TO_TEXT, 402, ""))

        assertEquals(AccountStop.CartesiaCredits, (warming.await().exceptionOrNull() as AccountRefused).stop)
    }

    @Test
    fun theDailyLimitOnTheTokenReachesTheTurn() = runTest {
        val stt = speechToText { throw DailyLimitReached() }
        stt.send(window(1))
        runCurrent()

        assertFailsWith<DailyLimitReached> { stt.finishTurn {} }
    }

    @Test
    fun aClosedWarmSocketIsReplacedBeforeTheTurnStarts() = runTest {
        val stt = speechToText()
        val warming = async { stt.warmUp() }
        runCurrent()
        sockets.opened.single().listener.opened()
        warming.await()
        sockets.opened.single().listener.closed(1006)

        stt.send(window(1))
        runCurrent()

        assertEquals(2, sockets.opened.size)
        assertEquals(listOf("stt_warm replaced reason=closed"), logged)
    }
}
