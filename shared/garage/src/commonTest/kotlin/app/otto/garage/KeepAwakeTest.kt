package app.otto.garage

import app.otto.obd.AdapterStart
import app.otto.obd.DebugLog
import app.otto.obd.ReadyAdapter
import app.otto.obd.openAdapter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class KeepAwakeTest {
    private val offScreen = MutableStateFlow(true)
    private val adapter = MutableStateFlow<ReadyAdapter?>(null)
    private val lines = mutableListOf<String>()

    private fun TestScope.keptAwake(pulses: Boolean = true): KeepAwake {
        val keepAwake = KeepAwake(testScheduler.timeSource, offScreen, pulses, DebugLog { _, line -> lines += line })
        backgroundScope.launch { keepAwake.run(adapter) }
        runCurrent()
        return keepAwake
    }

    private fun TestScope.connect(link: FakeElmLink = FakeElmLink()): FakeElmLink {
        backgroundScope.launch {
            link.openAdapter { start ->
                adapter.value = assertIs<AdapterStart.Open>(start).adapter
                awaitCancellation()
            }
        }
        testScheduler.advanceTimeBy(1)
        link.sent.clear()
        return link
    }

    private fun TestScope.sentWithin(link: FakeElmLink, seconds: Int): List<String> {
        link.sent.clear()
        testScheduler.advanceTimeBy(seconds.seconds)
        return link.sent.toList()
    }

    @Test
    fun offScreenTheAdapterIsAskedForItsNameEveryFiveSecondsAndTheCarForNothing() = runTest {
        val keepAwake = keptAwake()
        val link = connect()
        assertEquals(List(12) { "ATI" }, sentWithin(link, seconds = 60))
        assertEquals(true, keepAwake.awake.value)
    }

    @Test
    fun onScreenNothingIsSentAndLeavingTheScreenAsksAtOnce() = runTest {
        offScreen.value = false
        val keepAwake = keptAwake()
        val link = connect()
        assertEquals(emptyList(), sentWithin(link, seconds = 60))
        assertEquals(false, keepAwake.awake.value)
        offScreen.value = true
        runCurrent()
        assertEquals(listOf("ATI"), link.sent)
        offScreen.value = false
        runCurrent()
        assertEquals(emptyList(), sentWithin(link, seconds = 60))
        assertEquals(false, keepAwake.awake.value)
    }

    @Test
    fun aCarThatNeverAnswersIsWaitedForFifteenMinutes() = runTest {
        val keepAwake = keptAwake()
        val link = connect()
        testScheduler.advanceTimeBy(14.minutes + 50.seconds)
        assertEquals(true, keepAwake.awake.value)
        testScheduler.advanceTimeBy(20.seconds)
        assertEquals(false, keepAwake.awake.value)
        assertEquals(emptyList(), sentWithin(link, seconds = 600))
    }

    @Test
    fun aPhoneThatNeedsNoPulseWaitsJustAsLongAndSendsNothing() = runTest {
        val keepAwake = keptAwake(pulses = false)
        val link = connect()
        assertEquals(emptyList(), sentWithin(link, seconds = 14 * 60))
        assertEquals(true, keepAwake.awake.value)
        testScheduler.advanceTimeBy(70.seconds)
        assertEquals(false, keepAwake.awake.value)
    }

    @Test
    fun eachAnswerFromTheCarKeepsThePulseForFifteenMoreMinutes() = runTest {
        val keepAwake = keptAwake()
        val link = connect()
        repeat(24) {
            testScheduler.advanceTimeBy(5.minutes)
            assertEquals(true, keepAwake.awake.value)
            keepAwake.carAnswered()
        }
        testScheduler.advanceTimeBy(14.minutes)
        assertEquals(true, keepAwake.awake.value)
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(false, keepAwake.awake.value)
        keepAwake.carAnswered()
        assertEquals(2, sentWithin(link, seconds = 10).size)
    }

    @Test
    fun aClosedLinkEndsThePulseAndTheNextConnectionStartsIt() = runTest {
        val keepAwake = keptAwake()
        val dropped = connect()
        dropped.drop()
        testScheduler.advanceTimeBy(20.seconds)
        assertEquals(false, keepAwake.awake.value)
        assertTrue(lines.any { it == "keep-awake ended: the link closed" }, lines.joinToString("\n"))
        adapter.value = null
        val next = connect()
        assertEquals(2, sentWithin(next, seconds = 10).size)
    }

    @Test
    fun anAdapterThatStopsAnsweringIsStillAsked() = runTest {
        keptAwake()
        val link = connect(FakeElmLink(slowReplies = SlowReplies(backgroundScope, mapOf("ATI" to 3.seconds))))
        assertTrue(sentWithin(link, seconds = 60).size in 6..12)
    }
}
