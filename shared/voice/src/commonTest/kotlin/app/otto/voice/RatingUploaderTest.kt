package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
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

class RatingUploaderTest {
    private val log = mutableListOf<String>()
    private val file = FakePastCallsFile()
    private val allowed = MutableStateFlow(true)
    private val history = history()
    private val server = FakeTranscriptUploads()
    private val transcripts = TranscriptUploader(history, server, allowed, VoiceLog {}, firstWait = 10.seconds)
    private val ratings = RatingUploader(history, server, allowed, VoiceLog { log += it }, firstWait = 10.seconds, longestWait = 40.seconds)

    private val sent = aCall(today - 2.hours).copy(training = TrainingCopy.Sent)
    private val due = aCall(today - 1.hours).copy(training = TrainingCopy.Due)
    private val misheard = CallRating.Bad(BadCallWhy.Misheard)

    private fun history() = CallHistory(file, FakeUnreadableCopy(), { today }, VoiceLog {}, sendsRatings = { allowed.value })

    private fun TestScope.running() = backgroundScope.launch { ratings.run() }

    private fun TestScope.advance(seconds: Int) {
        testScheduler.advanceTimeBy(seconds.seconds)
        runCurrent()
    }

    private fun copy(started: Instant) = (history.calls.value as PastCalls.Kept).calls.single { it.started == started }.ratingCopy

    private fun rateRequests() = server.requests.filter { it.startsWith("rate") }

    @Test
    fun aRatingIsSentOnceAndMarkedSentAcrossARestart() = runTest {
        history.keep(sent)
        history.rate(sent.started, misheard)
        running()
        runCurrent()
        assertEquals(mapOf<Instant, CallRating>(sent.started to misheard), server.ratings)
        val restarted = history().apply { load() }
        assertEquals(RatingCopy.Sent, (restarted.calls.value as PastCalls.Kept).calls.single().ratingCopy)
        backgroundScope.launch { RatingUploader(restarted, server, allowed, VoiceLog {}).run() }
        runCurrent()
        assertEquals(1, rateRequests().size)
    }

    @Test
    fun onlyATellingRatingOfATranscriptSentOrDueIsEverDueAndOnlyWhileTheSwitchIsOn() = runTest {
        val copies = TrainingCopy.entries.associateWith { training ->
            val call = aCall(today - (training.ordinal + 1).hours).copy(training = training)
            history.keep(call)
            history.rate(call.started, CallRating.Good)
            copy(call.started)
        }
        assertEquals(
            mapOf(TrainingCopy.Withheld to RatingCopy.NotSent, TrainingCopy.Due to RatingCopy.Due, TrainingCopy.Sent to RatingCopy.Due, TrainingCopy.Refused to RatingCopy.NotSent),
            copies,
        )
        val sentCall = today - (TrainingCopy.Sent.ordinal + 1).hours
        history.rate(sentCall, CallRating.Skipped)
        assertEquals(RatingCopy.NotSent, copy(sentCall))
        allowed.value = false
        history.rate(sentCall, CallRating.Good)
        allowed.value = true
        running()
        runCurrent()
        assertEquals(RatingCopy.NotSent, copy(sentCall))
        assertTrue(rateRequests().isEmpty())
    }

    @Test
    fun aRatingGivenBeforeThisVersionIsNeverSent() = runTest {
        file.text = """{"calls":[{"startedMs":${sent.started.toEpochMilliseconds()},"lengthMs":84000,"lines":[],"training":"Sent","rating":"Good"}]}"""
        running()
        runCurrent()
        assertEquals(CallRating.Good, (history.calls.value as PastCalls.Kept).calls.single().rating)
        assertTrue(rateRequests().isEmpty())
    }

    @Test
    fun aRatingWaitsForItsTranscript() = runTest {
        history.keep(due)
        history.rate(due.started, CallRating.Good)
        running()
        runCurrent()
        assertTrue(server.requests.isEmpty())
        backgroundScope.launch { transcripts.run() }
        runCurrent()
        assertEquals(listOf("upload ${due.started}", "rate ${due.started} Good"), server.requests)
    }

