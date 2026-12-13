package app.otto.gemini

import app.otto.voice.AudioWindow
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalCoroutinesApi::class)
class GeminiSpeechToTextTest {
    private val sockets = FakeLiveSockets()
    private val test = TestScope()
    private val speechToText = GeminiSpeechToText(sockets, test.backgroundScope, test.testScheduler.timeSource) {}

    @Test
    fun theFirstAudioOfATurnOpensASocketThatSendsTheSetupFirst() {
        speechToText.send(window(1))
        assertEquals(1, sockets.opened.size)
        assertEquals(listOf("setup"), socket().sent.map { it.keys.single() })
    }

    @Test
    fun audioWaitsForTheSetupThenFollowsTheActivityStartIn100MsMessages() {
        repeat(4) { speechToText.send(window(it.toShort())) }
        socket().hear("setup-complete")
        assertEquals(listOf("setup", "activityStart", "audio"), socket().sent.map(::kind))
        assertEquals(LiveTranscribeWire.SEND_BYTES, audioBytes(socket().sent[2]).size)
        repeat(3) { speechToText.send(window(9)) }
        assertEquals(listOf("setup", "activityStart", "audio", "audio"), socket().sent.map(::kind))
    }

    @Test
    fun windowsGoOutAsLittleEndianSamplesInTheOrderHeard() {
        socketReady()
        repeat(4) { speechToText.send(window((0x0102 + it).toShort())) }
        val bytes = audioBytes(socket().sent[2])
        assertContentEquals(byteArrayOf(2, 1, 2, 1), bytes.copyOfRange(WINDOW_BYTES, WINDOW_BYTES + 4))
        assertContentEquals(byteArrayOf(3, 1), bytes.copyOfRange(2 * WINDOW_BYTES, 2 * WINDOW_BYTES + 2))
    }

    @Test
    fun theWordsSoFarShowWhileTheUserTalks() = runTest {
        val seen = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { speechToText.heardSoFar.collect { seen += it } }
        socketReady()
        listOf("interim", "final-first", "interim-after-final").forEach(socket()::hear)
        assertEquals(listOf("What does", "What does P0301", "What does P0301 mean"), seen)
    }

    @Test
    fun finishingATurnSendsTheRestOfTheAudioThenTheEndAndReturnsTheFinalWords() = runTest {
        socketReady()
        speechToText.send(window(5))
        socket().hear("final-first")
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        assertEquals(listOf("setup", "activityStart", "audio", "activityEnd"), socket().sent.map(::kind))
        socket().hear("final-last")
        socket().hear("turn-complete")
        assertEquals("What does P0301 mean?", words.await())
        assertTrue(socket().closed)
    }

    @Test
    fun noWordsAfterTheTurnEndsShowAsPartials() = runTest {
        val seen = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { speechToText.heardSoFar.collect { seen += it } }
        socketReady()
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        socket().hear("final-and-complete")
        assertEquals("Is it safe to drive?", words.await())
        assertEquals(emptyList<String>(), seen)
    }

    @Test
    fun aTurnThatEndsBeforeTheSetupSendsItsAudioAndEndOnceSetUp() = runTest {
        speechToText.send(window(1))
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        assertEquals(listOf("setup"), socket().sent.map(::kind))
        socket().hear("setup-complete")
        assertEquals(listOf("setup", "activityStart", "audio", "activityEnd"), socket().sent.map(::kind))
        socket().hear("final-and-complete")
        assertEquals("Is it safe to drive?", words.await())
    }

    @Test
    fun aSilentTurnCompletesWithNoWords() = runTest {
        socketReady()
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        socket().hear("turn-complete")
        assertEquals("", words.await())
    }

    @Test
    fun eachTurnGetsItsOwnSocket() = runTest {
        socketReady()
        val first = async { speechToText.finishTurn {} }
        runCurrent()
        socket().hear("final-and-complete")
        first.await()
        speechToText.send(window(1))
        assertTrue(sockets.opened.first().closed)
        assertEquals(2, sockets.opened.size)
    }

