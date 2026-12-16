package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryUndoTest {
    private val file = FakeMemoryFile()
    private val book = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {})

    private fun said(started: Instant) = aCall(started).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, "My car shakes above 60", 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 9.seconds)),
    )

    private val monday = said(today - 3.days)
    private val tuesday = said(today - 2.days)

    private suspend fun kept() = book.kept()!!

    private suspend fun heardTwoCalls() {
        book.track(monday)
        book.distilled(monday, Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"), MemoryChange.Learn(MemoryKind.AboutUser, "Drives the highway")))) { true }
        val shake = kept().memories.first().id
        book.track(tuesday)
        book.distilled(tuesday, Distilled.Changes("Shake update", listOf(MemoryChange.Replace(shake, "Shakes above 70 mph")))) { true }
    }

    @Test
    fun undoPutsAForgottenMemoryBackExactlyWhereItWas() = runTest {
        heardTwoCalls()
        val before = kept()
        val forgot = assertIs<Forgetting.Forgot>(book.forget(MemoryItem.Learned(before.memories.first().id)))
        assertTrue(book.restore(forgot.undo) { true })
        assertEquals(before, kept())
        book.forgetCall(tuesday.started)
        assertEquals("Shakes above 60 mph", kept().memories.first().text)
    }

    @Test
    fun undoPutsAForgottenCallNoteBackExactlyWhereItWas() = runTest {
        heardTwoCalls()
        val before = kept()
        val forgot = assertIs<Forgetting.Forgot>(book.forget(MemoryItem.Note(monday.started)))
        assertTrue(book.restore(forgot.undo) { true })
        assertEquals(before, kept())
    }

    @Test
    fun undoAfterTheCallWasDeletedBringsBackNothingFromThatCall() = runTest {
        heardTwoCalls()
        val shake = kept().memories.first().id
        val forgot = assertIs<Forgetting.Forgot>(book.forget(MemoryItem.Learned(shake)))
        val note = assertIs<Forgetting.Forgot>(book.forget(MemoryItem.Note(tuesday.started)))
        book.forgetCall(tuesday.started)
        assertTrue(book.restore(forgot.undo) { true })
        assertTrue(book.restore(note.undo) { true })
        assertEquals("Shakes above 60 mph", kept().memories.single { it.id == shake }.text)
        assertEquals(listOf(monday.started), kept().notes.map { it.call })
    }

    @Test
    fun undoBringsNothingBackFromACallTheLedgerNoLongerHolds() = runTest {
        heardTwoCalls()
        val shake = kept().memories.first()
        val note = kept().notes.first()
        val empty = MemoryStore(emptyList(), emptyList(), emptyMap())
        assertEquals(empty, empty.restored(Forgotten.Learned(shake, 0)))
        assertEquals(empty, empty.restored(Forgotten.Note(note, 0)))
    }

    @Test
    fun undoBringsNothingBackForACarThatWasDeleted() = runTest {
        heardTwoCalls()
        val shake = assertIs<Forgetting.Forgot>(book.forget(MemoryItem.Learned(kept().memories.first().id)))
        val note = assertIs<Forgetting.Forgot>(book.forget(MemoryItem.Note(monday.started)))
        val after = kept()
        assertTrue(book.restore(shake.undo) { it != gtiId })
        assertTrue(book.restore(note.undo) { it != gtiId })
        assertEquals(after, kept())
    }

    @Test
    fun aForgetThatCannotBeSavedSaysSoAndOffersNoUndo() = runTest {
        heardTwoCalls()
        file.writeFails = true
        assertEquals(Forgetting.Failed, book.forget(MemoryItem.Note(monday.started)))
    }

    @Test
    fun forgettingWhatIsAlreadyGoneOffersNoUndo() = runTest {
        assertEquals(Forgetting.NothingThere, book.forget(MemoryItem.Note(monday.started)))
    }
}
