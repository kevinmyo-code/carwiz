package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LiveRecordingTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val liveCar = healthyCar + mapOf(
        "0100" to "410008180000",
        "0105" to "41057B",
        "010C" to "410C1AF8",
        "010D" to "410D32",
    )
    private val supported = setOf(LivePid.CoolantTemperature, LivePid.EngineSpeed, LivePid.VehicleSpeed)
    private val radio = FakeRadio().apply { replies = liveCar }
    private val callUp = MutableStateFlow(false)
    private var wallClockChange = Duration.ZERO

    private fun TestScope.watch() = CarWatch(
        backgroundScope,
        radio,
        SavedGarage(GarageStore(MemoryFile(), KeptCopies())),
        SavedHold(MemoryFile()),
        foreground = MutableStateFlow(true),
        appShown = MutableStateFlow(false),
        callUp = callUp,
        now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) + wallClockChange },
        time = testScheduler.timeSource,
        newId = { CarId("new") },
        decoder = vinNeverDecodes,
        drives = DriveBook(MemoryDriveFiles()),
    )

    private suspend fun TestScope.connectedWatch(): CarWatch {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        return watch
    }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private fun CarWatch.samplesOf(pid: LivePid) = live.value.samples[pid].orEmpty()

    @Test
    fun nothingIsSampledWithoutACall() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        assertEquals(CallLive.Off, watch.live.value)
        assertEquals(0, sent("010C"))
    }

    @Test
    fun aCallSamplesEachSupportedValueAboutOnceASecond() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(10.seconds + 500.milliseconds)
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
        val speeds = watch.samplesOf(LivePid.EngineSpeed)
        assertEquals(11, speeds.size)
        assertTrue(speeds.all { it.reading == Reading.Read(1726.0) })
        assertEquals((0..10).map { it.seconds }, speeds.map { it.at - speeds.first().at })
        assertEquals(supported, watch.live.value.samples.keys)
        assertEquals(0, sent("0110"))
    }

    @Test
    fun theCallKeepsHowLongTheLastSweepTook() = runTest {
        radio.slowReplies = SlowReplies(backgroundScope, mapOf("010C" to 2.seconds))
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(5.seconds)
        assertEquals(2.seconds, watch.live.value.sweepTook)
    }

    @Test
    fun aWallClockChangeMidCallKeepsTheCadenceAndTheAgesOfTheSamples() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(5.seconds + 500.milliseconds)
        wallClockChange = 1.hours
        testScheduler.advanceTimeBy(5.seconds)
        val speeds = watch.samplesOf(LivePid.EngineSpeed)
        assertEquals((0..10).map { it.seconds }, speeds.map { it.at - speeds.first().at })
    }

    @Test
    fun theWindowKeepsOnlyTheLastFiveMinutesAndScansStillRun() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(12.minutes)
        val speeds = watch.samplesOf(LivePid.VehicleSpeed)
        val newest = speeds.last().at
        assertTrue(speeds.first().at >= newest - 5.minutes)
        assertEquals(301, speeds.size)
        assertEquals(1 + 2, sent("0A"))
    }

    @Test
    fun aValueTheCarStopsAnsweringIsKeptAsAFailedRead() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.seconds + 500.milliseconds)
        radio.links.last().replies = liveCar + ("010C" to "NO DATA")
        testScheduler.advanceTimeBy(1.seconds)
        val speeds = watch.samplesOf(LivePid.EngineSpeed).map { it.reading }
        assertEquals(listOf(Reading.Read(1726.0), Reading.Read(1726.0), Reading.NotRead.NoData), speeds)
    }

    @Test
    fun aSweepThatReadsNothingSaysThatTheCarIsSilentAndWhy() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.seconds + 500.milliseconds)
        radio.links.last().replies = liveCar + mapOf("0105" to "CAN ERROR", "010C" to "CAN ERROR", "010D" to "CAN ERROR")
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(LiveStatus.CarSilent(Reading.NotRead.AdapterError("CAN ERROR")), watch.live.value.status)
        radio.links.last().replies = liveCar
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
    }

    @Test
    fun anOpenLiveScreenDropsAValueThatTheAdapterStopsReading() = runTest {
        val watch = connectedWatch()
        var newest: String? = null
        backgroundScope.launch {
            watch.liveBoard(Units.Metric).collect { board -> newest = board.values.firstOrNull { it.pid == LivePid.EngineSpeed }?.newest }
        }
        watch.showLive(true)
        testScheduler.advanceTimeBy(10.seconds)
        assertEquals("1,726", newest)
        radio.links.last().silent = true
        testScheduler.advanceTimeBy(7.seconds)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertNull(newest)
    }

    @Test
    fun theLiveScreenSaysWhenItReadsAnotherCarThanThePickedOne() = runTest {
        val garage = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
        garage.update { it.add(CarId("civic"), "Civic", civicVin).add(CarId("corolla"), "Corolla", corollaVin) }
        radio.replies = liveCar + vinReply(civicVin)
        val watch = carWatch(radio, garage)
        watch.scanning.read(obdLink, target = null)
        var status: BoardStatus? = null
        backgroundScope.launch { watch.liveBoard(Units.Metric).collect { status = it.status } }
        watch.showLive(true)
        testScheduler.advanceTimeBy(5.seconds)
        assertEquals(BoardStatus.Reading(3), status)
        garage.update { it.select(CarId("corolla")) }
        runCurrent()
        assertEquals(BoardStatus.Reading(3, AdapterPlace.GarageCar(garage.load().car(CarId("civic"))!!)), status)
    }

    @Test
    fun hangingUpStopsSamplingAndTheNextCallStartsAnEmptyWindow() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(5.seconds + 500.milliseconds)
        callUp.value = false
        runCurrent()
        assertEquals(CallLive.Off, watch.live.value)
        val readsAtHangUp = sent("010C")
        testScheduler.advanceTimeBy(30.seconds)
        assertEquals(readsAtHangUp, sent("010C"))
        callUp.value = true
        testScheduler.advanceTimeBy(500.milliseconds)
        assertEquals(1, watch.samplesOf(LivePid.EngineSpeed).size)
    }

    @Test
    fun theLiveScreenSamplesWithNoCallAndStopsWhenItCloses() = runTest {
        val watch = connectedWatch()
        watch.showLive(true)
        testScheduler.advanceTimeBy(3.seconds + 500.milliseconds)
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
        assertEquals(4, watch.samplesOf(LivePid.EngineSpeed).size)
        watch.showLive(false)
        runCurrent()
        assertEquals(CallLive.Off, watch.live.value)
        val readsAtClose = sent("010C")
        testScheduler.advanceTimeBy(30.seconds)
        assertEquals(readsAtClose, sent("010C"))
    }

    @Test
    fun aCallThatStartsAndEndsWhileTheLiveScreenIsOpenKeepsOneWindowRunning() = runTest {
        val watch = connectedWatch()
        watch.showLive(true)
        testScheduler.advanceTimeBy(2.seconds + 500.milliseconds)
        callUp.value = true
        testScheduler.advanceTimeBy(2.seconds)
        callUp.value = false
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
        assertEquals(7, watch.samplesOf(LivePid.EngineSpeed).size)
    }

    @Test
    fun closingTheLiveScreenDuringACallKeepsTheCallSampling() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        watch.showLive(true)
        testScheduler.advanceTimeBy(1.seconds + 500.milliseconds)
        watch.showLive(false)
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(4, watch.samplesOf(LivePid.EngineSpeed).size)
    }

    @Test
    fun aCarThatDoesNotAnswerIsSilentAndAskedAgain() = runTest {
        radio.replies = liveCar + ("0100" to "NO DATA")
        val watch = connectedWatch()
        callUp.value = true
        runCurrent()
        assertEquals(LiveStatus.CarSilent(Reading.NotRead.NoData), watch.live.value.status)
        radio.links.last().replies = liveCar
        testScheduler.advanceTimeBy(LiveRecorder.ASK_AGAIN_AFTER + 500.milliseconds)
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
    }

    @Test
    fun aCarThatSupportsNoLiveValueSaysSoAndIsNotSampled() = runTest {
        radio.replies = liveCar + ("0100" to "410000000000")
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(5.seconds)
        assertEquals(LiveStatus.NothingSupported, watch.live.value.status)
        assertEquals(emptyMap(), watch.live.value.samples)
    }

    @Test
    fun theWindowOutlivesALinkDropAndSamplingResumesAfterTheReconnect() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(3.seconds + 500.milliseconds)
        radio.links.last().drop()
        runCurrent()
        assertEquals(LiveStatus.NoAdapter, watch.live.value.status)
        assertEquals(4, watch.samplesOf(LivePid.EngineSpeed).size)
        testScheduler.advanceTimeBy(10.seconds)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
        assertTrue(watch.samplesOf(LivePid.EngineSpeed).size > 4)
    }

    @Test
    fun theCallKeepsTheCarsOxygenSensorLayoutSoItsSensorsAreNamedRight() = runTest {
        radio.replies = liveCar + ("0100" to "410008180008")
        val watch = connectedWatch()
        assertEquals(OxygenSensorLayout.Unknown, watch.live.value.oxygenSensors)
        callUp.value = true
        runCurrent()
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
        assertEquals(OxygenSensorLayout.FourBanksOfTwo, watch.live.value.oxygenSensors)
    }

    @Test
    fun aSweepWhereTheCarAnswersNoValueMakesTheCarSilentUntilAValueReadsAgain() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.seconds + 500.milliseconds)
        radio.links.last().replies = liveCar + listOf("0105", "010C", "010D").associateWith { "NO DATA" }
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(LiveStatus.CarSilent(Reading.NotRead.NoData), watch.live.value.status)
        assertEquals(Reading.NotRead.NoData, watch.samplesOf(LivePid.EngineSpeed).last().reading)
        radio.links.last().replies = liveCar
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(LiveStatus.Sampling(supported), watch.live.value.status)
    }
}
