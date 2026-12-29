package app.otto.graph

import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import app.otto.voice.ReportPost
import app.otto.voice.ReportServer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ReportOutboxTest {
    private val file = Text()
    private val log = mutableListOf<String>()
    private val posts = mutableListOf<Pair<String, Feedback>>()
    private var now = Instant.parse("2026-12-25T09:00:00Z")
    private var answer: suspend () -> ReportPost = { ReportPost.Kept }
    private val froze = Feedback.Problem("The map froze", "The map froze when I turned it.", listOf(listOf("typed_turn")))
    private val idea = Feedback.Suggestion("Show the oil life", "Show the oil life.")

    private fun outbox() = ReportOutbox(
        ReportServer { id, report ->
            posts += id to report
            answer()
        },
        file, { now }, log::add,
    )

    private fun TestScope.running(outbox: ReportOutbox) {
        backgroundScope.launch { outbox.run() }
        runCurrent()
    }

    @Test
    fun aReportTheServerKeepsIsSentAndLeavesNothingOnThePhone() = runTest {
        assertEquals(FeedbackSent.Sent, outbox().send(froze))
        assertEquals("", file.text)
    }

    @Test
    fun aReportWithNoConnectionIsSavedAndGoesOnceItIsBackWithTheSameId() = runTest {
        answer = { ReportPost.NotNow("network") }
        assertEquals(FeedbackSent.Saved, outbox().send(froze))
        val restarted = outbox()
        running(restarted)
        assertEquals(2, posts.size)
        answer = { ReportPost.Kept }
        advanceTimeBy(ReportOutbox.FIRST_PAUSE + 1.seconds)
        assertEquals(listOf<Feedback>(froze, froze, froze), posts.map { it.second })
        assertEquals(1, posts.map { it.first }.distinct().size)
        assertEquals("", file.text)
        advanceTimeBy(1.days)
        assertEquals(3, posts.size)
    }

    @Test
    fun aReportSavedWhileTheOutboxRunsIsTriedAgain() = runTest {
        val outbox = outbox()
        running(outbox)
        answer = { ReportPost.NotNow("network") }
        assertEquals(FeedbackSent.Saved, outbox.send(idea))
        answer = { ReportPost.Kept }
        runCurrent()
        assertEquals(listOf<Feedback>(idea, idea), posts.map { it.second })
        assertEquals("", file.text)
    }

    @Test
    fun aSendThatIsCutOffIsTriedAgainWhileTheAppIsOpenWithTheSameId() = runTest {
        val outbox = outbox()
        running(outbox)
        answer = { awaitCancellation() }
        val sending = launch { outbox.send(froze) }
        advanceTimeBy(1.seconds)
        sending.cancel()
        answer = { ReportPost.Kept }
        advanceTimeBy(1.days)
        assertEquals(2, posts.size)
        assertEquals(1, posts.map { it.first }.distinct().size)
        assertEquals("", file.text)
    }

    @Test
    fun aReportTheServerRefusesIsNotSentAndNotKept() = runTest {
        answer = { ReportPost.Refused("http_400") }
        assertEquals(FeedbackSent.Failed("http_400"), outbox().send(froze))
        assertEquals("", file.text)
    }

    @Test
    fun aServerThatHangsLeavesTheReportSaved() = runTest {
        answer = { awaitCancellation() }
        assertEquals(FeedbackSent.Saved, outbox().send(froze))
        assertTrue("The map froze" in file.text.orEmpty())
    }

    @Test
    fun aPostThatThrowsLeavesTheReportSaved() = runTest {
        answer = { error("no install token") }
        assertEquals(FeedbackSent.Saved, outbox().send(froze))
    }

    @Test
    fun aReportThatCouldNotBeSavedIsNeverCalledSaved() = runTest {
        file.writing = { error("the disk is full") }
        answer = { ReportPost.NotNow("network") }
        assertEquals(FeedbackSent.Failed("network"), outbox().send(froze))
    }

    @Test
    fun aReportOlderThanItIsKeptForIsDroppedUnsent() = runTest {
        answer = { ReportPost.NotNow("network") }
        outbox().send(froze)
        now += ReportOutbox.KEPT_FOR + 1.days
        running(outbox())
        assertEquals(1, posts.size)
        assertEquals("", file.text)
    }

    @Test
    fun aDamagedFileIsLoggedAndTheNextReportIsStillSent() = runTest {
        file.text = "{ not json"
        assertEquals(FeedbackSent.Sent, outbox().send(froze))
        assertTrue(log.any { it.startsWith("unsent reports unreadable") }, "$log")
    }

    @Test
    fun theLogNeverHoldsTheWords() = runTest {
        answer = { ReportPost.NotNow("network") }
        outbox().send(froze)
        running(outbox())
        assertTrue(log.isNotEmpty())
        assertTrue(log.none { "froze" in it }, "$log")
    }
}
