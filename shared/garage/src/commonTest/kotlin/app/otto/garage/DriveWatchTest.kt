package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DriveWatchTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val vgate = NearbyAdapter("00:22", "Vgate iCar")
    private val coolantAt95 = "0105" to "410587"
    private val coolantAt116 = "0105" to "41059C"
    private val coolantAt103 = "0105" to "41058F"
    private val misfireStored = "03" to "43010301"
    private val movingAt60 = "010D" to "410D3C"
    private val parked = "010D" to "410D00"
    private val carOff = arrayOf("0105" to "NO DATA", "010D" to "NO DATA")
    private val bothBanksSupported = "0100" to "4100BFBFA813"
    private val liveSilent = listOf("0105", "0106", "0107", "0108", "0109", "010D").map { it to "NO DATA" }.toTypedArray()
    private val carCommands = healthyCar.keys.filter { it.first().isDigit() } + listOf("0105", "0106", "0107", "010D")
    private val carAsleep = carCommands.map { it to "NO DATA" }.toTypedArray()
    private val carAwake = healthyCar.filterKeys { it in carCommands }.toList().toTypedArray()
    private val radio = FakeRadio().apply { replies = healthyCar + coolantAt95 }
    private val foreground = MutableStateFlow(true)
    private val alerts = mutableListOf<DriveAlert>()

    private fun TestScope.watch(): CarWatch {
        val watch = CarWatch(
            backgroundScope,
            radio,
            SavedGarage(GarageStore(MemoryFile(), KeptCopies())),
            SavedHold(MemoryFile()),
            foreground,
            appShown = MutableStateFlow(false),
            callUp = MutableStateFlow(false),
            now = { at(1_000) },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
        )
        backgroundScope.launch { watch.alerts.collect { alerts += it } }
        return watch
    }

    private suspend fun TestScope.connectedWatch(): CarWatch {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        return watch
    }

    private fun carSays(vararg replies: Pair<String, String>) {
        radio.replies = radio.replies + replies
        radio.links.forEach { it.replies = radio.replies }
    }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private fun storedCode(text: String) = DriveAlert.NewCodes(listOf(NewCode(DtcCode.parse(text)!!, CodeKind.Stored)))

    private val overheating = DriveAlert.Overheating(116.0)

    @Test
    fun aCodeTheCarAlreadyHadRaisesNothing() = runTest {
        carSays(misfireStored)
        connectedWatch()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aNewCodeWhileDrivingRaisesOneAlert() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(misfireStored)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCarThatNeverAnswersForPendingCodesStillRaisesANewStoredCode() = runTest {
        carSays("07" to "NO DATA")
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(misfireStored)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun everyListenerHearsEachAlert() = runTest {
        val watch = connectedWatch()
        val heardToo = mutableListOf<DriveAlert>()
        backgroundScope.launch { watch.alerts.collect { heardToo += it } }
        runCurrent()
        carSays(coolantAt116)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(overheating), alerts)
        assertEquals<List<DriveAlert>>(listOf(overheating), heardToo)
    }

    @Test
    fun overheatingRaisesOneAlertAndAnotherOnlyAfterTheEngineCools() = runTest {
        connectedWatch()
        carSays(coolantAt116)
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals<List<DriveAlert>>(listOf(overheating), alerts)
        carSays(coolantAt103)
        testScheduler.advanceTimeBy(1.minutes)
        carSays(coolantAt116)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals<List<DriveAlert>>(listOf(overheating, overheating), alerts)
    }

    @Test
    fun nothingIsReadWhileTheLinkIsNotConnected() = runTest {
        watch()
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(0, sent("0105"))
    }

    @Test
    fun aPausedLinkStopsTheReadsAndTheDriveGoesOnWhenItConnectsAgain() = runTest {
        connectedWatch()
        carSays(misfireStored)
        testScheduler.advanceTimeBy(1.minutes + 1.seconds)
        foreground.value = false
        runCurrent()
        val readsBeforePause = sent("0105")
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(readsBeforePause, sent("0105"))
        carSays("03" to "430203010302")
        foreground.value = true
        testScheduler.advanceTimeBy(1.seconds)
        assertTrue(sent("0105") > readsBeforePause)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301"), storedCode("P0302")), alerts)
    }

    @Test
    fun aCodeSetDuringAPauseLongerThanFiveMinutesAlertsInTheNextTrip() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(1.minutes + 1.seconds)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        carSays(misfireStored)
        foreground.value = true
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCodeThatClearsAndComesBackInALaterTripRaisesAnAlert() = runTest {
        carSays(misfireStored)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays("03" to "4300")
        testScheduler.advanceTimeBy(1.minutes)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        carSays(misfireStored)
        foreground.value = true
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals<List<DriveAlert>>(listOf(storedCode("P0301")), alerts)
    }

    @Test
    fun aCodeThePaceHeldBackAtTheEndOfATripRaisesAnAlertInTheNext() = runTest {
        carSays(coolantAt116)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(coolantAt95, misfireStored)
        testScheduler.advanceTimeBy(1.minutes)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        foreground.value = true
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals<List<DriveAlert>>(listOf(overheating, storedCode("P0301")), alerts)
    }

    @Test
    fun anAdapterBackAfterMoreThanAMinuteAwayIsReadAsAnotherCar() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        testScheduler.advanceTimeBy(90.seconds)
        carSays(misfireStored)
        radio.refuse = null
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aRefreshThatFindsTheCarDuringTheSweepThatEndsTheTripWakesTheReads() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        carSays(bothBanksSupported, *liveSilent, "03" to "NO DATA", "07" to "NO DATA")
        radio.slowReplies = SlowReplies(backgroundScope, mapOf("0101" to 4.seconds, "010D" to 2.seconds))
        foreground.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertTrue(radio.links.last().sent.count { it == "0105" } >= 2)
    }

    @Test
    fun aParkedCarIsNotReadUntilARefreshFindsItAgain() = runTest {
        carSays(parked)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(7.minutes)
        val parkedReads = sent("010D")
        testScheduler.advanceTimeBy(20.minutes)
        assertEquals(parkedReads, sent("010D"))
        carSays(*carAwake, parked)
        testScheduler.advanceTimeBy(5.minutes)
        assertTrue(sent("010D") > parkedReads)
    }

    @Test
    fun aNewDriveMeasuresTheFuelTrimFromItsOwnStart() = runTest {
        carSays(parked, "0107" to "410780")
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(8.hours)
        val asleepReads = sent("0107")
        carSays(*carAwake, parked, "0107" to "41079A")
        testScheduler.advanceTimeBy(30.minutes)
        assertTrue(sent("0107") > asleepReads)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun anotherAdapterStartsANewTrip() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(misfireStored)
        watch.scanning.dismiss()
        watch.scanning.read(vgate, target = null)
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Connected(vgate), watch.state.value)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun disconnectStopsTheReads() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        watch.disconnect()
        runCurrent()
        val reads = sent("0105")
        carSays(coolantAt116, misfireStored)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(reads, sent("0105"))
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aLinkThatFallsAsleepStopsTheReadsAndEndsTheDrive() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        testScheduler.advanceTimeBy(15.minutes)
        assertEquals(LinkState.Asleep(obdLink), watch.state.value)
        val reads = sent("0105")
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(reads, sent("0105"))
        radio.refuse = null
        carSays(misfireStored)
        watch.scanning.dismiss()
        watch.scanning.read(obdLink, target = null)
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertTrue(radio.links.last().sent.count { it == "03" } > 1)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aCarThatStopsAnsweringWhileMovingRaisesOneAlert() = runTest {
        carSays(movingAt60)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(*carOff)
        testScheduler.advanceTimeBy(15.seconds)
        assertEquals<List<DriveAlert>>(listOf(DriveAlert.CarWentSilent), alerts)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals<List<DriveAlert>>(listOf(DriveAlert.CarWentSilent), alerts)
    }

    @Test
    fun aCarSwitchedOffWhileParkedRaisesNothing() = runTest {
        carSays(parked)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays(*carOff)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aQuickParkFromASlowSpeedRaisesNothing() = runTest {
        carSays("010D" to "410D14")
        connectedWatch()
        testScheduler.advanceTimeBy(28.seconds)
        carSays(*carOff)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aLinkThatDropsWhileMovingRaisesOneAlert() = runTest {
        carSays(movingAt60)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        testScheduler.advanceTimeBy(15.minutes)
        assertEquals<List<DriveAlert>>(listOf(DriveAlert.CarWentSilent), alerts)
    }

    @Test
    fun aLinkThatReconnectsWithinTwentySecondsRaisesNothing() = runTest {
        carSays(movingAt60)
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        radio.links.last().drop()
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertTrue(radio.links.size >= 2)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aLongTermFuelTrimThatMovesWhileDrivingRaisesAnAlert() = runTest {
        carSays("0107" to "410780")
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        carSays("0107" to "41079A")
        testScheduler.advanceTimeBy(15.seconds)
        assertEquals<List<DriveAlert>>(listOf(DriveAlert.LongTrimMoved(FuelBank.One, from = 0.0, to = 20.3125)), alerts)
    }

    @Test
    fun aCarThatWasMovingBeforeAPauseRaisesNothingWhenTheLinkFailsAfterIt() = runTest {
        carSays(movingAt60)
        connectedWatch()
        testScheduler.advanceTimeBy(30.seconds)
        foreground.value = false
        testScheduler.advanceTimeBy(60.minutes)
        radio.refuse = ScanProblem.CouldNotConnect
        foreground.value = true
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
    }

    @Test
    fun aHealthyDriveRaisesNothing() = runTest {
        carSays(movingAt60, "0106" to "410682", "0107" to "410785")
        connectedWatch()
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals<List<DriveAlert>>(emptyList(), alerts)
        assertTrue(sent("010D") > 80)
    }
}
