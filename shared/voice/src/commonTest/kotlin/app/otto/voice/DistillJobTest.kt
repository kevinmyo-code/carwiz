package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class DistillJobTest {
    private val log = mutableListOf<String>()
    private val book = MemoryBook(FakeMemoryFile(), { today }, VoiceLog { log += it })
    private val shake = talk(today - 2.hours, "My car shakes above 60 on the highway")
    private val brakes = talk(today - 1.hours, "My brakes squeal in the morning")
    private val calls = MutableStateFlow<PastCalls>(PastCalls.Kept(listOf(brakes, shake)))
    private var onACall = false

    private fun talk(started: kotlin.time.Instant, said: String) = aCall(started).copy(
        carId = gtiId,
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, said, 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 5.seconds)),
    )

    private suspend fun job(distiller: CallDistiller): DistillJob {
        book.load()
        book.track(shake)
        book.track(brakes)
        return DistillJob(book, calls, distiller, { onACall }, VoiceLog { log += it })
    }

    private suspend fun ledger() = book.kept()!!.ledger

    @Test
    fun eachPendingCallIsDistilledOldestFirstAndTheIssueIsKept() = runTest {
        val distiller = FakeCallDistiller(
            Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"))),
            Distilled.Changes("Asked about brakes", emptyList()),
        )
        job(distiller).run()
        assertEquals(listOf(shake, brakes), distiller.asked.map { it.first })
        assertEquals(listOf(DistillState.Done, DistillState.Done), listOf(ledger()[shake.started], ledger()[brakes.started]))
        val known = (book.recall() as Recall.Known).cars.getValue(gtiId).issues.map { it.text }
        assertEquals(listOf("Shakes above 60 mph on the highway"), known)
    }

    @Test
    fun theSecondCallIsToldWhatTheFirstOneLearned() = runTest {
        val distiller = FakeCallDistiller(Distilled.Changes("Note", listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Drives at night"))), Distilled.Changes("Note", emptyList()))
        job(distiller).run()
        assertEquals(listOf("Drives at night"), distiller.asked[1].second.map { it.text })
    }

    @Test
    fun aRefusedNoteIsLeftOutAndLogged() = runTest {
        val distiller = FakeCallDistiller(Distilled.Changes("Gave their VIN WVWZZZ1KZ6W612345", emptyList()), Distilled.Changes("Asked about brakes", emptyList()))
        job(distiller).run()
        assertEquals(listOf("Asked about brakes"), book.kept()!!.notes.map { it.text })
        assertTrue(log.any { "refused=the note: a VIN" in it }, log.toString())
    }

    @Test
    fun aRetryLeavesTheCallPendingWithNoAttemptAndStopsTheRun() = runTest {
        val distiller = FakeCallDistiller(Distilled.Retry("daily cap"))
        job(distiller).run()
        assertEquals(1, distiller.asked.size)
        assertEquals(DistillState.Pending(0), ledger()[shake.started])
    }

    @Test
    fun aFailureUsesOneAttemptAndTheThirdGivesUpButStaysUnread() = runTest {
        val distiller = FakeCallDistiller(*Array(6) { Distilled.Failed("timeout") })
        val job = job(distiller)
        repeat(3) { job.run() }
        assertEquals(DistillState.GaveUp("timeout"), ledger()[shake.started])
        assertEquals(listOf(brakes.started, shake.started), (book.recall() as Recall.Known).unread)
        assertEquals(6, distiller.asked.size)
    }

    @Test
    fun aDistillerThatThrowsCountsAsAFailure() = runTest {
        job { _, _ -> error("boom") }.run()
        assertEquals(DistillState.Pending(1), ledger()[shake.started])
    }

    @Test
    fun aDeletedCallIsSkippedAndNeverSent() = runTest {
        calls.value = PastCalls.Kept(listOf(brakes))
        val distiller = FakeCallDistiller(Distilled.Changes("Note", emptyList()))
        job(distiller).run()
        assertEquals(listOf(brakes), distiller.asked.map { it.first })
        assertEquals(DistillState.Skipped("the call was deleted"), ledger()[shake.started])
    }

    @Test
    fun nothingRunsDuringACall() = runTest {
        onACall = true
        val distiller = FakeCallDistiller()
        job(distiller).run()
        assertEquals(emptyList(), distiller.asked)
    }

    @Test
    fun unreadablePastCallsWaitWithoutSpendingAnAttempt() = runTest {
        calls.value = PastCalls.Unreadable
        val distiller = FakeCallDistiller()
        job(distiller).run()
        assertEquals(DistillState.Pending(0), ledger()[shake.started])
    }
}
