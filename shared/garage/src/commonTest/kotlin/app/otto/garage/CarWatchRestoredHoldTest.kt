package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarWatchRestoredHoldTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val holdFile = MemoryFile()
    private val foreground = MutableStateFlow(true)

    private fun TestScope.watch(hold: TextFile = holdFile) = CarWatch(
        backgroundScope,
        FakeRadio(),
        SavedGarage(GarageStore(MemoryFile(), KeptCopies())),
        SavedHold(hold),
        foreground,
        appShown = flowOf(false),
        callUp = flowOf(false),
        now = { at(1_000) },
        time = testScheduler.timeSource,
        newId = { CarId("new") },
        decoder = vinNeverDecodes,
        drives = DriveBook(MemoryDriveFiles()),
    )

    private fun TestScope.statesOnceRestored(watch: CarWatch) = mutableListOf<LinkState>().also { states ->
        backgroundScope.launch { watch.stateOnceRestored.collect { states += it } }
    }

    @Test
    fun aRestartWritesNoHoldThatIsAlreadySaved() = runTest {
        SavedHold(holdFile).write(obdLink)
        val watch = watch()
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(1, holdFile.writes)
    }

    @Test
    fun aPhoneWithNoFreeStorageReachesItsSavedAdapterAgain() = runTest {
        SavedHold(holdFile).write(obdLink)
        holdFile.full = true
        val watch = watch()
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
    }

    @Test
    fun aPhoneWithNoFreeStorageUsesTheAdapterTheUserPicks() = runTest {
        holdFile.full = true
        val watch = watch()
        launch { watch.use(obdLink) }
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(null, SavedHold(holdFile).read())
        holdFile.full = false
        testScheduler.advanceTimeBy(6.minutes)
        assertEquals(obdLink, SavedHold(holdFile).read())
    }

    @Test
    fun theRestoredStateWaitsForTheSavedAdapterAndNeverSaysIdleFirst() = runTest {
        SavedHold(holdFile).write(obdLink)
        foreground.value = false
        val states = statesOnceRestored(watch(SlowFile(holdFile)))
        runCurrent()
        assertEquals(emptyList(), states)
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(listOf<LinkState>(LinkState.Paused(obdLink)), states)
    }

    @Test
    fun withNoSavedAdapterTheRestoredStateIsIdleOnceTheFileIsRead() = runTest {
        val states = statesOnceRestored(watch(SlowFile(holdFile)))
        runCurrent()
        assertEquals(emptyList(), states)
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(listOf<LinkState>(LinkState.Idle), states)
    }

    @Test
    fun theRestoredStateGoesIdleWhenTheUserDisconnects() = runTest {
        SavedHold(holdFile).write(obdLink)
        val watch = watch()
        runCurrent()
        val states = statesOnceRestored(watch)
        runCurrent()
        watch.disconnect()
        runCurrent()
        assertEquals(listOf(LinkState.Connected(obdLink), LinkState.Idle), states)
    }
}
