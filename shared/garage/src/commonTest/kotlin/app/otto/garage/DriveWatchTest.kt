package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class DriveWatchTest : WatchedDriveTest() {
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
    fun theEngineIsHotUntilTheCoolantFallsToTheCooledLimit() = runTest {
        val watch = connectedWatch()
        carSays(coolantAt116)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(EngineHeat.Hot(116.0), watch.heat.value)
        carSays("0105" to "410598")
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(EngineHeat.Hot(112.0), watch.heat.value)
        carSays(coolantAt103)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(EngineHeat.Cool, watch.heat.value)
    }

    @Test
    fun anAdapterThatIsLetGoSaysNothingAboutHeat() = runTest {
        val watch = connectedWatch()
        carSays(coolantAt116)
        testScheduler.advanceTimeBy(1.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(EngineHeat.NotRead, watch.heat.value)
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
