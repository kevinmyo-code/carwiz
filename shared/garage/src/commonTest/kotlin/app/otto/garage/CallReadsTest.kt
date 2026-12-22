package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.MonitorTests
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CallReadsTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val monitors = (1..5).associate { "060$it" to "460${it}010A0BB800000FA0" }
    private val car = healthyCar + monitors + mapOf(
        "0100" to "410008180000",
        "0105" to "41057B",
        "010C" to "410C1AF8",
        "010D" to "410D32",
        "020200" to "4202000000",
        "0600" to "4600F8000000",
    )
    private val radio = FakeRadio().apply { replies = car }
    private val callUp = MutableStateFlow(false)
    private val within = 8.seconds

    private fun TestScope.watch() = CarWatch(
        backgroundScope,
        radio,
        SavedGarage(GarageStore(MemoryFile(), KeptCopies())),
        SavedHold(MemoryFile()),
        foreground = MutableStateFlow(true),
        appShown = MutableStateFlow(false),
        callUp = callUp,
        now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) },
        time = testScheduler.timeSource,
        newId = { CarId("new") },
        decoder = vinNeverDecodes,
        drives = DriveBook(MemoryDriveFiles()),
    )

    private suspend fun TestScope.connectedWatch(): CarWatch = watch().also { it.scanning.read(obdLink, target = null) }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private fun TestScope.slowMonitors() {
        radio.slowReplies = SlowReplies(backgroundScope, monitors.keys.associateWith { 1.seconds })
    }

    @Test
    fun aCallWithAnAdapterReadsBothOnceInTheBackgroundAndTheToolsAnswerFromThatAtOnce() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(1, sent("020200"))
        assertEquals(1, sent("0600"))
        val asked = testScheduler.currentTime
        assertEquals(CallRead.Done(Reading.Read(FreezeFrame.NoneStored)), watch.reads.freezeFrame(within))
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = false))
        assertEquals(asked, testScheduler.currentTime)
    }

    @Test
    fun forgettingTheCallReadsReadsTheMonitorTestsAgainFromTheAdapterNeverFromTheKeptResult() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = false))
        watch.forgetCallReads()
        assertEquals(CallRead.InProgress, watch.reads.monitorTests(Duration.ZERO, fresh = false))
        testScheduler.advanceTimeBy(1.minutes)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = false))
        assertEquals(2, sent("0600"))
    }

    @Test
    fun aFreshAskReadsTheMonitorTestsAgainButNotTheFreezeFrame() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = true))
        assertEquals(2, sent("0600"))
        assertEquals(1, sent("020200"))
    }

    @Test
    fun aFreshAskThatGaveUpIsPickedUpByTheNextOneInsteadOfReadTwice() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(CallRead.InProgress, watch.reads.monitorTests(Duration.ZERO, fresh = true))
        testScheduler.advanceTimeBy(2.seconds)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = true))
        assertEquals(2, sent("0600"))
        testScheduler.advanceTimeBy(1.minutes)
        assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = true))
        assertEquals(3, sent("0600"))
    }

    @Test
    fun aFreshAskReadsAgainWhenTheLastReadJustFailed() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        radio.links.single().replies = car + ("0600" to "NO DATA")
        assertEquals(CallRead.Done(Reading.NotRead.NoData), watch.reads.monitorTests(within, fresh = true))
        radio.links.single().replies = car
        assertIs<Reading.Read<MonitorTests>>(assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = true)).reading)
    }

    @Test
    fun aFreshAskWithNoCallUpAnswersNoAdapterAndReadsNothing() = runTest {
        connectedWatch().let { watch ->
            assertEquals(CallRead.NoAdapter, watch.reads.monitorTests(within, fresh = true))
        }
        assertEquals(0, sent("0600"))
    }

    @Test
    fun forgettingTheCallReadsDropsTheLiveSamplesKept() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(10.seconds)
        assertTrue(watch.live.value.samples.isNotEmpty())
        watch.forgetCallReads()
        assertTrue(watch.live.value.samples.isEmpty(), "${watch.live.value.samples}")
    }

    @Test
    fun nothingIsReadWithoutACall() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(0, sent("020200"))
        assertEquals(0, sent("0600"))
    }

    @Test
    fun withNoAdapterTheToolsSaySoAtOnce() = runTest {
        val watch = watch()
        callUp.value = true
        runCurrent()
        assertEquals(CallRead.NoAdapter, watch.reads.freezeFrame(within))
        assertEquals(CallRead.NoAdapter, watch.reads.monitorTests(within, fresh = false))
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun aToolCalledWhileItsReadRunsWaitsForTheRead() = runTest {
        slowMonitors()
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(500.milliseconds)
        val tests = watch.reads.monitorTests(within, fresh = false)
        val results = assertIs<MonitorTests.Results>(assertIs<Reading.Read<MonitorTests>>(assertIs<CallRead.Done<MonitorTests>>(tests).reading).value)
        assertEquals(5, results.results.size)
        assertTrue(testScheduler.currentTime >= 5_000, "answered at ${testScheduler.currentTime} ms")
    }

    @Test
    fun aToolForTheSecondReadCalledStraightAfterCallStartWaitsInsteadOfSayingNoAdapter() = runTest {
        radio.slowReplies = SlowReplies(backgroundScope, mapOf("020200" to 3.seconds))
        val watch = connectedWatch()
        callUp.value = true
        runCurrent()
        val tests = assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = false))
        assertIs<Reading.Read<MonitorTests>>(tests.reading)
        assertTrue(testScheduler.currentTime >= 3_000, "answered at ${testScheduler.currentTime} ms")
    }

    @Test
    fun afterAReconnectBothMissingReadsAreInProgressAgain() = runTest {
        radio.slowReplies = SlowReplies(backgroundScope, mapOf("020200" to 3.seconds))
        val watch = connectedWatch()
        radio.links.single().dropsOn = "020200"
        callUp.value = true
        while (radio.links.size < 2 || watch.state.value != LinkState.Connected(obdLink)) testScheduler.advanceTimeBy(100.milliseconds)
        runCurrent()
        val tests = assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = false))
        assertIs<Reading.Read<MonitorTests>>(tests.reading)
    }

    @Test
    fun aReadStillRunningAtTheLimitIsInProgress() = runTest {
        slowMonitors()
        val watch = connectedWatch()
        callUp.value = true
        runCurrent()
        val asked = testScheduler.currentTime
        assertEquals(CallRead.InProgress, watch.reads.monitorTests(2.seconds, fresh = false))
        assertEquals(2_000, testScheduler.currentTime - asked)
    }

    @Test
    fun theLiveSamplerKeepsSamplingWhileTheReadsRun() = runTest {
        slowMonitors()
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(5.seconds)
        assertEquals(CallRead.InProgress, watch.reads.monitorTests(0.seconds, fresh = false))
        assertTrue(watch.live.value.samples[LivePid.EngineSpeed].orEmpty().size >= 2, "${watch.live.value.samples[LivePid.EngineSpeed]}")
    }

    @Test
    fun aFailedReadIsAskedAgainEveryTenSeconds() = runTest {
        radio.replies = car + ("020200" to "NO DATA")
        val watch = connectedWatch()
        callUp.value = true
        runCurrent()
        assertEquals(CallRead.Done(Reading.NotRead.NoData), watch.reads.freezeFrame(within))
        radio.links.single().replies = car
        testScheduler.advanceTimeBy(10.seconds + 100.milliseconds)
        assertEquals(CallRead.Done(Reading.Read(FreezeFrame.NoneStored)), watch.reads.freezeFrame(within))
        assertEquals(1, sent("0600"))
    }

    @Test
    fun eachCallReadsAgainAndHangingUpForgetsTheResults() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(900.milliseconds)
        callUp.value = false
        runCurrent()
        assertEquals(CallRead.NoAdapter, watch.reads.freezeFrame(0.seconds))
        callUp.value = true
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(2, sent("020200"))
    }

    @Test
    fun aLinkDropKeepsWhatWasReadAndReadsTheRestAfterTheReconnect() = runTest {
        val watch = connectedWatch()
        radio.links.single().dropsOn = "0600"
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(2, radio.links.size)
        assertEquals(1, sent("020200"))
        val tests = assertIs<CallRead.Done<MonitorTests>>(watch.reads.monitorTests(within, fresh = false))
        assertIs<MonitorTests.Results>(assertIs<Reading.Read<MonitorTests>>(tests.reading).value)
    }
}
