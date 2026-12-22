package app.otto.graph

import app.otto.backend.NoPushServer
import app.otto.garage.OutcomeUploads
import app.otto.model.CarId
import app.otto.voice.CallDistiller
import app.otto.voice.DeleteOutcome
import app.otto.voice.Distilled
import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent
import app.otto.voice.FeedbackType
import app.otto.voice.StoredCallMemory
import app.otto.voice.TypedReports
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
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
        PhoneFiles(Text(), {}, Text(), Drives(), Calls(), Unreadable(), memory, Text()),
        BackendPorts(
            reachable,
            transcripts,
            OutcomeUploads { _ -> error("no outcome is due in these tests") },
            logs,
            FeedbackBox {
                feedback += it
                FeedbackSent.Sent
            },
            NoPushServer,
        ),
    )
}
