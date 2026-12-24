package app.otto.cartesia

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.AudioWindow
import app.otto.voice.DailyLimitReached
import app.otto.voice.ExpectedWords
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

    private fun keyterms(url: String) = url.split('&').filter { it.startsWith("keyterm=") }.map { it.removePrefix("keyterm=") }

    private suspend fun TestScope.finishTheFirstTurn(stt: CartesiaSpeechToText) {
        stt.send(window(1))
        runCurrent()
        val words = async { stt.finishTurn {} }
        runCurrent()
        sockets.opened.first().listener.heard(FLUSH_DONE)
        words.await()
        runCurrent()
    }

    private fun TestScope.flushedTurn(): Pair<CartesiaSpeechToText, FakeCartesiaSockets.Opened> {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        val socket = sockets.opened.single()
        socket.listener.opened()
        stt.flushHeard()
        return stt to socket
    }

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
        socket.listener.heard(FLUSH_DONE)

        assertEquals("Any codes?", words.await())
        assertEquals(listOf(SpeechToTextStep.EndSent, SpeechToTextStep.Interim(1), SpeechToTextStep.FinalPiece(6), SpeechToTextStep.Final(10)), steps)
        assertTrue(socket.closed)
    }

    @Test
    fun aFlushAtAPauseFinalizesTheWordsSoFarWithoutEndingTheTurn() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        val socket = sockets.opened.single()
        socket.listener.opened()
        val shown = async(start = CoroutineStart.UNDISPATCHED) { stt.heardSoFar.first { it == "Any codes" } }

        stt.flushHeard()
        assertEquals(InkWire.FINALIZE, socket.texts.single())
        socket.listener.heard(transcript("Any codes", final = true))
        socket.listener.heard(FLUSH_DONE)
        assertEquals("Any codes", shown.await())

        stt.heardMore()
        stt.send(window(2))
        val words = async { stt.finishTurn {} }
        runCurrent()
        assertEquals(2, socket.texts.size)
        socket.listener.heard(transcript(" on my car?", final = true))
        socket.listener.heard(FLUSH_DONE)
        assertEquals("Any codes on my car?", words.await())
    }

    @Test
    fun theLogShowsWhenAPauseIsFlushedAndWhenInkHasAnswered() = runTest {
        val (_, socket) = flushedTurn()
        assertEquals(listOf("stt_flush sent"), logged)
        socket.listener.heard(transcript("The engine light", final = true))
        socket.listener.heard(FLUSH_DONE)
        assertEquals(listOf("stt_flush sent", "stt_flush answered"), logged)
    }

    @Test
    fun aPauseFlushAnsweredAfterTheTurnEndsDoesNotCutTheFinalWordsShort() = runTest {
        val stt = speechToText()
        stt.send(window(1))
        runCurrent()
        val socket = sockets.opened.single()
        socket.listener.opened()

        stt.flushHeard()
        stt.heardMore()
        stt.send(window(2))
        val words = async { stt.finishTurn {} }
        runCurrent()
        socket.listener.heard(transcript("Any codes", final = true))
        socket.listener.heard(FLUSH_DONE)
        assertTrue(words.isActive)
        socket.listener.heard(transcript("?", final = true))
        socket.listener.heard(FLUSH_DONE)
        assertEquals("Any codes?", words.await())
    }

    @Test
    fun aTurnThatEndsInTheQuietAfterAFlushEndsOnTheWordsOfThatFlush() = runTest {
        val (stt, socket) = flushedTurn()
        socket.listener.heard(transcript("Any codes?", final = true))
        socket.listener.heard(FLUSH_DONE)
        repeat(5) { stt.send(window(0)) }
        val steps = mutableListOf<SpeechToTextStep>()

        val words = async { stt.finishTurn { steps += it } }
        runCurrent()

        assertEquals(listOf(InkWire.FINALIZE), socket.texts)
        assertEquals("Any codes?", words.await())
        assertEquals(listOf<SpeechToTextStep>(SpeechToTextStep.Final(10)), steps)
        assertTrue(socket.closed)
    }

    @Test
    fun aTurnThatEndsBeforeItsFlushIsAnsweredWaitsOnlyForThatAnswer() = runTest {
        val (stt, socket) = flushedTurn()
        val words = async { stt.finishTurn {} }
        runCurrent()

        socket.listener.heard(transcript("Any ", final = true))
        socket.listener.heard(transcript("codes?", final = true))
        runCurrent()
        assertTrue(words.isActive)
        socket.listener.heard(FLUSH_DONE)

        assertEquals(listOf(InkWire.FINALIZE), socket.texts)
        assertEquals("Any codes?", words.await())
    }

    @Test
    fun aSilenceLongEnoughForASoftWordAfterTheFlushIsFinalizedToo() = runTest {
        val (stt, socket) = flushedTurn()
        socket.listener.heard(transcript("Is it safe", final = true))
        socket.listener.heard(FLUSH_DONE)
        repeat(InkTurn.WINDOWS_TOO_SHORT_FOR_A_WORD + 1) { stt.send(window(0)) }

        val words = async { stt.finishTurn {} }
        runCurrent()
        socket.listener.heard(transcript(" or not?", final = true))
        socket.listener.heard(FLUSH_DONE)

        assertEquals("Is it safe or not?", words.await())
        assertEquals(2, socket.texts.size)
    }

    @Test
    fun wordsThatComeInAfterTheFlushIsAnsweredAreFinalizedToo() = runTest {
        val (stt, socket) = flushedTurn()
        socket.listener.heard(transcript("Is it safe", final = true))
        socket.listener.heard(FLUSH_DONE)
        socket.listener.heard(transcript(" or", final = false))

        val words = async { stt.finishTurn {} }
        runCurrent()
        socket.listener.heard(transcript(" or not?", final = true))
        socket.listener.heard(FLUSH_DONE)

        assertEquals("Is it safe or not?", words.await())
    }

    @Test
    fun aFlushThatHeardNoWordsIsAskedOnceMoreBeforeTheTurnCountsAsWordless() = runTest {
        val (stt, socket) = flushedTurn()
        val words = async { stt.finishTurn {} }
        runCurrent()
        socket.listener.heard(FLUSH_DONE)
        assertEquals(2, socket.texts.size)
        assertTrue(words.isActive)

        socket.listener.heard(transcript("Yeah.", final = true))
        socket.listener.heard(FLUSH_DONE)

        assertEquals("Yeah.", words.await())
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
        socket.listener.heard(FLUSH_DONE)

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
        first.listener.heard(FLUSH_DONE)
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

    @Test
    fun theWordsOttoExpectsRideAlongAsKeytermsWithSpacesAsPercentTwenty() = runTest {
        val stt = speechToText()
        stt.listenFor { ExpectedWords.of(listOf("P0128", "Golf GTI", "O2 sensor")) }

        stt.send(window(1))
        runCurrent()

        assertEquals(
            "wss://api.cartesia.ai/stt/websocket?model=ink-2&encoding=pcm_s16le&sample_rate=16000&cartesia_version=2026-08-14&access_token=token%2F1%2B" +
                "&keyterm=P0128&keyterm=Golf%20GTI&keyterm=O2%20sensor",
            sockets.opened.single().url,
        )
    }

    @Test
    fun inkTwoGetsTheFirstHundredKeyterms() = runTest {
        val codes = (1..150).map { "P${it.toString().padStart(4, '0')}" }
        val stt = speechToText()
        stt.listenFor { ExpectedWords.of(codes) }

        stt.send(window(1))
        runCurrent()

        assertEquals(codes.take(100), keyterms(sockets.opened.single().url))
    }

    @Test
    fun keytermsStopAtTwelveHundredCharacters() = runTest {
        val terms = (1..30).map { it.toString().padStart(50, 'x') }
        val stt = speechToText()
        stt.listenFor { ExpectedWords.of(terms) }

        stt.send(window(1))
        runCurrent()

        assertEquals(terms.take(24), keyterms(sockets.opened.single().url))
    }

    @Test
    fun aWarmUpIsNotLeftWaitingWhenTheWordsChangeWhileItsSocketOpens() = runTest {
        var codes = emptyList<String>()
        val stt = speechToText()
        stt.listenFor { ExpectedWords.of(codes) }
        val warming = async { stt.warmUp() }
        runCurrent()

        codes = listOf("P0128")
        stt.send(window(1))
        runCurrent()
        sockets.opened.forEach { it.listener.opened() }
        runCurrent()

        assertTrue(warming.isCompleted)
    }

    @Test
    fun aWarmSocketIsKeptWhileTheWordsStayTheSame() = runTest {
        val stt = speechToText()
        stt.listenFor { ExpectedWords.of(listOf("P0128")) }
        finishTheFirstTurn(stt)
        sockets.opened[1].listener.opened()

        stt.send(window(2))
        runCurrent()

        assertEquals(2, sockets.opened.size)
        assertEquals(1, sockets.opened[1].bytes.size)
    }

    @Test
    fun aWarmSocketOpenedBeforeTheWordsChangedIsReplacedWhenTheUserSpeaks() = runTest {
        var codes = emptyList<String>()
        val stt = speechToText()
        stt.listenFor { ExpectedWords.of(codes) }
        finishTheFirstTurn(stt)
        val warm = sockets.opened[1]
        warm.listener.opened()

        codes = listOf("P0128")
        stt.send(window(2))
        runCurrent()

        assertTrue(warm.closed)
        assertEquals(listOf("P0128"), keyterms(sockets.opened.last().url))
        assertEquals(1, sockets.opened.last().bytes.size)
        assertEquals(listOf("stt_warm replaced reason=new_words"), logged)
    }

    private companion object {
        const val FLUSH_DONE = """{"type":"flush_done","request_id":"r"}"""
    }
}
