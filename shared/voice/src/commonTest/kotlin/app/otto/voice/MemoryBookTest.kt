package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest

class MemoryBookTest {
    private val file = FakeMemoryFile()
    private val log = mutableListOf<String>()
    private val call = aCall(today).copy(carId = gtiId, lines = listOf(PastLine.Said(TranscriptLine.Who.User, "My car shakes above 60", 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 9.seconds)))

    private fun book() = MemoryBook(file, { today }, VoiceLog { log += it })

    @Test
    fun aPhoneWithNoMemoryFileRemembersNothingYet() = runTest {
        val book = book().apply { load() }
        assertEquals(Recall.Known.Nothing, book.recall())
    }

    @Test
    fun whatADistilKeepsIsRecalledAfterTheAppStartsAgain() = runTest {
        book().apply {
            load()
            track(call)
            distilled(call, Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))))
        }
        val recall = book().apply { load() }.recall() as Recall.Known
        val gti = recall.cars.getValue(gtiId)
        assertEquals(listOf("Shakes above 60 mph"), gti.issues.map { it.text })
        assertEquals(listOf("Asked about a shake"), gti.lastCalls.map { it.text })
        assertEquals(emptyList(), recall.unread)
    }

    @Test
    fun aCallWaitingForItsDistilIsUnread() = runTest {
        val book = book().apply {
            load()
            track(call)
        }
        assertEquals(listOf(call.started), (book.recall() as Recall.Known).unread)
    }

    @Test
    fun aFileThatCannotBeReadIsUnreadableNeverNothingRemembered() = runTest {
        file.text = "{not json"
        val book = book().apply { load() }
        assertEquals(Recall.Unreadable, book.recall())
        assertNull(book.kept())
        assertFalse(book.track(call))
        assertEquals("{not json", file.text)
    }

    @Test
    fun aFailedDiskReadIsUnreadable() = runTest {
        file.readFails = true
        assertEquals(Recall.Unreadable, book().apply { load() }.recall())
    }

    @Test
    fun aFailedWriteSaysSoAndKeepsTheOldState() = runTest {
        val book = book().apply { load() }
        file.writeFails = true
        assertFalse(book.track(call))
        assertEquals(Recall.Known.Nothing, book.recall())
        assertTrue(log.any { it.startsWith("call not tracked") }, log.toString())
    }

    @Test
    fun aRecallThatWaitsPastTheBoundIsUnreadable() = runTest {
        val recall = MemoryRecall(book(), VoiceLog { log += it }).recall()
        assertEquals(Recall.Unreadable, recall)
        assertTrue(log.any { "not read within" in it }, log.toString())
    }
}
