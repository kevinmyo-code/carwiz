package app.otto.graph

import app.otto.backend.InstallToken
import app.otto.backend.NoPushServer
import app.otto.garage.CrashKeeper
import app.otto.garage.Garage
import app.otto.garage.NearbyAdapter
import app.otto.garage.OutcomeUploads
import app.otto.garage.PendingLog
import app.otto.garage.logService
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.DebugLog
import app.otto.voice.CallDistiller
import app.otto.voice.Distilled
import app.otto.voice.GuestReason
import app.otto.voice.KnowledgeLookup
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.PastLine
import app.otto.voice.TrainingCopy
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.check.CarCheck
import app.otto.voice.demo.NoReportServer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SavedPhoneDataTest {
    private val garageFile = Text()
    private val holdFile = Text()
    private val crashFile = Text()
    private val reportsFile = Text()
    private val callsFile = Calls()
    private val callsCopy = Unreadable("damaged calls")
    private val memoryFile = Memory("""{"notes": "a shake at idle"}""")
    private val memoryCopy = Unreadable("damaged memory")
    private val drives = Drives(mutableMapOf("civic-1.json" to "a drive"))
    private val transcripts = CountedUploads()
    private val logged = mutableListOf<String>()
    private val order = mutableListOf<String>()
    private var letGo: suspend () -> Unit = { order += "link" }
    private var eraseOwn: suspend () -> Unit = { order += "own" }

    private val own = OwnFiles(listOf(EraseStep("car photos") { eraseOwn() })) { order += "debug log" }

    private fun TestScope.graph(): OttoGraph = phoneGraph(
        PhoneFiles(garageFile, {}, holdFile, drives, callsFile, callsCopy, MemoryFiles(memoryFile, memoryCopy, CallDistiller { _, _, _, _ -> Distilled.Retry("test") }), crashFile, reportsFile),
        BackendPorts(reachable = false, transcripts, OutcomeUploads { _ -> error("no outcome is due in these tests") }, CountedLogs(), NoReportServer, NoPushServer, { KnowledgeLookup.NotMatched }),
        DebugLog { _, message -> logged += message },
    )

    private fun phoneOf(graph: OttoGraph) =
        SavedPhoneData({ letGo() }, graph.carChecker::startOver, graph.heldAdapter, graph.garage, graph.callMemory, graph.callHistory, graph.drives, CrashKeeper(PendingLog(), crashFile), ReportOutbox(NoReportServer, reportsFile, Clock.System::now) {}, { order += "account" }, own) { _, message -> logged += message }

    private suspend fun OttoGraph.filled() = apply {
        garage.update { it.add(CIVIC, "Dad's Civic") }
        heldAdapter.write(NearbyAdapter("00:11", "OBDLink CX"))
        callHistory.keep(dueCall())
        crashFile.text = "a saved crash"
        reportsFile.text = "a report that waits for a connection"
        carChecker.pick(GuestReason.Friend)
    }

    @Test
    fun everythingTheUserKeptOnThePhoneIsDeleted() = runTest {
        val graph = graph().filled()
        assertTrue(phoneOf(graph).delete())
        assertEquals(Garage(), graph.garage.load())
        assertEquals(null, graph.heldAdapter.read())
        assertEquals(PastCalls.Kept(emptyList()), (graph.callHistory.calls.value as PastCalls.Kept).copy(serverDeletes = emptyList()))
        assertEquals(listOf(null, null, null), listOf(callsCopy.text, memoryFile.text, memoryCopy.text))
        assertEquals(emptyMap(), drives.texts)
        assertEquals("", crashFile.text)
        assertEquals("", reportsFile.text)
        assertEquals(CarCheck.Asking(turn = 1), graph.carChecker.state.value)
        assertEquals(listOf("link", "account", "own", "debug log"), order)
    }

    @Test
    fun theMaintenanceLogIsDeletedWithTheGarage() = runTest {
        val graph = graph().filled()
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), Miles(61_500), EntrySource.Call)
        graph.garage.update { it.logService(CIVIC, oil, Clock.System.now(), TimeZone.UTC) }
        assertTrue("OilChange" in garageFile.text.orEmpty())
        assertTrue(phoneOf(graph).delete())
        assertFalse("OilChange" in garageFile.text.orEmpty())
    }

    @Test
    fun deletingTwiceEndsTheSame() = runTest {
        val graph = graph().filled()
        assertTrue(phoneOf(graph).delete())
        assertTrue(phoneOf(graph).delete())
        assertEquals(Garage(), graph.garage.load())
    }

    @Test
    fun whatTheLinkSavesWhileItLetsGoIsDeletedToo() = runTest {
        val graph = graph().filled()
        letGo = { graph.heldAdapter.write(NearbyAdapter("00:11", "OBDLink CX")) }
        assertTrue(phoneOf(graph).delete())
        assertEquals(null, graph.heldAdapter.read())
    }

    @Test
    fun aLinkThatWillNotLetGoIsReportedAndTheRestIsStillDeleted() = runTest {
        val graph = graph().filled()
        letGo = { error("the adapter link did not stop") }
        assertFalse(phoneOf(graph).delete())
        assertEquals(Garage(), graph.garage.load())
        assertEquals(null, graph.heldAdapter.read())
    }

    @Test
    fun aPhonesOwnFileThatCannotBeDeletedIsNamedAndTheRestIsStillDeleted() = runTest {
        val graph = graph().filled()
        eraseOwn = { error("the folder is locked") }
        assertFalse(phoneOf(graph).delete())
        assertEquals("delete my data: not deleted: car photos (IllegalStateException)", logged.last())
        assertEquals(Garage(), graph.garage.load())
        assertEquals(listOf("link", "account", "debug log"), order)
    }

    @Test
    fun aCrashReportThatCannotBeClearedIsNamedAndTheRestIsStillDeleted() = runTest {
        val graph = graph().filled()
        crashFile.writing = { error("the disk is full") }
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.NoInstallKnown), deletionOf(graph).delete())
        assertEquals("delete my data: not deleted: crash report (IllegalStateException)", logged.last())
        assertEquals(Garage(), graph.garage.load())
    }

    @Test
    fun aGarageSaveThatNeverEndsIsReportedWithinFiveSecondsAndTheRestIsStillDeleted() = runTest {
        val graph = graph().filled()
        garageFile.writing = { awaitCancellation() }
        backgroundScope.launch { graph.garage.update { it.add(CarId("e36"), "E36") } }
        runCurrent()
        val started = currentTime
        assertFalse(phoneOf(graph).delete())
        assertEquals(5_000, currentTime - started)
        assertEquals(null, graph.heldAdapter.read())
        assertEquals(listOf("link", "account", "own", "debug log"), order)
    }

    @Test
    fun callsThatCouldNotBeDeletedAreNeverUploadedAfterwards() = runTest {
        val graph = graph().filled()
        var writes = 0
        callsFile.writing = { check(++writes > 1) { "the disk is busy" } }
        assertEquals(DeletionEnd.NotDone.PhoneNotCleared(ServerPart.NoInstallKnown), deletionOf(graph).delete())
        assertEquals(listOf(TrainingCopy.Withheld), (graph.callHistory.calls.value as PastCalls.Kept).calls.map(PastCall::training))
    }

    @Test
    fun noUploadStartsWhileTheDataIsBeingDeleted() = runTest {
        val graph = graph().filled()
        val erasing = CompletableDeferred<Unit>()
        eraseOwn = { erasing.await() }
        val deleting = async { deletionOf(graph).delete() }
        runCurrent()
        val uploading = async { graph.transcriptUploader.deleteUploaded() }
        runCurrent()
        assertFalse(uploading.isCompleted)
        erasing.complete(Unit)
        assertEquals(DeletionEnd.Deleted(ServerPart.NoInstallKnown), deleting.await())
        uploading.await()
    }

    private fun deletionOf(graph: OttoGraph): DataDeletion =
        graph.dataDeletion(InstallToken(NoToken, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)) { error("this build has no backend") }, { error("this phone is not registered") }, sync = null, own, Dispatchers.Unconfined)

    private fun dueCall() = PastCall(
        started = Clock.System.now(),
        car = "Dad's Civic",
        length = 4.minutes,
        lines = listOf(PastLine.Said(Who.User, "It shakes at idle.", 3.seconds)),
        training = TrainingCopy.Due,
    )

    private companion object {
        val CIVIC = CarId("civic")
    }
}
