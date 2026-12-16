package app.otto.gemini

import app.otto.voice.AudioWindow
import app.otto.voice.DailyLimitReached
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalCoroutinesApi::class)
class WarmLiveSocketTest {
    private val sockets = FakeLiveSockets()
    private val lines = mutableListOf<String>()
    private val test = TestScope()
    private val speechToText = GeminiSpeechToText(sockets, test.backgroundScope, test.testScheduler.timeSource) { lines += it }

    @Test
    fun theFirstTurnWaitsForTheSetupOfTheSocketItsAudioOpened() = test.runTest {
        speechToText.send(window())
        advanceTimeBy(400.milliseconds)
        sockets.opened.single().hear("setup-complete")
        assertEquals(listOf("stt_turn socket=fresh set_up_wait_ms=400"), lines)
    }

    @Test
    fun theNextTurnRidesTheSocketOpenedWhenTheLastTurnEndedWithNoSetupWait() = test.runTest {
        answerATurn()
        val warm = sockets.opened.last()
        assertEquals(listOf("setup"), warm.sent.map(::kind))
        warm.hear("setup-complete")
        advanceTimeBy(5.seconds)
        repeat(AUDIO_MESSAGE_WINDOWS) { speechToText.send(window()) }
        assertEquals(2, sockets.opened.size)
        assertEquals(listOf("setup", "activityStart", "audio"), warm.sent.map(::kind))
        assertEquals("stt_turn socket=warm set_up_wait_ms=0", lines.last())
    }

    @Test
    fun aWarmSocketThatClosedBeforeTheTurnGivesWayToAFreshOneAndTheTurnStillAnswers() = test.runTest {
        answerATurn()
        val warm = sockets.opened.last()
        warm.hear("setup-complete")
        warm.drop(IDLE_CLOSE)
        speechToText.send(window())
        assertEquals(3, sockets.opened.size)
        val fresh = sockets.opened.last()
        fresh.hear("setup-complete")
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        fresh.hear("final-and-complete")
        assertEquals("Is it safe to drive?", words.await())
        assertTrue("stt_warm replaced reason=closed" in lines, lines.toString())
        assertEquals("stt_turn socket=fresh set_up_wait_ms=0", lines.last { it.startsWith("stt_turn") })
    }

    @Test
    fun hangingUpClosesTheUnusedWarmSocketAndOpensNoOther() = test.runTest {
        answerATurn()
        val warm = sockets.opened.last()
        warm.hear("setup-complete")
        speechToText.close()
        assertTrue(warm.closed)
        advanceTimeBy(10.minutes)
        assertEquals(2, sockets.opened.size)
    }

    @Test
    fun aResumedPauseWaitsForTheFirstPartsWordsBeforeItWarmsASocketSoNoMoreThanTwoAreOpen() = test.runTest {
        speechToText.send(window())
        val first = sockets.opened.single()
        first.hear("setup-complete")
        val firstPart = async { speechToText.finishTurn {} }
        runCurrent()
        speechToText.send(window())
        val second = sockets.opened.last()
        second.hear("setup-complete")
        val secondPart = async { speechToText.finishTurn {} }
        runCurrent()
        assertEquals(2, sockets.opened.size)
        first.hear("final-and-complete")
        firstPart.await()
        assertEquals(3, sockets.opened.size)
        second.hear("turn-complete")
        secondPart.await()
        assertEquals(2, sockets.mostOpenAtOnce)
    }

    @Test
    fun anUnusedWarmSocketIsReplacedBeforeGeminisIdleLimitAndAgainAfterThat() = test.runTest {
        val warming = async { speechToText.warmUp() }
        runCurrent()
        val first = sockets.opened.single()
        first.hear("setup-complete")
        warming.await()
        advanceTimeBy(LiveTranscribeWire.WARM_FOR - 1.milliseconds)
        assertFalse(first.closed)
        advanceTimeBy(2.milliseconds)
        assertTrue(first.closed)
        val second = sockets.opened.last()
        assertFalse(second.closed)
        assertEquals(listOf("setup"), second.sent.map(::kind))
        second.hear("setup-complete")
        advanceTimeBy(LiveTranscribeWire.WARM_FOR + 1.milliseconds)
        assertEquals(3, sockets.opened.size)
        assertEquals(2, lines.count { it == "stt_warm replaced reason=idle" })
    }

