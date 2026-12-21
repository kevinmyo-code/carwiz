package app.otto.graph

import app.otto.backend.NoPushServer
import app.otto.garage.AdapterRadio
import app.otto.garage.Connection
import app.otto.garage.DriveFiles
import app.otto.garage.LogBatch
import app.otto.garage.LogDelete
import app.otto.garage.LogSent
import app.otto.garage.LogUploads
import app.otto.garage.NearbyAdapter
import app.otto.garage.OutcomeUploads
import app.otto.garage.PendingLog
import app.otto.garage.RadioReadiness
import app.otto.garage.TextFile
import app.otto.garage.VinDecode
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.ByteLink
import app.otto.obd.DebugLog
import app.otto.voice.CallDistiller
import app.otto.voice.DeleteOutcome
import app.otto.voice.Distilled
import app.otto.voice.Feedback
import app.otto.voice.FeedbackBox
import app.otto.voice.FeedbackSent
import app.otto.voice.FeedbackType
import app.otto.voice.MemoryFile
import app.otto.voice.PastCall
import app.otto.voice.PastCallsFile
import app.otto.voice.ServerAnswer
import app.otto.voice.StoredCallMemory
import app.otto.voice.TranscriptUploads
import app.otto.voice.TypedReports
import app.otto.voice.UnreadableCopy
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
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
        assertIs<StoredCallMemory>(graph(memory = MemoryFiles(Memory(), Unreadable(), CallDistiller { _, _, _ -> Distilled.Retry("test") })).callMemory)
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

    private fun TestScope.graph(memory: MemoryFiles?, reachable: Boolean = false): OttoGraph {
        val scope = backgroundScope
        return OttoGraph(
            GraphScopes(screen = scope, calls = scope, work = scope),
            PhoneFiles(Text(), {}, Text(), NoDrives(), Calls(), Unreadable(), memory, Text()),
            NoRadio(),
            { VinDecode.UnknownVin },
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
            UserSwitches(MutableStateFlow(true), MutableStateFlow(true), MutableStateFlow(true)),
            MutableStateFlow(false),
            MutableStateFlow(false),
            { Units.ofRegion("US") },
            { _, _, _ -> error("these tests start no call") },
            forgetLeftoverShot = {},
            DebugLog.Off,
            PendingLog(),
            VoiceLog {},
        )
    }
}

private class Text : TextFile {
    private var text: String? = null

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

private class Calls : PastCallsFile {
    private var text: String? = null

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

private class Memory : MemoryFile {
    private var text: String? = null

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }

    override suspend fun delete() {
        text = null
    }
}

private class Unreadable : UnreadableCopy {
    override suspend fun keep(text: String) = Unit

    override suspend fun keptAt(): Instant? = null

    override suspend fun drop() = Unit
}

private class NoDrives : DriveFiles {
    override suspend fun names(): List<String> = emptyList()

    override suspend fun read(name: String): String? = null

    override suspend fun write(name: String, text: String) = Unit

    override suspend fun delete(name: String) = Unit
}

private class NoRadio : AdapterRadio {
    override fun readiness(): RadioReadiness = RadioReadiness.Off

    override fun sightings() = emptyFlow<NearbyAdapter>()

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = error("these tests connect to no adapter")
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
