package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class QueuedServerDeleteTest {
    private val file = FakePastCallsFile()
    private val copy = FakeUnreadableCallsCopy()
    private val server = FakeTranscriptUploads()
    private val allowed = MutableStateFlow(true)
    private val history = history()
    private val uploader = uploader(history)

    private val sent = aCall(today - 3.hours).copy(training = TrainingCopy.Sent)
    private val due = aCall(today - 1.hours).copy(training = TrainingCopy.Due)
    private val offline = ServerAnswer.Failed("network")

    private fun history() = CallHistory(file, copy, { today }, VoiceLog {})

    private fun uploader(history: CallHistory) = TranscriptUploader(history, server, allowed, VoiceLog {}, firstWait = 10.seconds, longestWait = 40.seconds)

    private suspend fun keepSent(vararg calls: PastCall) = calls.forEach {
        history.keep(it)
        server.stored[it.started] = it
    }

    private fun calls(of: CallHistory = history) = (of.calls.value as PastCalls.Kept).calls

    private fun TestScope.running(it: TranscriptUploader = uploader) = backgroundScope.launch { it.run() }

    @Test
    fun anOfflineDeleteRemovesTheCallFromThePhoneAtOnce() = runTest {
        keepSent(sent)
        server.deletes = offline
        assertEquals(DeleteOutcome.ServerCopyLater, uploader.deleteCall(sent.started))
        assertEquals(emptyList(), calls())
        assertEquals(setOf(sent.started), server.stored.keys)
    }

    @Test
    fun aQueuedDeleteIsSentBeforeAnyUpload() = runTest {
        keepSent(sent)
        history.keep(due)
        server.deletes = offline
        uploader.deleteCall(sent.started)
        server.deletes = ServerAnswer.Done
        server.requests.clear()
        running()
        runCurrent()
        assertEquals(listOf("delete ${sent.started}", "upload ${due.started}"), server.requests)
        assertEquals(setOf(due.started), server.stored.keys)
    }

    @Test
    fun aQueuedDeleteSurvivesARestart() = runTest {
        keepSent(sent)
        server.deletes = offline
        uploader.deleteCall(sent.started)
        server.deletes = ServerAnswer.Done
        val restarted = history()
        running(uploader(restarted))
        runCurrent()
        assertTrue(server.stored.isEmpty())
        assertEquals(emptyList(), calls(restarted))
    }

    @Test
    fun aQueuedDeleteThatFailsAgainStaysQueuedAndHoldsBackUploads() = runTest {
        keepSent(sent)
        server.deletes = offline
        uploader.deleteCall(sent.started)
        history.keep(due)
        running()
        runCurrent()
        testScheduler.advanceTimeBy(1.hours)
        runCurrent()
        assertTrue(server.deleteCalls > 2)
        assertTrue(server.attempts.isEmpty())
        server.deletes = ServerAnswer.Done
        val restarted = history()
        running(uploader(restarted))
        runCurrent()
        assertEquals(setOf(due.started), server.stored.keys)
    }

    @Test
    fun aDeletedCallWhoseUploadAnswerWasLostIsNeverUploadedAgain() = runTest {
        server.answers += offline
        history.keep(due)
        running()
        runCurrent()
        assertEquals(setOf(due.started), server.stored.keys)
        server.deletes = offline
        uploader.deleteCall(due.started)
        testScheduler.advanceTimeBy(1.hours)
        runCurrent()
        server.deletes = ServerAnswer.Done
        testScheduler.advanceTimeBy(1.hours)
        runCurrent()
        assertEquals(listOf(due.started), server.attempts)
        assertTrue(server.stored.isEmpty())
        assertEquals(emptyList(), calls())
    }

    @Test
    fun anOfflineDeleteIsSentWhileTheSwitchIsOff() = runTest {
        allowed.value = false
        keepSent(sent)
        server.deletes = offline
        uploader.deleteCall(sent.started)
        running()
        runCurrent()
        server.deletes = ServerAnswer.Done
        testScheduler.advanceTimeBy(10.seconds)
        runCurrent()
        assertTrue(server.stored.isEmpty())
    }

    @Test
    fun anOfflineDeleteAllIsQueuedAndSent() = runTest {
        keepSent(sent, due.copy(training = TrainingCopy.Sent))
        server.deletes = offline
        assertEquals(DeleteOutcome.ServerCopyLater, uploader.deleteAllCalls())
        assertEquals(emptyList(), calls())
        server.deletes = ServerAnswer.Done
        running(uploader(history()))
        runCurrent()
        assertTrue(server.stored.isEmpty())
        assertEquals("delete all", server.requests.last())
    }

    @Test
    fun anOfflineDeleteOfUploadedTranscriptsIsQueuedAndSentAndKeepsTheCalls() = runTest {
        keepSent(sent)
        history.keep(due)
        server.deletes = offline
        assertEquals(DeleteOutcome.ServerCopyLater, uploader.deleteUploaded())
        server.deletes = ServerAnswer.Done
        val restarted = history()
        running(uploader(restarted))
        runCurrent()
        assertTrue(server.stored.isEmpty())
        assertEquals(listOf(TrainingCopy.Withheld, TrainingCopy.Withheld), calls(restarted).map { it.training })
        assertTrue(server.attempts.isEmpty())
    }

    @Test
    fun deletingEveryPhoneCallUnderTheLockKeepsAQueuedDelete() = runTest {
        keepSent(sent)
        server.deletes = offline
        uploader.deleteCall(sent.started)
        uploader.held { history.deleteAll() }
        server.deletes = ServerAnswer.Done
        running()
        runCurrent()
        assertTrue(server.stored.isEmpty())
    }
}
