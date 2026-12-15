package app.otto.voice

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryForgetTest {
    private val file = FakeMemoryFile()
    private val book = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {})

    private fun said(started: Instant, car: CarId? = gtiId) = aCall(started).copy(
        garageCar = car?.let(PastCallCar::Own) ?: PastCallCar.NoCar,
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, "My car shakes", 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 9.seconds)),
    )

    private val monday = said(today - 3.days)
    private val tuesday = said(today - 2.days)
    private val civicCall = said(today - 1.days, civicId)

    private suspend fun heard(call: PastCall, note: String, vararg changes: MemoryChange) {
        book.track(call)
        book.distilled(call, Distilled.Changes(note, changes.toList())) { true }
    }

    private suspend fun kept() = book.kept()!!

    private suspend fun texts() = kept().memories.map { it.text }.toSet()

    private suspend fun id(text: String) = kept().memories.single { it.text == text }.id

    private suspend fun heardTwoCalls() {
        heard(monday, "Asked about a shake", MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"), MemoryChange.Learn(MemoryKind.AboutUser, "Drives the highway to work"))
        heard(tuesday, "Asked about tyres", MemoryChange.Mentioned(id("Shakes above 60 mph")), MemoryChange.Learn(MemoryKind.AboutCar, "Runs winter tyres"))
    }

    @Test
    fun deletingACallForgetsWhatWasLearnedOnlyFromItAndItsNote() = runTest {
        heardTwoCalls()
        assertTrue(book.forgetCall(tuesday.started))
        assertEquals(setOf("Shakes above 60 mph", "Drives the highway to work"), texts())
        assertEquals(listOf("Asked about a shake"), kept().notes.map { it.text })
        assertEquals(DistillState.Skipped(MemoryStore.CALL_DELETED), kept().ledger[tuesday.started])
    }

    @Test
    fun aMemoryFromTwoCallsStaysUntilItsLastSourceCallIsDeleted() = runTest {
        heardTwoCalls()
        book.forgetCall(monday.started)
        assertEquals(setOf(tuesday.started), kept().memories.single { it.text == "Shakes above 60 mph" }.sources)
        book.forgetCall(tuesday.started)
        assertEquals(emptySet(), texts())
        assertEquals(emptyList(), kept().notes)
    }

    @Test
    fun aMemoryALaterCallRewordedKeepsItsNewWordsWhileAnEarlierSourceRemains() = runTest {
        heard(monday, "Asked about a shake", MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(tuesday, "Shake update", MemoryChange.Replace(id("Shakes above 60 mph"), "Shakes above 70 mph"))
        book.forgetCall(tuesday.started)
        val issue = kept().memories.single()
        assertEquals("Shakes above 70 mph", issue.text)
        assertEquals(setOf(monday.started), issue.sources)
    }

    @Test
    fun deletingAllCallsForgetsEveryMemoryAndNoteAndNoCallIsDistilledAgain() = runTest {
        heardTwoCalls()
        assertTrue(book.forgetAllCalls())
        assertEquals(emptySet(), texts())
        assertEquals(emptyList(), kept().notes)
        assertEquals(setOf(DistillState.Skipped(MemoryStore.CALL_DELETED)), kept().ledger.values.toSet())
    }

    @Test
    fun deletingACarForgetsItsMemoriesAndNotesAndKeepsTheRest() = runTest {
        heardTwoCalls()
        heard(civicCall, "Asked about the Civic", MemoryChange.Learn(MemoryKind.AboutCar, "Has a roof rack"))
        assertTrue(book.forgetCar(gtiId))
        assertEquals(setOf("Drives the highway to work", "Has a roof rack"), texts())
        assertEquals(listOf("Asked about the Civic"), kept().notes.map { it.text })
        assertEquals(DistillState.Done, kept().ledger[monday.started])
    }

    @Test
    fun aDistilThatEndsAfterItsCarWasDeletedKeepsNothing() = runTest {
        book.track(monday)
        val saved = book.distilled(monday, Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Drives the highway to work")))) { false }
        assertEquals(DistilSave.CarGone, saved)
        assertEquals(emptySet(), texts())
        assertEquals(emptyList(), kept().notes)
        assertEquals(DistillState.Skipped(MemoryStore.CAR_DELETED), kept().ledger[monday.started])
    }

    @Test
    fun forgettingOneMemoryOrOneNoteLeavesTheOthers() = runTest {
        heardTwoCalls()
        assertTrue(book.forget(MemoryItem.Learned(id("Runs winter tyres"))))
        assertTrue(book.forget(MemoryItem.Note(monday.started)))
        assertEquals(setOf("Shakes above 60 mph", "Drives the highway to work"), texts())
        assertEquals(listOf("Asked about tyres"), kept().notes.map { it.text })
    }

    @Test
    fun forgettingEverythingKeepsTheLedgerSoOldCallsNeverComeBack() = runTest {
        heardTwoCalls()
        val waiting = said(today)
        book.track(waiting)
        assertTrue(book.forgetEverything())
        assertEquals(emptySet(), texts())
        assertEquals(emptyList(), kept().notes)
        assertEquals(DistillState.Done, kept().ledger[monday.started])
        assertEquals(DistillState.Skipped(MemoryStore.FORGOTTEN), kept().ledger[waiting.started])
        assertEquals(DistilSave.NoLongerPending, book.distilled(waiting, Distilled.Changes("Late", listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Late fact")))) { true })
        assertEquals(emptySet(), texts())
    }

    @Test
    fun forgettingEverythingAlsoClearsCallsWhoseDistilGaveUpSoNothingIsLeftUnread() = runTest {
        val failing = said(today)
        book.track(failing)
        repeat(MemoryStore.MOST_ATTEMPTS) { book.failed(failing.started, "model down") }
        assertEquals(DistillState.GaveUp("model down"), kept().ledger[failing.started])
        assertTrue(book.forgetEverything())
        assertEquals(DistillState.Skipped(MemoryStore.FORGOTTEN), kept().ledger[failing.started])
        assertEquals(emptyList(), (book.recall() as Recall.Known).unread)
    }

    @Test
    fun aForgetThatChangesNothingWritesNoFile() = runTest {
        assertTrue(book.forgetEverything())
        assertTrue(book.forgetCar(gtiId))
        assertTrue(book.forgetCall(monday.started))
        assertEquals(null, file.text)
    }
}
