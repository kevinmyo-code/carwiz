package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarWatchTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio()
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private val holdFile = MemoryFile()
    private val foreground = MutableStateFlow(true)

    private fun TestScope.watch(hold: TextFile = holdFile, garage: SavedGarage = saved, callUp: Flow<Boolean> = flowOf(false)) =
        CarWatch(backgroundScope, radio, garage, SavedHold(hold), foreground, appShown = flowOf(false), callUp = callUp, now = { at(1_000) }, time = testScheduler.timeSource, newId = { CarId("new") }, decoder = vinNeverDecodes, drives = DriveBook(MemoryDriveFiles()))

    private class SlowFile(private val file: TextFile) : TextFile by file {
        override suspend fun read(): String? {
            delay(1.seconds)
            return file.read()
        }
    }

    private class RecordingFile(private val file: TextFile) : TextFile by file {
        val writes = mutableListOf<String>()

        override suspend fun write(text: String) {
            writes += text
            file.write(text)
        }
    }

    private fun scans() = radio.links.sumOf { link -> link.sent.count { it == "0A" } }

    @Test
    fun theCarIsReadEveryFiveMinutesWithNoScreenOpen() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(1 + 3, scans())
    }

    @Test
    fun disconnectClosesTheLinkAndStopsTheReads() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        watch.disconnect()
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals(LinkState.Idle, watch.state.value)
        assertEquals(radio.links, radio.closed)
        assertEquals(1, scans())
    }

    @Test
    fun usingAFoundAdapterEndsTheSearchAndHoldsItWithItsSavedProfile() = runTest {
        saved.update { it.rememberAdapter(obdLink.address, cloneProfile) }
        radio.sightings = flow {
            emit(obdLink)
            awaitCancellation()
        }
        val watch = watch()
        val search = launch { watch.scanning.search(null) }
        runCurrent()
        assertIs<ScanState.Searching>(watch.scanning.state.value)
        launch { watch.use(obdLink) }
        runCurrent()
        assertTrue(search.isCompleted)
        assertEquals(ScanState.Idle, watch.scanning.state.value)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(obdLink, SavedHold(holdFile).read())
        assertTrue("ATL0" !in radio.links.single().sent)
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
    fun usingAnAdapterReadsTheCarAsSoonAsItConnects() = runTest {
        val watch = watch()
        launch { watch.use(obdLink) }
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(1, scans())
    }

    @Test
    fun lettingGoClosesTheLinkForgetsTheHeldAdapterAndDropsAPendingNewCar() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        runCurrent()
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
        watch.letGo()
        assertEquals(LinkState.Idle, watch.state.value)
        assertEquals(ScanState.Idle, watch.scanning.state.value)
        runCurrent()
        assertEquals(null, SavedHold(holdFile).read())
        assertEquals(radio.links, radio.closed)
    }

    @Test
    fun lettingGoFailsLoudlyAfterTenSecondsWhenAScanNeverEnds() = runTest {
        val watch = watch(garage = SavedGarage(GarageStore(GatedWrites(MemoryFile()).apply { hold() }, KeptCopies())))
        backgroundScope.launch { watch.scanning.read(obdLink, target = null) }
        runCurrent()
        val started = testScheduler.currentTime
        val failure = assertFailsWith<IllegalStateException> { watch.letGo() }
        assertEquals("the adapter link and the scans did not stop within 10s", failure.message)
        assertEquals(10_000, testScheduler.currentTime - started)
        assertEquals(LinkState.Idle, watch.state.value)
        assertIs<ScanState.ReadingCar>(watch.scanning.state.value)
    }

    @Test
    fun aLinkHeldWhenTheAppStopsReconnectsWhenItStartsAgain() = runTest {
        val before = watch()
        before.scanning.read(obdLink, target = null)
        runCurrent()
        val after = watch()
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), after.state.value)
        assertEquals(listOf(obdLink, obdLink), radio.connected)
    }

    @Test
    fun aLinkTheUserDisconnectedStaysDisconnectedAfterARestart() = runTest {
        val before = watch()
        before.scanning.read(obdLink, target = null)
        before.disconnect()
        runCurrent()
        val after = watch()
        runCurrent()
        assertEquals(LinkState.Idle, after.state.value)
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun restoringTheSavedAdapterNeverErasesItOnTheWayToConnecting() = runTest {
        SavedHold(holdFile).write(obdLink)
        val recorded = RecordingFile(holdFile)
        val after = watch(recorded)
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), after.state.value)
        assertTrue(recorded.writes.none { it.isBlank() }, "hold file writes: ${recorded.writes.map { "'$it'" }}")
        assertEquals(obdLink, SavedHold(holdFile).read())
    }

    @Test
    fun aRestoredAdapterOutOfRangeStaysSavedWhileItsLinkSleeps() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.LinkLost
        val after = watch()
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(LinkState.Asleep(obdLink), after.state.value)
        assertEquals(obdLink, SavedHold(holdFile).read())
    }

    @Test
    fun aRestoredAdapterOutOfRangeConnectsWhenItComesBack() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.LinkLost
        val after = watch()
        testScheduler.advanceTimeBy(8.minutes)
        radio.refuse = null
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(LinkState.Connected(obdLink), after.state.value)
        assertEquals(obdLink, SavedHold(holdFile).read())
    }

    @Test
    fun aRestoredAdapterOutOfRangeIsForgottenWhenTheUserDisconnects() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.LinkLost
        val after = watch()
        testScheduler.advanceTimeBy(30.minutes)
        after.disconnect()
        runCurrent()
        val tried = radio.attemptsAt.size
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(LinkState.Idle, after.state.value)
        assertEquals(null, SavedHold(holdFile).read())
        assertEquals(tried, radio.attemptsAt.size)
    }

    @Test
    fun aPickedAdapterThatCannotConnectIsNotSaved() = runTest {
        radio.refuse = ScanProblem.CouldNotConnect
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.CouldNotConnect), watch.state.value)
        assertEquals(null, SavedHold(holdFile).read())
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun aRestoredAdapterWithoutPermissionStaysSavedAndConnectsOnTheNextStartAfterAReGrant() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.NotAllowed
        val before = watch()
        testScheduler.advanceTimeBy(30.minutes)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAllowed), before.state.value)
        assertEquals(obdLink, SavedHold(holdFile).read())
        assertEquals(1, radio.attemptsAt.size)
        radio.refuse = null
        val after = watch()
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), after.state.value)
    }

    @Test
    fun aSavedHoldStoppedForPermissionIsShownHeldAndForgottenOnDisconnect() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.NotAllowed
        val watch = watch()
        runCurrent()
        assertEquals(obdLink, watch.held.first())
        watch.disconnect()
        runCurrent()
        assertEquals(LinkState.Idle, watch.state.value)
        assertEquals(null, watch.held.first())
        assertEquals(null, SavedHold(holdFile).read())
    }

    @Test
    fun anAdapterPickedBeforeTheSavedOneIsReadKeepsTheLink() = runTest {
        val vLink = NearbyAdapter("00:22", "Vgate iCar")
        SavedHold(holdFile).write(obdLink)
        val watch = watch(SlowFile(holdFile))
        watch.scanning.read(vLink, target = null)
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(LinkState.Connected(vLink), watch.state.value)
        assertEquals(listOf(vLink), radio.connected)
    }

    @Test
    fun aLinkLostBeforeTheSavedOneIsReadStaysLost() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.NotAnAdapter
        val watch = watch(SlowFile(holdFile))
        watch.scanning.read(obdLink, target = null)
        testScheduler.advanceTimeBy(2.seconds)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAnAdapter), watch.state.value)
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun aRestoredLinkWithNoForegroundServiceDoesNotConnectAndStaysSaved() = runTest {
        SavedHold(holdFile).write(obdLink)
        foreground.value = false
        val after = watch()
        runCurrent()
        assertEquals(LinkState.Paused(obdLink), after.state.value)
        assertEquals(emptyList(), radio.connected)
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

    private fun TestScope.statesOnceRestored(watch: CarWatch) = mutableListOf<LinkState>().also { states ->
        backgroundScope.launch { watch.stateOnceRestored.collect { states += it } }
    }

    @Test
    fun aRestoredLinkConnectsOnceTheForegroundIsAllowed() = runTest {
        SavedHold(holdFile).write(obdLink)
        foreground.value = false
        val after = watch()
        runCurrent()
        foreground.value = true
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), after.state.value)
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun losingTheForegroundClosesTheLinkAndStopsTheReadsButKeepsTheHold() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        runCurrent()
        foreground.value = false
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals(LinkState.Paused(obdLink), watch.state.value)
        assertEquals(radio.links, radio.closed)
        assertEquals(1, scans())
        assertEquals(obdLink, SavedHold(holdFile).read())
    }

    @Test
    fun aLostLinkStaysLostWhenTheForegroundComesAndGoes() = runTest {
        radio.refuse = ScanProblem.NotAnAdapter
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        runCurrent()
        foreground.value = false
        runCurrent()
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAnAdapter), watch.state.value)
        assertEquals(null, SavedHold(holdFile).read())
        foreground.value = true
        runCurrent()
        assertEquals(LinkState.Lost(obdLink, ScanProblem.NotAnAdapter), watch.state.value)
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun aLostLinkDoesNotLoopWhenTheServiceFollowsTheHold() = runTest {
        SavedHold(holdFile).write(obdLink)
        radio.refuse = ScanProblem.BluetoothOff
        radio.connectTakes = 1.seconds
        foreground.value = false
        val watch = watch()
        backgroundScope.launch { watch.state.collect { foreground.value = it.heldAdapter != null } }
        testScheduler.advanceTimeBy(60.seconds)
        assertEquals(LinkState.Lost(obdLink, ScanProblem.BluetoothOff), watch.state.value)
        assertEquals(listOf(obdLink), radio.connected)
        assertEquals(null, SavedHold(holdFile).read())
    }

    @Test
    fun aResumedLinkReadsTheCarAtOnceAndThenEveryFiveMinutes() = runTest {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        runCurrent()
        foreground.value = false
        testScheduler.advanceTimeBy(60.minutes)
        foreground.value = true
        testScheduler.advanceTimeBy(11.minutes)
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        assertEquals(1 + 1 + 2, scans())
    }

    @Test
    fun aLiveCallKeepsTheLinkOpenWhileTheAppIsOffScreen() = runTest {
        foreground.value = false
        val watch = watch(callUp = flowOf(true))
        assertIs<ReadEnd.Unfiled>(watch.scanning.read(obdLink, target = null))
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
    }

    @Test
    fun hangingUpWhileTheAppIsOffScreenPausesTheLink() = runTest {
        foreground.value = false
        val callUp = MutableStateFlow(true)
        val watch = watch(callUp = callUp)
        watch.scanning.read(obdLink, target = null)
        callUp.value = false
        runCurrent()
        assertEquals(LinkState.Paused(obdLink), watch.state.value)
    }
}
