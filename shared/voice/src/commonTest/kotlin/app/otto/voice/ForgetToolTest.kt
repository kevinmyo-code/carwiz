package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ForgetToolTest {
    private val monday = Instant.parse("2026-12-14T15:05:00Z")
    private val sunday = Instant.parse("2026-12-13T09:30:00Z")
    private val dog = SavedNote(MemoryItem.Note(monday), "Has a dog named Rex")
    private val rattle = SavedNote(MemoryItem.Note(sunday), "Hears a rattle when cold", car = "GTI")
    private val desk = FakeForgetDesk(listOf(dog, rattle), listOf(SavedCall(monday, "GTI"), SavedCall(sunday, null)))
    private val log = mutableListOf<String>()
    private val tool = ForgetTool(desk, { TimeZone.UTC }, log::add)
    private var turn = 0

    private suspend fun say(what: String, number: Int? = null, words: String = "Please do that."): String =
        tool.answer(listOfNotNull("what" to what, number?.let { "number" to "$it" }).toMap(), ++turn, words).told

    @Test
    fun aNoteIsListedFirstThenForgottenByItsNumber() = runTest {
        val listed = say("note", number = 2)
        assertContains(listed, "1. Has a dog named Rex\n2. Hears a rattle when cold (about the GTI)")
        assertEquals(listOf(dog, rattle), desk.notes)
        assertContains(say("note", number = 2), "Forgotten: Hears a rattle when cold.")
        assertEquals(listOf(dog), desk.notes)
    }

    @Test
    fun aNumberKeepsItsNoteAfterAnotherOneIsForgotten() = runTest {
        say("note")
        say("note", number = 1)
        say("note", number = 2)
        assertEquals(emptyList(), desk.notes)
    }

    @Test
    fun aNumberOutsideTheListForgetsNothing() = runTest {
        say("note")
        assertContains(say("note", number = 9), "numbered")
        assertContains(say("note", number = 0), "numbered")
        assertEquals(listOf(dog, rattle), desk.notes)
    }

    @Test
    fun theNoteJustForgottenComesBack() = runTest {
        assertContains(say("put_back"), "Nothing to put back")
        say("note")
        say("note", number = 1)
        assertEquals("The note is back.", say("put_back"))
        assertEquals(setOf(dog, rattle), desk.notes.toSet())
    }

    @Test
    fun oneCallIsNamedAndDeletedOnlyAfterAPlainYes() = runTest {
        assertContains(say("past_call"), "1. the call of 2026-12-14 at 15:05 about the GTI\n2. the call of 2026-12-13 at 9:30")
        assertContains(say("past_call", number = 1), "Not deleted yet.")
        assertEquals(2, desk.calls.size)
        assertContains(say("past_call", number = 1, words = "Yes, delete it."), "Deleted: the call of 2026-12-14")
        assertEquals(listOf(SavedCall(sunday, null)), desk.calls)
    }

    @Test
    fun aYesForOneCallNeverDeletesAnother() = runTest {
        say("past_call")
        say("past_call", number = 1)
        assertContains(say("past_call", number = 2, words = "Yes."), "Not deleted yet.")
        assertEquals(2, desk.calls.size)
    }

    @Test
    fun everythingIsForgottenOnlyAfterAPlainYesOnTheVeryNextTurn() = runTest {
        listOf("all_notes" to "Yes, forget it all.", "all_past_calls" to "Yes, delete them all.").forEach { (what, yes) ->
            say(what)
            say(what, words = "Yes, but wait.")
            turn++
            say(what, words = yes)
            tool.interrupted()
            say(what, words = yes)
            assertEquals(2, desk.notes.size)
            assertEquals(2, desk.calls.size)
        }
        say("all_notes")
        assertContains(say("all_notes", words = "Yes, forget it all."), "Every note is forgotten.")
        assertEquals(emptyList(), desk.notes)
        say("all_past_calls")
        assertContains(say("all_past_calls", words = "Yes, delete them all."), "Deleted: every past call.")
        assertEquals(emptyList(), desk.calls)
    }

    @Test
    fun aBareForgetItIsNotAYesToForgettingEverything() = runTest {
        say("all_notes")
        assertContains(say("all_notes", words = "Forget it."), "Nothing is forgotten yet.")
        assertEquals(2, desk.notes.size)
    }

    @Test
    fun aFailureIsNeverToldAsDone() = runTest {
        say("note")
        desk.saves = false
        assertContains(say("note", number = 1), "Nothing was changed")
        say("all_notes")
        assertContains(say("all_notes", words = "Yes."), "Nothing was changed")
        desk.deletes = CallsDeleted.NotDeleted
        say("all_past_calls")
        assertContains(say("all_past_calls", words = "Yes."), "Not deleted")
        desk.deletes = CallsDeleted.StillDeleting
        say("all_past_calls")
        assertContains(say("all_past_calls", words = "Yes."), "Still deleting")
        desk.readable = false
        assertContains(say("note"), "could not be read")
        assertContains(say("past_call"), "could not be read")
    }

    @Test
    fun theLogNeverHoldsWhatWasForgotten() = runTest {
        say("note")
        say("note", number = 1)
        assertEquals(listOf("forget note done"), log)
    }
}
