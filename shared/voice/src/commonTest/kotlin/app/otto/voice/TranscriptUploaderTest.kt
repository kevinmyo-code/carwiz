package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class TranscriptUploaderTest {
    private val log = mutableListOf<String>()
    private val history = CallHistory(FakePastCallsFile(), FakeUnreadableCallsCopy(), { today }, VoiceLog { log += it })
    private val server = FakeTranscriptUploads()
    private val allowed = MutableStateFlow(true)
    private val uploader = TranscriptUploader(history, server, allowed, VoiceLog { log += it }, firstWait = 10.seconds, longestWait = 40.seconds)

    private val older = aCall(today - 2.hours).copy(training = TrainingCopy.Due)
    private val newer = aCall(today - 1.hours).copy(training = TrainingCopy.Due)

    private suspend fun keep(vararg calls: PastCall) = calls.forEach { history.keep(it) }

    private fun training(started: Instant) = (history.calls.value as PastCalls.Kept).calls.single { it.started == started }.training

    private fun TestScope.running() = backgroundScope.launch { uploader.run() }

    @Test
    fun aDueCallIsUploadedOnceAndMarkedSent() = runTest {
        keep(older, newer)
        running()
        runCurrent()
        assertEquals(listOf(older.started, newer.started), server.attempts)
        assertEquals(setOf(older.started, newer.started), server.stored.keys)
        assertEquals(TrainingCopy.Sent, training(older.started))
        val restarted = TranscriptUploader(history, server, allowed, VoiceLog {})
        backgroundScope.launch { restarted.run() }
        runCurrent()
        assertEquals(2, server.attempts.size)
    }

    @Test
    fun nothingIsUploadedWhileTheSwitchIsOff() = runTest {
        allowed.value = false
        keep(older)
        running()
        runCurrent()
        assertTrue(server.attempts.isEmpty())
        assertEquals(TrainingCopy.Due, training(older.started))
    }

    @Test
    fun aCallMadeWhileTheSwitchWasOffIsNeverUploadedLater() = runTest {
        val madeWhileOff = aCall(today - 1.hours)
        keep(madeWhileOff)
        running()
        allowed.value = false
        runCurrent()
        allowed.value = true
        runCurrent()
        assertTrue(server.attempts.isEmpty())
        assertEquals(TrainingCopy.Withheld, training(madeWhileOff.started))
    }

    @Test
    fun aFailedUploadIsLoggedAndRetriedWithALongerWaitEachTime() = runTest {
        server.storeBeforeAnswer = false
        server.answers += listOf(ServerAnswer.Failed("network"), ServerAnswer.Failed("http_503"))
        keep(older)
        running()
        runCurrent()
        assertEquals(1, server.attempts.size)
        testScheduler.advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(2, server.attempts.size)
        testScheduler.advanceTimeBy(19.seconds)
        runCurrent()
        assertEquals(2, server.attempts.size)
        testScheduler.advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(3, server.attempts.size)
        assertEquals(TrainingCopy.Sent, training(older.started))
        assertEquals(
            listOf("transcript upload failed, retry in 10s: network", "transcript upload failed, retry in 20s: http_503"),
            log.filter { it.startsWith("transcript") },
        )
    }

    @Test
    fun aRetryAfterALostAnswerSendsTheSameCallAndTheServerKeepsOneCopy() = runTest {
        server.answers += ServerAnswer.Failed("network")
        keep(older)
        running()
        runCurrent()
        testScheduler.advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(listOf(older.started, older.started), server.attempts)
        assertEquals(listOf(older.started), server.stored.keys.toList())
    }

    @Test
    fun aRefusedCallIsLoggedAndNotSentAgain() = runTest {
        server.answers += ServerAnswer.Refused("http_400")
        keep(older)
        running()
        runCurrent()
        assertEquals(1, server.attempts.size)
        assertEquals(TrainingCopy.Refused, training(older.started))
        assertTrue("transcript upload refused, not sent again: http_400" in log)
    }

    @Test
    fun turningTheSwitchOffMidQueueStopsTheUploadAtOnceAndSendsNothingMore() = runTest {
        server.gate = CompletableDeferred()
        keep(older, newer)
        running()
        runCurrent()
        assertEquals(listOf(older.started), server.attempts)
        allowed.value = false
        runCurrent()
        server.gate = null
        testScheduler.advanceTimeBy(1.hours)
        runCurrent()
        assertEquals(listOf(older.started), server.attempts)
        assertTrue(server.stored.isEmpty())
        assertEquals(TrainingCopy.Due, training(newer.started))
    }

    @Test
    fun deletingUploadedTranscriptsDeletesThemOnTheServerAndWithholdsCallsNotSentYet() = runTest {
        keep(older)
        running()
        runCurrent()
        allowed.value = false
        keep(newer)
        assertTrue(uploader.deleteUploaded())
        allowed.value = true
        runCurrent()
        assertTrue(server.stored.isEmpty())
        assertEquals(listOf(older.started), server.attempts)
        assertEquals(listOf(TrainingCopy.Withheld, TrainingCopy.Withheld), listOf(training(older.started), training(newer.started)))
    }

    @Test
    fun deletingUploadedTranscriptsFailsLoudlyWhenTheServerIsNotReached() = runTest {
        server.deletes = ServerAnswer.Failed("network")
        keep(older)
        assertFalse(uploader.deleteUploaded())
        assertTrue("uploaded transcripts not deleted: network" in log)
    }

    @Test
    fun aSentCallStillReachesTheServerWhenDeletingUploadedTranscriptsFailed() = runTest {
        keep(older)
        running()
        runCurrent()
        server.deletes = ServerAnswer.Failed("network")
        assertFalse(uploader.deleteUploaded())
        assertEquals(TrainingCopy.Sent, training(older.started))
        server.deletes = ServerAnswer.Done
        assertTrue(uploader.deleteCall(older.started))
        assertTrue(server.stored.isEmpty())
    }

    @Test
    fun deletingASentCallDeletesTheServerCopyFirstAndKeepsTheCallWhenThatFails() = runTest {
        keep(older)
        running()
        runCurrent()
        server.deletes = ServerAnswer.Failed("network")
        assertFalse(uploader.deleteCall(older.started))
        assertEquals(TrainingCopy.Sent, training(older.started))
        server.deletes = ServerAnswer.Done
        assertTrue(uploader.deleteCall(older.started))
        assertTrue(server.stored.isEmpty())
        assertEquals(PastCalls.Kept(emptyList()), history.calls.value)
    }

    @Test
    fun deletingCallsThatWereNeverUploadedDoesNotNeedTheServer() = runTest {
        server.deletes = ServerAnswer.Failed("network")
        val withheld = aCall(today - 1.hours)
        keep(withheld, aCall(today - 2.hours))
        assertTrue(uploader.deleteCall(withheld.started))
        assertTrue(uploader.deleteAllCalls())
        assertEquals(0, server.deleteCalls)
        assertEquals(PastCalls.Kept(emptyList()), history.calls.value)
    }

    @Test
    fun deletingAllCallsDeletesEveryServerCopy() = runTest {
        keep(older, newer)
        running()
        runCurrent()
        assertTrue(uploader.deleteAllCalls())
        assertTrue(server.stored.isEmpty())
        assertEquals(PastCalls.Kept(emptyList()), history.calls.value)
    }

    @Test
    fun anUploadNeverRunsWhileWorkIsHeld() = runTest {
        keep(older)
        val released = CompletableDeferred<Unit>()
        val holding = launch { uploader.held { released.await() } }
        runCurrent()
        running()
        runCurrent()
        assertTrue(server.attempts.isEmpty())
        released.complete(Unit)
        holding.join()
        runCurrent()
        assertEquals(listOf(older.started), server.attempts)
    }
}
