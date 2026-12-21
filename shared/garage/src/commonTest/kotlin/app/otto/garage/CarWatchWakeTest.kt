package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CarWatchWakeTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio().apply { refuse = ScanProblem.CouldNotConnect }
    private val holdFile = MemoryFile()
    private val foreground = MutableStateFlow(true)
    private val appShown = MutableStateFlow(false)
    private val callUp = MutableStateFlow(false)

    private fun TestScope.watch(): CarWatch {
        val watch = CarWatch(
            backgroundScope,
            radio,
            SavedGarage(GarageStore(MemoryFile(), KeptCopies())),
            SavedHold(holdFile),
            foreground,
            appShown,
            callUp,
            now = { at(1_000) },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
            drives = DriveBook(MemoryDriveFiles()),
        )
        backgroundScope.launch { watch.state.collect { foreground.value = it.activeAdapter != null } }
        return watch
    }

    private suspend fun TestScope.asleep(): CarWatch {
        SavedHold(holdFile).write(obdLink)
        val watch = watch()
        testScheduler.advanceTimeBy(11.minutes)
        assertEquals(LinkState.Asleep(obdLink), watch.state.value)
        return watch
    }

    @Test
    fun aSleepingLinkLetsTheServiceGoAndStaysAsleepWithItsHoldSaved() = runTest {
        val watch = asleep()
        val tried = radio.attemptsAt.size
        testScheduler.advanceTimeBy(60.minutes)
        assertEquals(false, foreground.value)
        assertEquals(LinkState.Asleep(obdLink), watch.state.value)
        assertEquals(tried, radio.attemptsAt.size)
        assertEquals(obdLink, SavedHold(holdFile).read())
    }

    @Test
    fun openingTheAppStartsTheTriesAgain() = runTest {
        val watch = asleep()
        val tried = radio.attemptsAt.size
        appShown.value = true
        testScheduler.runCurrent()
        assertEquals(tried + 1, radio.attemptsAt.size)
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), watch.state.value)
    }

    @Test
    fun startingACallStartsTheTriesAgain() = runTest {
        val watch = asleep()
        val tried = radio.attemptsAt.size
        callUp.value = true
        testScheduler.runCurrent()
        assertEquals(tried + 1, radio.attemptsAt.size)
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), watch.state.value)
    }

    @Test
    fun aScanOfTheSleepingAdapterConnectsOnceItIsInRange() = runTest {
        val watch = asleep()
        radio.refuse = null
        watch.scanning.read(obdLink, target = null)
        testScheduler.runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
    }

    @Test
    fun disconnectingASleepingLinkForgetsTheSavedAdapter() = runTest {
        val watch = asleep()
        watch.disconnect()
        testScheduler.runCurrent()
        assertEquals(LinkState.Idle, watch.state.value)
        assertEquals(null, SavedHold(holdFile).read())
    }

    @Test
    fun theLinkStaysAwakeWhileTheAppIsShown() = runTest {
        appShown.value = true
        SavedHold(holdFile).write(obdLink)
        val watch = watch()
        testScheduler.advanceTimeBy(30.minutes)
        assertIs<LinkState.Reconnecting>(watch.state.value)
    }

    @Test
    fun theLinkStaysAwakeWhileACallIsUp() = runTest {
        callUp.value = true
        SavedHold(holdFile).write(obdLink)
        val watch = watch()
        testScheduler.advanceTimeBy(30.minutes)
        assertIs<LinkState.Reconnecting>(watch.state.value)
    }

    @Test
    fun anAdapterOutOfRangeMayBeADriveForOnlyTenSeconds() = runTest {
        appShown.value = true
        SavedHold(holdFile).write(obdLink)
        val seen = mutableListOf<Boolean>()
        val watch = watch()
        backgroundScope.launch { watch.maybeDriving.collect { seen += it } }
        testScheduler.advanceTimeBy(9.seconds)
        assertEquals(true, seen.last())
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(false, seen.last())
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(false, seen.last())
    }
}