    @Test
    fun closingAtHangUpClosesTheOpenTurnsSocket() {
        socketReady()
        speechToText.close()
        assertTrue(socket().closed)
    }

    @Test
    fun closingWithNoOpenTurnOpensNoSocket() {
        speechToText.close()
        assertEquals(0, sockets.opened.size)
    }

    @Test
    fun aSocketThatDropsMidTurnFailsTheTurnInsteadOfReturningHalfOfIt() = runTest {
        socketReady()
        socket().hear("final-first")
        socket().drop(1006)
        speechToText.send(window(1))
        socket().hear("final-and-complete")
        assertEquals(1, sockets.opened.size)
        val failed = assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
        assertEquals("speech to text refused: no_answer", failed.message)
    }

    @Test
    fun aRefusedKeyOpensOneSocketATurnNotOneAWindow() = runTest {
        speechToText.send(window(1))
        socket().hear("error-permission")
        repeat(20) { speechToText.send(window(1)) }
        assertEquals(1, sockets.opened.size)
        assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
        speechToText.send(window(1))
        assertEquals(2, sockets.opened.size)
    }

    @Test
    fun aRefusedSocketFailsTheTurnLoudly() = runTest {
        speechToText.send(window(1))
        socket().hear("error-permission")
        val failed = assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
        assertEquals("speech to text refused: server_error_auth", failed.message)
        assertTrue(socket().closed)
    }

    @Test
    fun warmingUpWaitsForTheSetupAndFailsWhenTheSocketIsRefused() = runTest {
        val warming = async { runCatching { speechToText.warmUp() } }
        runCurrent()
        assertFalse(warming.isCompleted)
        socket().drop(403)
        assertIs<GeminiFailed>(warming.await().exceptionOrNull())
    }

    @Test
    fun aWarmUpRetryKeepsTheBrokenTurnThatHoldsTheUsersWordsSoTheTurnFails() = runTest {
        socketReady()
        speechToText.send(window(1))
        socket().drop(1006)
        speechToText.warmUp()
        assertEquals(1, sockets.opened.size)
        assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
    }

    @Test
    fun waitingForTheSetupEndsWithItAndACancelledWaitLeavesTheSocketOpen() = runTest {
        speechToText.send(window(1))
        val cancelled = async { speechToText.awaitSetUp() }
        runCurrent()
        cancelled.cancel()
        runCurrent()
        assertFalse(socket().closed)
        val waiting = async { speechToText.awaitSetUp() }
        runCurrent()
        assertFalse(waiting.isCompleted)
        socket().hear("setup-complete")
        waiting.await()
    }

    @Test
    fun aRefusedSetupLeavesItsFailureToTheEndOfTheTurn() = runTest {
        speechToText.send(window(1))
        socket().drop(403)
        speechToText.awaitSetUp()
        assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
    }

    @Test
    fun aWarmUpAfterAFailedTurnOpensAFreshSocket() = runTest {
        speechToText.send(window(1))
        socket().drop(403)
        assertFailsWith<GeminiFailed> { speechToText.finishTurn {} }
        val again = async { speechToText.warmUp() }
        runCurrent()
        assertEquals(2, sockets.opened.size)
        sockets.opened.last().hear("setup-complete")
        again.await()
    }

    private fun socket() = sockets.opened.first()

    private fun socketReady() {
        speechToText.send(window(0))
        socket().hear("setup-complete")
    }

    private fun window(sample: Short) = AudioWindow(ShortArray(AudioWindow.SAMPLES) { sample }, TimeSource.Monotonic.markNow())

    private fun kind(message: JsonObject): String {
        val realtime = message["realtimeInput"]?.jsonObject ?: return message.keys.single()
        return realtime.keys.single()
    }

    private fun audioBytes(message: JsonObject): ByteArray {
        val data = message.getValue("realtimeInput").jsonObject.getValue("audio").jsonObject.getValue("data").jsonPrimitive.content
        return Base64.getDecoder().decode(data)
    }

    private companion object {
        const val WINDOW_BYTES = AudioWindow.SAMPLES * 2
    }
}
