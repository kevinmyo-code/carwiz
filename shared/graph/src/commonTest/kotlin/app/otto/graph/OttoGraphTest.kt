package app.otto.graph

import app.otto.backend.InstallToken
import app.otto.backend.NoPushServer
import app.otto.garage.OutcomeUploads
import app.otto.model.CarId
import app.otto.voice.CallDistiller
import app.otto.voice.CallRating
import app.otto.voice.DeleteOutcome
import app.otto.voice.Distilled
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import app.otto.voice.FeedbackType
import app.otto.voice.KnowledgeLookup
import app.otto.voice.PastCall
import app.otto.voice.StoredCallMemory
import app.otto.voice.TrainingCopy
import app.otto.voice.ReportPost
import app.otto.voice.ReportServer
import app.otto.voice.TypedReports
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class OttoGraphTest {
    private val transcripts = CountedUploads()
    private val logs = CountedLogs()
    private val feedback = mutableListOf<Feedback>()

    @Test
    fun aPhoneWithNoDistillerRemembersNothing() = runTest {
        assertSame(NoCallMemory, graph(memory = null).callMemory)
    }

    @Test
    fun aPhoneWithADistillerKeepsMemoryOnThePhone() = runTest {
        assertIs<StoredCallMemory>(graph(memory = MemoryFiles(Memory(), Unreadable(), CallDistiller { _, _, _, _ -> Distilled.Retry("test") })).callMemory)
    }

    @Test
    fun aGarageCarIsKnownToMemory() = runTest {
        val graph = graph(memory = null)
        graph.garage.update { it.add(CarId("gti"), "GTI") }
        assertEquals(true, graph.knownCars.has(CarId("gti")))
        assertEquals(false, graph.knownCars.has(CarId("e36")))
    }

    @Test
    fun aPhoneThatCannotReachTheBackendUploadsNothing() = runTest {
        graph(memory = null, reachable = false).start()
        advanceUntilIdle()
        assertEquals(0, transcripts.asked)
        assertEquals(0, logs.asked)
    }

    @Test
    fun aRatingOfAnUploadedCallIsSentButNotWhileTheDataIsBeingDeleted() = runTest {
        val graph = graph(memory = null, reachable = true)
        val call = PastCall(Clock.System.now(), car = null, length = 4.minutes, lines = emptyList(), training = TrainingCopy.Sent)
        graph.callHistory.keep(call)
        graph.start()
        val erasing = CompletableDeferred<Unit>()
        val own = OwnFiles(listOf(EraseStep("car photos") { erasing.await() })) {}
        val token = InstallToken(NoToken, this) { "new-token" }
        val deleting = async { graph.dataDeletion(token, { error("this phone is not registered") }, null, own, StandardTestDispatcher(testScheduler)).delete() }
        runCurrent()
        graph.callHistory.keep(call)
        graph.callHistory.rate(call.started, CallRating.Good)
        runCurrent()
        assertEquals(emptyList(), transcripts.ratings)
        erasing.complete(Unit)
        deleting.await()
        runCurrent()
        assertEquals(listOf<CallRating>(CallRating.Good), transcripts.ratings)
    }

    @Test
    fun deletingTheUploadedTranscriptsDeletesTheUploadedDiagnosticLogsToo() = runTest {
        assertEquals(DeleteOutcome.Deleted, graph(memory = null).transcriptUploader.deleteUploaded())
        assertEquals(1, logs.deletes)
    }

    @Test
    fun aTypedReportGoesToTheBackendsFeedbackPort() = runTest {
        val report = checkNotNull(TypedReports.of(FeedbackType.Problem, "The adapter drops after a minute."))

        assertEquals(FeedbackSent.Sent, graph(memory = null).reports.send(report))
        assertEquals(listOf(report), feedback)
    }

    private fun TestScope.graph(memory: MemoryFiles?, reachable: Boolean = false): OttoGraph = phoneGraph(
        PhoneFiles(Text(), {}, Text(), Drives(), Calls(), Unreadable(), memory, Text(), Text()),
        BackendPorts(
            reachable,
            transcripts,
            OutcomeUploads { _ -> error("no outcome is due in these tests") },
            logs,
            ReportServer { _, report ->
                feedback += report
                ReportPost.Kept
            },
            NoPushServer,
            { KnowledgeLookup.NotMatched },
        ),
    )
}
