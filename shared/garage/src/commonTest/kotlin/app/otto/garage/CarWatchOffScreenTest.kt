package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarWatchOffScreenTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio()
    private val holdFile = MemoryFile()
    private val appShown = MutableStateFlow(false)

    private suspend fun TestScope.watch(suspendsOffScreen: Boolean = true): CarWatch {
        SavedHold(holdFile).write(obdLink)
        return CarWatch(
            backgroundScope,
            radio,
            SavedGarage(GarageStore(MemoryFile(), KeptCopies())),
            SavedHold(holdFile),
            foreground = flowOf(true),
            appShown,
            callUp = flowOf(false),
            now = { at(1_000) },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
            drives = DriveBook(MemoryDriveFiles()),
            suspendsOffScreen = suspendsOffScreen,
        )
    }

    private fun sent(command: String) = radio.links.last().sent.count { it == command }

    @Test
    fun aCarStartedMinutesAfterTheDongleConnectsStartsADrive() = runTest {
        radio.replies = healthyCar + ("0100" to "UNABLE TO CONNECT") + ("0C" to "NO DATA")
        val watch = watch()
        testScheduler.advanceTimeBy(8.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        radio.links.last().replies = healthyCar
        val before = sent("03")
        testScheduler.advanceTimeBy(2.minutes)
        assertTrue(sent("03") > before, "the car was not read after it started")
    }

    @Test
    fun aPhoneThatDoesNotSuspendTheAppSendsNoPulse() = runTest {
        watch(suspendsOffScreen = false)
        testScheduler.advanceTimeBy(4.minutes)
        assertEquals(1, sent("ATI"))
    }

    @Test
    fun thePulseStopsWhileTheAppIsOnScreen() = runTest {
        watch()
        testScheduler.advanceTimeBy(1.minutes)
        assertTrue(sent("ATI") > 10)
        appShown.value = true
        runCurrent()
        val before = sent("ATI")
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(before, sent("ATI"))
    }

    @Test
    fun theAdapterToReachIsKnownOnlyOnceTheSavedHoldIsRead() = runTest {
        val watch = watch()
        val reached = mutableListOf<NearbyAdapter?>()
        backgroundScope.launch { watch.adapterToReach.collect { reached += it } }
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(listOf<NearbyAdapter?>(obdLink), reached)
        watch.disconnect()
        runCurrent()
        assertEquals(listOf(obdLink, null), reached)
    }

    @Test
    fun bluetoothTurnedOffOffScreenPutsTheLinkToSleepAndItsReturnWakesIt() = runTest {
        radio.refuse = ScanProblem.BluetoothOff
        val watch = watch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(LinkState.Asleep(obdLink), watch.state.value)
        assertEquals(obdLink, watch.adapterToReach.first())
        assertEquals(obdLink, SavedHold(holdFile).read())
        radio.refuse = null
        watch.adapterNearby(obdLink.address)
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
    }

    @Test
    fun bluetoothOffWhileTheAppIsShownStillEndsTheLink() = runTest {
        radio.refuse = ScanProblem.BluetoothOff
        appShown.value = true
        val watch = watch()
        testScheduler.advanceTimeBy(1.minutes)
        assertIs<LinkState.Lost>(watch.state.value)
    }
}
