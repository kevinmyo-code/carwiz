package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class MemorySetAsideTest {
    private val file = FakeMemoryFile(text = "{not json")
    private val copy = FakeUnreadableCopy()
    private val log = mutableListOf<String>()
    private val book = MemoryBook(file, copy, { today }, VoiceLog { log += it })
    private val call = aCall(today).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, "My car shakes above 60", 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 9.seconds)),
    )

    @Test
    fun theNextCallSetsAnUnreadableFileAsideAndStartsNewNotes() = runTest {
        book.load()
        assertEquals(MemoryShelf.Unreadable, book.shown.first())
        assertTrue(book.track(call))
        assertEquals("{not json", copy.text)
        assertEquals(listOf(call.started), (book.recall() as Recall.Known).unread)
        assertEquals(listOf(call.started), MemoryBook(file, copy, { today }, VoiceLog {}).apply { load() }.kept()!!.pending)
        assertTrue(log.any { "set aside" in it }, log.toString())
    }

    @Test
    fun aFileThatCannotBeSetAsideStaysAndNothingIsWritten() = runTest {
        copy.fails = true
        book.load()
        assertFalse(book.track(call))
        assertEquals("{not json", file.text)
        assertEquals(Recall.Unreadable, book.recall())
    }

    @Test
    fun aDiskThatFailsToReadIsNeverSetAsideAndIsReadAgainOnTheNextWrite() = runTest {
        file.text = null
        file.readFails = true
        book.load()
        assertEquals(Recall.Unreadable, book.recall())
        file.readFails = false
        assertTrue(book.track(call))
        assertNull(copy.text)
    }

    @Test
    fun aSetAsideCopyIsDeletedOnceItIsThirtyDaysOld() = runTest {
        copy.text = "{not json"
        copy.keptAt = today - 30.days
        file.text = null
        book.load()
        assertNull(copy.text)
    }

    @Test
    fun aSetAsideCopyYoungerThanThirtyDaysIsKept() = runTest {
        copy.text = "{not json"
        copy.keptAt = today - 29.days
        file.text = null
        book.load()
        assertEquals("{not json", copy.text)
    }

    @Test
    fun forgettingEverythingAndDeletingAllCallsDeleteTheSetAsideCopy() = runTest {
        book.load()
        book.track(call)
        assertTrue(book.forgetEverything())
        assertNull(copy.text)
        copy.text = "{not json"
        assertTrue(book.forgetAllCalls())
        assertNull(copy.text)
    }

    @Test
    fun aWipeDeletesTheSetAsideCopy() = runTest {
        copy.text = "{not json"
        assertTrue(book.wipe())
        assertNull(copy.text)
        assertNull(file.text)
    }
}
