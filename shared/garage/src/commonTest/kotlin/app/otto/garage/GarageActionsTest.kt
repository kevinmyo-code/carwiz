package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class GarageActionsTest {
    private val civic = CarId("civic")
    private val file = MemoryFile()
    private val saved = SavedGarage(GarageStore(file, KeptCopies()))
    private val driveFiles = MemoryDriveFiles()
    private var notesForgotten = true
    private val radio = FakeRadio()

    private suspend fun TestScope.actions(drives: DriveFiles = driveFiles): GarageActions {
        saved.update { it.add(civic, "Civic", civicVin) }
        val book = DriveBook(drives)
        val watch = CarWatch(
            backgroundScope, radio, saved, SavedHold(MemoryFile()), MutableStateFlow(true), appShown = flowOf(false), callUp = flowOf(false),
            now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) }, time = testScheduler.timeSource, newId = { CarId("new") }, decoder = vinNeverDecodes, drives = book,
        )
        return GarageActions(this, saved, watch, book, forgetNotes = { notesForgotten })
    }

    @Test
    fun aChangeIsSavedBeforeWhatFollowsItRuns() = runTest {
        var nameThen: String? = null
        actions().change({ it.rename(civic, "Daily driver") }) { nameThen = saved.garage.value?.car(civic)?.name }
        runCurrent()
        assertEquals("Daily driver", nameThen)
    }

    @Test
    fun aChangeThePhoneCannotWriteStillRunsWhatFollowsAndTellsTheUser() = runTest {
        val actions = actions()
        file.full = true
        var followed = false
        actions.change({ it.rename(civic, "Daily driver") }) { followed = true }
        runCurrent()
        assertEquals(true, followed)
        assertEquals(1L, saved.notSaved.value)
    }

    @Test
    fun aDeletedCarLosesItsPhotoAndItsDrives() = runTest {
        val actions = actions()
        driveFiles.write(DriveName.of(civic, Instant.fromEpochSeconds(100)).text, "{}")
        var photoRemoved = false
        actions.delete(civic) { photoRemoved = true }
        runCurrent()
        assertNull(saved.garage.value?.car(civic))
        assertEquals(true, photoRemoved)
        assertEquals(emptyList(), driveFiles.names())
        assertNull(actions.notesNotCleared.value)
    }

    @Test
    fun notesThatStayAfterADeleteAreToldUntilTheNoticeIsGone() = runTest {
        notesForgotten = false
        val actions = actions()
        actions.delete(civic) { }
        runCurrent()
        assertEquals(1L, actions.notesNotCleared.value)
        actions.notesNoticeGone(1L)
        assertNull(actions.notesNotCleared.value)
    }

    @Test
    fun anAdapterListedByASearchThatEndedCanStillBePicked() = runTest {
        val obdLink = NearbyAdapter("00:11", "OBDLink CX")
        radio.sightings = flow {
            emit(obdLink)
            awaitCancellation()
        }
        val actions = actions()
        actions.search(civic)
        advanceTimeBy(31.seconds)
        actions.pick(obdLink)
        runCurrent()
        assertEquals(listOf(obdLink), radio.connected)
    }

    @Test
    fun drivesThePhoneCannotDeleteDoNotStopTheDelete() = runTest {
        val stuck = object : DriveFiles by driveFiles {
            override suspend fun delete(name: String) = error("the file is locked")
        }
        driveFiles.write(DriveName.of(civic, Instant.fromEpochSeconds(100)).text, "{}")
        actions(stuck).delete(civic) { }
        runCurrent()
        assertNull(saved.garage.value?.car(civic))
    }
}