    @Test
    fun aWarmSocketThatFailsToOpenIsRetriedLessOftenEachTimeWhileAGoodOneKeepsTheUsualWait() = test.runTest {
        answerATurn()
        sockets.opened.last().hear("error-permission")
        advanceTimeBy(LiveTranscribeWire.WARM_FOR + 1.milliseconds)
        assertEquals(3, sockets.opened.size)
        sockets.opened.last().drop(NO_NETWORK)
        advanceTimeBy(LiveTranscribeWire.WARM_FOR * 2 - 2.milliseconds)
        assertEquals(3, sockets.opened.size)
        advanceTimeBy(2.milliseconds)
        assertEquals(4, sockets.opened.size)
        sockets.opened.last().hear("setup-complete")
        advanceTimeBy(LiveTranscribeWire.WARM_FOR + 1.milliseconds)
        assertEquals(5, sockets.opened.size)
        sockets.opened.last().hear("setup-complete")
        advanceTimeBy(LiveTranscribeWire.WARM_FOR + 1.milliseconds)
        assertEquals(6, sockets.opened.size)
        assertEquals(
            listOf("failed", "failed", "idle", "idle"),
            lines.filter { it.startsWith("stt_warm replaced") }.map { it.substringAfter("reason=") },
        )
    }

    @Test
    fun aWarmSocketLeftIdleWhileTheLastTurnAwaitsItsWordsIsStillReplacedOnceThoseWordsArrive() = test.runTest {
        speechToText.send(window())
        val carrying = sockets.opened.single()
        carrying.hear("setup-complete")
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        val warm = sockets.opened.last()
        warm.hear("setup-complete")
        advanceTimeBy(LiveTranscribeWire.WARM_FOR + 1.milliseconds)
        assertFalse(warm.closed)
        carrying.hear("final-and-complete")
        words.await()
        advanceTimeBy(LiveTranscribeWire.WARM_FOR + 1.milliseconds)
        assertTrue(warm.closed)
        assertEquals(1, lines.count { it == "stt_warm replaced reason=idle" })
    }

    @Test
    fun aSocketThatCarriesATurnIsNeverReplacedForIdling() = test.runTest {
        val warming = async { speechToText.warmUp() }
        runCurrent()
        sockets.opened.single().hear("setup-complete")
        warming.await()
        speechToText.send(window())
        advanceTimeBy(10.minutes)
        assertEquals(1, sockets.opened.size)
        assertFalse(sockets.opened.single().closed)
    }

    @Test
    fun aWarmUpRefusedAtTheDailyLimitFailsAsTheLimitReached() = test.runTest {
        val warming = async { runCatching { speechToText.warmUp() } }
        runCurrent()
        sockets.opened.single().refuse(DailyLimitReached())
        assertIs<DailyLimitReached>(warming.await().exceptionOrNull())
    }

    @Test
    fun aWarmUpWhoseSocketWasAlreadyRefusedAtTheDailyLimitFailsAsTheLimitReached() = test.runTest {
        speechToText.send(window())
        sockets.opened.single().refuse(DailyLimitReached())
        assertFailsWith<DailyLimitReached> { speechToText.warmUp() }
    }

    @Test
    fun aTurnAfterTheReplacedWarmSocketIsRefusedAtTheDailyLimitFailsAsTheLimitReached() = test.runTest {
        answerATurn()
        sockets.opened.last().hear("setup-complete")
        advanceTimeBy(LiveTranscribeWire.WARM_FOR + 1.milliseconds)
        sockets.opened.last().refuse(DailyLimitReached())
        speechToText.send(window())
        sockets.opened.last().refuse(DailyLimitReached())
        assertFailsWith<DailyLimitReached> { speechToText.finishTurn {} }
    }

    @Test
    fun aTurnEndedBeforeAnyAudioReachedAFreshSocketFailsAsTheLimitReachedNotAsNoWords() = test.runTest {
        answerATurn()
        sockets.opened.last().refuse(DailyLimitReached())
        assertFailsWith<DailyLimitReached> { speechToText.finishTurn {} }
    }

    private suspend fun TestScope.answerATurn() {
        speechToText.send(window())
        val socket = sockets.opened.last()
        socket.hear("setup-complete")
        val words = async { speechToText.finishTurn {} }
        runCurrent()
        socket.hear("final-and-complete")
        words.await()
    }

    private fun window() = AudioWindow(ShortArray(AudioWindow.SAMPLES) { 3 }, TimeSource.Monotonic.markNow())

    private fun kind(message: JsonObject): String {
        val realtime = message["realtimeInput"]?.jsonObject ?: return message.keys.single()
        return realtime.keys.single()
    }

    private companion object {
        const val IDLE_CLOSE = 1008
        const val NO_NETWORK = 1006
        const val AUDIO_MESSAGE_WINDOWS = 4
    }
}
