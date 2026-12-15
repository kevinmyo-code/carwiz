package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryBookTest {
    private val file = FakeMemoryFile()
    private val log = mutableListOf<String>()

    private var now = today

    private fun book() = MemoryBook(file, FakeUnreadableCopy(), { now }, VoiceLog { log += it })

    private fun said(started: Instant, words: String) = aCall(started).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, words, 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 9.seconds)),
    )

    private val call = said(today, "My car shakes above 60")

    private suspend fun MemoryBook.heard(call: PastCall, vararg changes: MemoryChange) {
        now = call.started + 1.hours
        track(call)
        distilled(call, Distilled.Changes("Talked about the shake", changes.toList())) { true }
    }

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
            distilled(call, Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph")))) { true }
        }
        val recall = book().apply { load() }.recall() as Recall.Known
        val gti = recall.cars.getValue(gtiId)
        assertEquals(listOf("Shakes above 60 mph"), gti.issues.map { it.text })
        assertEquals(listOf("Asked about a shake"), gti.lastCalls.map { it.text })
        assertEquals(emptyList(), recall.unread)
    }

    @Test
    fun anIssueMentionedAgainOnDayEightyIsStillOpenOnDayOneHundred() = runTest {
        val book = book().apply { load() }
        book.heard(said(today, "My car shakes above 60"), MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        val issue = book.kept()!!.memories.single()
        book.heard(said(today + 80.days, "It still shakes above 60"), MemoryChange.Mentioned(issue.id))
        now = today + 100.days
        assertEquals(listOf("Shakes above 60 mph"), (book.recall() as Recall.Known).cars.getValue(gtiId).issues.map { it.text })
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
