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
        book.distilled(monday, Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"), MemoryChange.Learn(MemoryKind.AboutUser, "Drives the highway")), profile = listOf(ProfileChoice.HandTools))) { true }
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

    private suspend fun forgotOneOfEach(): List<Forgotten> {
        heardTwoCalls()
        val drives = kept().memories.single { it.text == "Drives the highway" }
        return listOf(MemoryItem.Learned(drives.id), MemoryItem.Note(monday.started), MemoryItem.Profile(ProfileSlot.Tools)).map { assertIs<Forgetting.Forgot>(book.forget(it)).undo }
    }

    private suspend fun undoBringsBackNothingAfter(emptied: suspend () -> Boolean) {
        val undos = forgotOneOfEach()
        assertTrue(emptied())
        val after = kept()
        undos.forEach { assertTrue(book.restore(it) { true }) }
        assertEquals(after, kept())
        assertEquals(emptyList(), kept().memories)
    }

    @Test
    fun undoBringsNothingBackAfterAWipe() = runTest { undoBringsBackNothingAfter { book.wipe() } }

    @Test
    fun undoBringsNothingBackAfterEverythingWasForgotten() = runTest { undoBringsBackNothingAfter { book.forgetEverything() } }

    @Test
    fun undoBringsNothingBackAfterEveryCallWasDeleted() = runTest { undoBringsBackNothingAfter { book.forgetAllCalls() } }

    @Test
    fun undoPutsBackWhatAnotherPhonesCallTaught() = runTest {
        val phone = MemoryPhone()
        phone.take(phoneHolding(wholeMemory).parts())
        val before = phone.store()
        val items = listOf(MemoryItem.Learned(winterTyres.id), MemoryItem.Note(callAt(FIRST_CALL)), MemoryItem.Profile(ProfileSlot.Tools))
        val undos = items.map { assertIs<Forgetting.Forgot>(phone.book.forget(it)).undo }
        assertEquals(before.memories.size - 1, phone.store().memories.size)
        undos.forEach { assertTrue(phone.book.restore(it) { true }) }
        assertEquals(before, phone.store())
        assertEquals(before, phone.reopened().store())
    }

    @Test
    fun undoAfterEveryCallWasDeletedBringsNothingBackFromAnotherPhoneEither() = runTest {
        val phone = MemoryPhone()
        phone.take(phoneHolding(wholeMemory).parts())
        val undo = assertIs<Forgetting.Forgot>(phone.book.forget(MemoryItem.Learned(winterTyres.id))).undo
        assertTrue(phone.book.forgetAllCalls())
        assertTrue(phone.book.restore(undo) { true })
        assertEquals(emptyList(), phone.store().memories)
    }

    @Test
    fun undoBringsNothingBackFromADeletedCallThatTheLedgerNeverHeld() = runTest {
        val phone = MemoryPhone()
        phone.take(phoneHolding(wholeMemory).parts())
        val undo = listOf(MemoryItem.Learned(shaking.id), MemoryItem.Note(callAt(FIRST_CALL)), MemoryItem.Profile(ProfileSlot.Tools)).map { assertIs<Forgetting.Forgot>(phone.book.forget(it)).undo }
        phone.book.forgetCall(callAt(FIRST_CALL))
        undo.forEach { assertTrue(phone.book.restore(it) { true }) }
        assertEquals(setOf(callAt(THIRD_CALL)), phone.store().memories.single { it.id == shaking.id }.sources)
        assertEquals(listOf(callAt(SECOND_CALL)), phone.store().notes.map { it.call })
        assertEquals(emptyMap(), phone.store().profile)
    }

    @Test
    fun undoStillWorksWhenForgettingEverythingCouldNotBeSaved() = runTest {
        val undo = forgotOneOfEach().first()
        file.writeFails = true
        assertEquals(false, book.forgetEverything())
        file.writeFails = false
        assertTrue(book.restore(undo) { true })
        assertTrue(kept().memories.any { it.text == "Drives the highway" })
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