    @Test
    fun aRatingWhoseTranscriptTheServerRefusedIsNeverSent() = runTest {
        server.answers += ServerAnswer.Refused("http_400")
        history.keep(due)
        history.rate(due.started, CallRating.Good)
        running()
        backgroundScope.launch { transcripts.run() }
        runCurrent()
        assertEquals(RatingCopy.NotSent, copy(due.started))
        assertTrue(rateRequests().isEmpty())
    }

    @Test
    fun aRatingThatFailsIsTriedAgainWithALongerWaitAndNeverHoldsBackATranscript() = runTest {
        server.ratingAnswers += listOf(ServerAnswer.Failed("http_404"), ServerAnswer.Failed("http_404"))
        history.keep(sent)
        history.rate(sent.started, CallRating.Good)
        running()
        backgroundScope.launch { transcripts.run() }
        runCurrent()
        history.keep(due)
        runCurrent()
        assertEquals(setOf(due.started), server.stored.keys)
        advance(10)
        advance(19)
        assertEquals(2, rateRequests().size)
        advance(1)
        assertEquals(3, rateRequests().size)
        assertEquals(RatingCopy.Sent, copy(sent.started))
        assertEquals(listOf("call rating upload failed, retry in 10s: http_404", "call rating upload failed, retry in 20s: http_404"), log)
    }

    @Test
    fun aRefusedRatingIsDropped() = runTest {
        server.ratingAnswers += ServerAnswer.Refused("http_410")
        history.keep(sent)
        history.rate(sent.started, CallRating.Good)
        running()
        runCurrent()
        advance(100)
        assertEquals(1, rateRequests().size)
        assertEquals(RatingCopy.NotSent, copy(sent.started))
        assertEquals(listOf("call rating refused, not sent again: http_410"), log)
    }

    @Test
    fun aNewRatingGivenWhileTheOldOneIsOnItsWayIsSentToo() = runTest {
        val gate = CompletableDeferred<Unit>()
        server.ratingGate = gate
        history.keep(sent)
        history.rate(sent.started, CallRating.Good)
        running()
        runCurrent()
        history.rate(sent.started, misheard)
        gate.complete(Unit)
        runCurrent()
        assertEquals(mapOf<Instant, CallRating>(sent.started to misheard), server.ratings)
        assertEquals(RatingCopy.Sent, copy(sent.started))
    }

    @Test
    fun theSwitchPausesADueRating() = runTest {
        history.keep(sent)
        history.rate(sent.started, CallRating.Good)
        allowed.value = false
        running()
        runCurrent()
        assertTrue(rateRequests().isEmpty())
        allowed.value = true
        runCurrent()
        assertEquals(1, rateRequests().size)
    }

    @Test
    fun aRatingOfADeletedCallIsNeverSentEvenWhileTheServerDeleteWaits() = runTest {
        server.deletes = ServerAnswer.Failed("network")
        val deletes: List<suspend () -> DeleteOutcome> = listOf({ transcripts.deleteCall(sent.started) }, { transcripts.deleteAllCalls() }, { transcripts.deleteUploaded() })
        running()
        allowed.value = false
        deletes.forEach { delete ->
            allowed.value = true
            history.keep(due)
            history.keep(sent)
            history.rate(sent.started, CallRating.Good)
            history.rate(due.started, CallRating.Good)
            assertEquals(DeleteOutcome.ServerCopyLater, delete())
            runCurrent()
            history.deleteAll()
        }
        advance(100)
        assertTrue(rateRequests().isEmpty())
    }

    @Test
    fun deletingMyDataWithholdsADueRatingEvenWhenItsTranscriptWasSent() = runTest {
        history.keep(sent)
        history.rate(sent.started, CallRating.Good)
        history.withholdDue()
        running()
        runCurrent()
        assertEquals(TrainingCopy.Sent to RatingCopy.NotSent, (history.calls.value as PastCalls.Kept).calls.single().let { it.training to it.ratingCopy })
        assertTrue(rateRequests().isEmpty())
    }

    @Test
    fun noRatingStartsWhileWorkIsHeld() = runTest {
        val released = CompletableDeferred<Unit>()
        backgroundScope.launch { ratings.held { released.await() } }
        running()
        history.keep(sent)
        history.rate(sent.started, CallRating.Good)
        runCurrent()
        assertTrue(rateRequests().isEmpty())
        released.complete(Unit)
        runCurrent()
        assertEquals(1, rateRequests().size)
    }
}
