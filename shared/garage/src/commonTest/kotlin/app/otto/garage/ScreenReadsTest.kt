package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.LivePid
import app.otto.obd.MonitorTests
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenReadsTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio().apply {
        replies = healthyCar + mapOf("0100" to "410008180000", "0105" to "41057B", "010C" to "410C1AF8", "010D" to "410D32", "020200" to "4202000000", "0600" to "460000000000")
    }
    private val callUp = MutableStateFlow(false)
    private val live = setOf(ScreenRead.LiveValues)
    private val tests = setOf(ScreenRead.MonitorTests)

    private suspend fun TestScope.connected(): CarWatch =
        carWatch(radio, SavedGarage(GarageStore(MemoryFile(), KeptCopies())), callUp).also { it.scanning.read(obdLink, target = null) }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private fun CarWatch.isSampling() = live.value.status is LiveStatus.Sampling

    private fun TestScope.open(watch: CarWatch, reads: Set<ScreenRead>) = backgroundScope.launch { watch.readFor(reads) }.also { advanceTimeBy(2.seconds) }

    @Test
    fun aScreenReadsOnlyWhatItAskedForAndStopsWhenItCloses() = runTest {
        val watch = connected()
        val page = open(watch, tests)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.testsNow.value)
        assertEquals(CallLive.Off, watch.live.value)
        page.cancelAndJoin()
        runCurrent()
        assertEquals(CallRead.NoAdapter, watch.reads.testsNow.value)
        advanceTimeBy(1.minutes)
        assertEquals(1, sent("0600"))
        assertEquals(0, sent("010C"))
    }

    @Test
    fun thePageThatOpensBeforeTheLastOneClosesKeepsTheReadsRunning() = runTest {
        val watch = connected()
        val first = open(watch, live + tests)
        val second = open(watch, live)
        val before = watch.live.value.samples.getValue(LivePid.EngineSpeed).first()
        first.cancelAndJoin()
        advanceTimeBy(2.seconds)
        assertEquals(before, watch.live.value.samples.getValue(LivePid.EngineSpeed).first())
        assertEquals(CallRead.NoAdapter, watch.reads.testsNow.value)
        second.cancelAndJoin()
        runCurrent()
        assertEquals(CallLive.Off, watch.live.value)
    }

    @Test
    fun theLivePageAndACheckPageShareTheSamplesUntilBothClose() = runTest {
        val watch = connected()
        watch.showLive(true)
        watch.showLive(true)
        val page = open(watch, live)
        watch.showLive(false)
        advanceTimeBy(2.seconds)
        assertEquals(true, watch.isSampling())
        page.cancelAndJoin()
        runCurrent()
        assertEquals(CallLive.Off, watch.live.value)
        watch.showLive(true)
        advanceTimeBy(2.seconds)
        assertEquals(true, watch.isSampling())
    }

    @Test
    fun aCallThatStartsOverAnOpenPageReadsTheCarAfreshAndThePageDoesNotStopIt() = runTest {
        val watch = connected()
        val page = open(watch, tests)
        advanceTimeBy(5.minutes)
        callUp.value = true
        advanceTimeBy(2.seconds)
        assertEquals(2, sent("0600"))
        page.cancelAndJoin()
        val another = open(watch, tests)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within = 0.milliseconds, fresh = false))
        assertEquals(2, sent("0600"))
        callUp.value = false
        advanceTimeBy(2.seconds)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.testsNow.value)
        assertEquals(3, sent("0600"))
        another.cancelAndJoin()
    }
}
