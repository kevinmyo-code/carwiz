package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryDeletesTest {
    private val file = FakeMemoryFile()
    private val log = mutableListOf<String>()
    private val book = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog { log += it })

    private fun said(started: Instant, words: String) = aCall(started).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, words, 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 9.seconds)),
    )

    private val shake = said(today - 2.hours, "My car shakes above 60")
    private val brakes = said(today - 1.hours, "My brakes squeal")

    private suspend fun ledger() = book.kept()!!.ledger

    @Test
    fun aDeletedCallStaysSkippedWhenItsRunningDistilFailsAfterwards() = runTest {
        book.track(shake)
        book.skipped(shake.started, MemoryStore.CALL_DELETED)
        book.failed(shake.started, "timeout")
        assertEquals(DistillState.Skipped(MemoryStore.CALL_DELETED), ledger()[shake.started])
    }

    @Test
    fun aDeletedCallLearnsNothingWhenItsRunningDistilFinishesAfterwards() = runTest {
        book.track(shake)
        book.skipped(shake.started, MemoryStore.CALL_DELETED)
        book.distilled(shake, Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph")))) { true }
        assertEquals(DistillState.Skipped(MemoryStore.CALL_DELETED), ledger()[shake.started])
        assertEquals(emptyList(), book.kept()!!.memories)
    }

    @Test
    fun deletingEveryCallSkipsEveryCallInTheLedger() = runTest {
        book.track(shake)
        book.track(brakes)
        assertTrue(book.forgetAllCalls())
        assertEquals(listOf(DistillState.Skipped(MemoryStore.CALL_DELETED)), ledger().values.distinct())
        assertEquals(emptyList(), (book.recall() as Recall.Known).unread)
    }

    @Test
    fun aWipeDeletesTheFileAndRemembersNothing() = runTest {
        book.track(shake)
        book.distilled(shake, Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph")))) { true }
        assertTrue(book.wipe())
        assertNull(file.text)
        assertEquals(Recall.Known.Nothing, book.recall())
        assertEquals(Recall.Known.Nothing, MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {}).apply { load() }.recall())
    }

    @Test
    fun aWipeOfAnUnreadableFileDeletesItAndStartsEmpty() = runTest {
        file.text = "{ not json"
        book.load()
        assertTrue(book.wipe())
        assertNull(file.text)
        assertTrue(book.track(shake))
    }

    @Test
    fun aWipeThatCannotDeleteTheFileSaysSo() = runTest {
        book.track(shake)
        file.deleteFails = true
        assertFalse(book.wipe())
        assertTrue(log.any { "memory not wiped" in it }, log.toString())
    }
}
