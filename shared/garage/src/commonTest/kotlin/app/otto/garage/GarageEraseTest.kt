package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class GarageEraseTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val civic = CarId("civic")
    private val file = MemoryFile()
    private val writes = GatedWrites(file)
    private val lines = mutableListOf<String>()
    private val saved = SavedGarage(GarageStore(writes, KeptCopies()), DebugLog { _, message -> lines += message })

    private fun TestScope.watch() =
        CarWatch(backgroundScope, FakeRadio(), saved, SavedHold(MemoryFile()), MutableStateFlow(true), appShown = flowOf(false), callUp = flowOf(false), now = { at(1_000) }, time = testScheduler.timeSource, newId = { CarId("new") }, decoder = vinNeverDecodes, drives = DriveBook(MemoryDriveFiles()))

    private class SlowReads(private val file: TextFile) : TextFile by file {
        override suspend fun read(): String? {
            delay(10.seconds)
            return file.read()
        }
    }

    private suspend fun onThePhone() = GarageStore(file, KeptCopies()).load().garage

    private suspend fun TestScope.eraseWhileASaveIsStuck(stuck: suspend () -> Unit): Job {
        writes.hold()
        val save = backgroundScope.launch { stuck() }
        runCurrent()
        val started = currentTime
        val failure = assertFailsWith<IllegalStateException> { saved.erase() }
        assertEquals("the garage stayed busy for 5s, so it was not erased", failure.message)
        assertEquals(5_000, currentTime - started)
        return save
    }

    @Test
    fun aScanThatEndsAfterDeleteLeavesTheGarageEmptyAndTheNextScanSaves() = runTest {
        saved.update { it.add(civic, "Dad's Civic") }
        val watch = watch()
        writes.hold()
        backgroundScope.launch { watch.scanning.read(obdLink, target = civic) }
        runCurrent()
        assertFailsWith<IllegalStateException> { watch.letGo() }
        assertFailsWith<IllegalStateException> { saved.erase() }
        writes.release()
        runCurrent()
        assertEquals(Garage(), saved.garage.value)
        assertEquals(Garage(), onThePhone())
        assertEquals(listOf("a garage save that began before the erase was erased again"), lines)
        watch.scanning.read(obdLink, target = null)
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
        watch.scanning.addCar("Mum's Corolla")
        assertEquals(listOf("Mum's Corolla"), onThePhone().cars.map { it.name })
    }

    @Test
    fun aChangeWaitingBehindTheStuckSaveLandsInTheErasedGarage() = runTest {
        saved.update { it.add(civic, "Dad's Civic") }
        eraseWhileASaveIsStuck { saved.update { it.rename(civic, "Old Civic") } }
        backgroundScope.launch { saved.update { it.add(CarId("new"), "Mum's Corolla") } }
        writes.release()
        runCurrent()
        assertEquals(listOf("Mum's Corolla"), onThePhone().cars.map { it.name })
        assertEquals(onThePhone(), saved.garage.value)
    }

    @Test
    fun anEraseThatTimedOutIsFinishedWhenTheStuckSaveIsCancelled() = runTest {
        saved.update { it.add(civic, "Dad's Civic") }
        val stuck = eraseWhileASaveIsStuck { saved.update { it.rename(civic, "Old Civic") } }
        stuck.cancel()
        writes.release()
        assertEquals(Garage(), saved.load())
        assertEquals(Garage(), onThePhone())
    }

    @Test
    fun twoErasesInARowLeaveTheGarageEmptyAndTheNextChangeSaves() = runTest {
        saved.update { it.add(civic, "Dad's Civic") }
        saved.erase()
        saved.erase()
        assertEquals(Garage(), saved.garage.value)
        assertEquals(Garage(), onThePhone())
        saved.update { it.add(CarId("new"), "Mum's Corolla") }
        assertEquals(listOf("Mum's Corolla"), onThePhone().cars.map { it.name })
    }

    @Test
    fun aSaveThatEndsInsideTheWaitLetsTheEraseSucceed() = runTest {
        saved.update { it.add(civic, "Dad's Civic") }
        writes.hold()
        backgroundScope.launch { saved.update { it.rename(civic, "Old Civic") } }
        backgroundScope.launch {
            delay(2.seconds)
            writes.release()
        }
        runCurrent()
        val started = currentTime
        saved.erase()
        assertEquals(2_000, currentTime - started)
        assertEquals(Garage(), saved.garage.value)
        assertEquals(Garage(), onThePhone())
    }

    @Test
    fun anEraseClearsTheProblemsOfAnUnreadableGarage() = runTest {
        file.text = "{ not json"
        saved.load()
        assertEquals(listOf(GarageProblem.Unreadable), saved.problems.value)
        saved.erase()
        assertEquals(emptyList(), saved.problems.value)
    }

    @Test
    fun aFirstLoadThatEndsAfterTheEraseLeavesNoProblemsAndNoGarage() = runTest {
        file.text = "{ not json"
        eraseWhileASaveIsStuck { saved.load() }
        writes.release()
        runCurrent()
        assertEquals(emptyList(), saved.problems.value)
        assertEquals(Garage(), saved.garage.value)
        assertEquals(Garage(), onThePhone())
    }

    @Test
    fun nothingWatchingTheGarageSeesThePreDeleteGarageAfterTheErase() = runTest {
        saved.update { it.add(civic, "Dad's Civic") }
        eraseWhileASaveIsStuck { saved.update { it.rename(civic, "Old Civic") } }
        val seen = mutableListOf<Garage?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { saved.garage.collect { seen += it } }
        writes.release()
        runCurrent()
        assertEquals(Garage(), seen.last())
        assertEquals(emptyList(), seen.filter { it?.cars.orEmpty().any { car -> car.name == "Old Civic" } })
    }

    @Test
    fun aFirstLoadThatReadsAfterTheEraseNeverShowsTheOldGarage() = runTest {
        GarageStore(file, KeptCopies()).save(Garage().add(civic, "Dad's Civic"))
        val slow = SavedGarage(GarageStore(SlowReads(file), KeptCopies()))
        val seen = mutableListOf<Garage?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { slow.garage.collect { seen += it } }
        backgroundScope.launch { slow.load() }
        runCurrent()
        assertFailsWith<IllegalStateException> { slow.erase() }
        testScheduler.advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(listOf(null, Garage()), seen)
        assertEquals(Garage(), onThePhone())
    }
}
