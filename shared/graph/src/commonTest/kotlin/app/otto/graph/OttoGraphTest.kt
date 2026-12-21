package app.otto.graph

import app.otto.garage.LogBatch
import app.otto.garage.LogDelete
import app.otto.garage.LogSent
import app.otto.garage.LogUploads
import app.otto.garage.OutcomeUploads
import app.otto.model.CarId
import app.otto.voice.CallDistiller
import app.otto.voice.DeleteOutcome
import app.otto.voice.Distilled
import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent
import app.otto.voice.FeedbackType
import app.otto.voice.PastCall
import app.otto.voice.ServerAnswer
import app.otto.voice.StoredCallMemory
import app.otto.voice.TranscriptUploads
import app.otto.voice.TypedReports
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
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
        assertIs<StoredCallMemory>(graph(memory = MemoryFiles(MemoryText(), NoCopies(), CallDistiller { _, _, _ -> Distilled.Retry("test") })).callMemory)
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
        memory,
        BackendPorts(
            reachable,
            transcripts,
            OutcomeUploads { _ -> error("no outcome is due in these tests") },
            logs,
            FeedbackBox {
                feedback += it
                FeedbackSent.Sent
            },
        ),
    )
}

private class CountedUploads : TranscriptUploads {
    var asked = 0

    override suspend fun upload(call: PastCall): ServerAnswer {
        asked++
        return ServerAnswer.Done
    }

    override suspend fun delete(started: Instant): ServerAnswer = ServerAnswer.Done

    override suspend fun deleteAll(): ServerAnswer = ServerAnswer.Done
}

private class CountedLogs : LogUploads {
    var asked = 0
    var deletes = 0

    override suspend fun upload(batch: LogBatch): LogSent {
        asked++
        return LogSent.Stored
    }

    override suspend fun deleteAll(): LogDelete {
        deletes++
        return LogDelete.Done
    }
}
