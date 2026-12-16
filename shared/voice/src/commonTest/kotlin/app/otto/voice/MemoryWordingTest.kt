package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryWordingTest {
    private val file = FakeMemoryFile()
    private val book = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {})

    private fun said(started: Instant) = aCall(started).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, "My car shakes above 60", 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 9.seconds)),
    )

    private val a = said(today - 3.days)
    private val b = said(today - 2.days)
    private val c = said(today - 1.days)

    private suspend fun heard(call: PastCall, change: MemoryChange) {
        book.track(call)
        book.distilled(call, Distilled.Changes("A note", listOf(change))) { true }
    }

    private suspend fun issue() = book.kept()!!.memories.single() as Remembered.OpenIssue

    private suspend fun shake() = issue().id

    private suspend fun rewordedTwice() {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Replace(shake(), "Shakes above 70 mph"))
        heard(c, MemoryChange.Replace(shake(), "Shakes above 70 mph on the highway"))
    }

    private suspend fun deleted(vararg calls: PastCall): Remembered.OpenIssue? {
        calls.forEach { book.forgetCall(it.started) }
        return book.kept()!!.memories.singleOrNull() as Remembered.OpenIssue?
    }

    @Test
    fun deletingTheMiddleRewordKeepsTheLatestWords() = runTest {
        rewordedTwice()
        assertEquals("Shakes above 70 mph on the highway", deleted(b)?.text)
    }

    @Test
    fun deletingTheLatestRewordGoesBackToTheWordsBeforeIt() = runTest {
        rewordedTwice()
        assertEquals("Shakes above 70 mph", deleted(c)?.text)
        assertEquals("Shakes above 60 mph", deleted(b)?.text)
    }

    @Test
    fun deletingTheCallThatLearnedItKeepsTheWordsOfTheLaterCalls() = runTest {
        rewordedTwice()
        assertEquals("Shakes above 70 mph on the highway", deleted(a)?.text)
        assertEquals(null, deleted(b, c))
    }

    @Test
    fun deletingTheCallThatResolvedAnIssueOpensItAgain() = runTest {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Resolve(shake()))
        assertEquals(IssueState.Resolved(b.started), issue().state)
        assertEquals(IssueState.Open, deleted(b)?.state)
    }

    @Test
    fun deletingTheCallThatLearnedAResolvedIssueKeepsItResolved() = runTest {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Resolve(shake()))
        assertEquals(IssueState.Resolved(b.started), deleted(a)?.state)
    }

    @Test
    fun deletingTheResolveUnderALaterRewordOpensTheIssueAndKeepsTheNewWords() = runTest {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Resolve(shake()))
        heard(c, MemoryChange.Replace(shake(), "Shook above 60 mph until the wheels were balanced"))
        assertEquals(IssueState.Resolved(b.started), issue().state)
        val left = deleted(b)
        assertEquals("Shook above 60 mph until the wheels were balanced", left?.text)
        assertEquals(IssueState.Open, left?.state)
    }

    @Test
    fun deletingARewordUnderALaterResolveGoesBackToTheEarlierWordsAndStaysResolved() = runTest {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Replace(shake(), "Shakes above 70 mph"))
        heard(c, MemoryChange.Resolve(shake()))
        val left = deleted(b)
        assertEquals("Shakes above 60 mph", left?.text)
        assertEquals(IssueState.Resolved(c.started), left?.state)
    }

    @Test
    fun aCallThatOnlyMentionedItChangesNothingWhenDeleted() = runTest {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Replace(shake(), "Shakes above 70 mph"))
        heard(c, MemoryChange.Mentioned(shake()))
        assertEquals("Shakes above 70 mph", deleted(c)?.text)
    }

    @Test
    fun aMentionDoesNotKeepARewordFromADeletedCall() = runTest {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Replace(shake(), "Shakes above 70 mph"))
        heard(c, MemoryChange.Mentioned(shake()))
        assertEquals("Shakes above 60 mph", deleted(b)?.text)
    }

    @Test
    fun whenOnlyAMentionIsLeftTheMemoryKeepsTheWordsItHadThenInEitherOrder() = runTest {
        heard(a, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"))
        heard(b, MemoryChange.Replace(shake(), "Shakes above 70 mph"))
        heard(c, MemoryChange.Mentioned(shake()))
        val before = file.text
        assertEquals("Shakes above 70 mph", deleted(a, b)?.text)
        file.text = before
        val again = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {}).apply { load() }
        listOf(b, a).forEach { again.forgetCall(it.started) }
        assertEquals(listOf("Shakes above 70 mph"), again.kept()!!.memories.map { it.text })
    }

    @Test
    fun theWordsOfEachCallSurviveARestart() = runTest {
        rewordedTwice()
        val again = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {}).apply { load() }
        again.forgetCall(c.started)
        assertEquals(listOf("Shakes above 70 mph"), again.kept()!!.memories.map { it.text })
    }
}
