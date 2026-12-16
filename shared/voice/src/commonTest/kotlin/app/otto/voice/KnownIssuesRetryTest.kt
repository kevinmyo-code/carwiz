package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class KnownIssuesRetryTest {
    private val lookUp = ModelEvent.ToolCall("look_up_known_issues", emptyMap())
    private val unavailable = KnowledgeLookup.Unavailable("NHTSA did not answer and the backend has no copy")
    private val gapMs = KnownIssues.ASK_AGAIN_AFTER.inWholeMilliseconds

    private class ScriptedKnowledge(private val now: () -> Long, private val answers: List<KnowledgeLookup>, private val takesMs: Long = 0) : VehicleKnowledge {
        val askedAtMs = mutableListOf<Long>()

        override suspend fun lookUp(vehicle: VehicleKey): KnowledgeLookup {
            askedAtMs += now()
            delay(takesMs)
            return answers[minOf(askedAtMs.size, answers.size) - 1]
        }
    }

    private fun TestScope.scripted(vararg answers: KnowledgeLookup, takesMs: Long = 0) = ScriptedKnowledge({ testScheduler.currentTime }, answers.toList(), takesMs)

    private fun TestScope.warmedUp(knowledge: VehicleKnowledge): KnownIssues = KnownIssues(knowledge, testScheduler.timeSource).also { issues ->
        backgroundScope.launch { issues.keepLooking() }
        issues.want(m3Car)
        runCurrent()
    }

    private suspend fun answer(issues: KnownIssues): String =
        OttoTool.answer(lookUp, toolPorts(car = m3Car, issues = issues), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    @Test
    fun recordsStillLoadingAreAskedForAgainAfterTheGapWithinTheSameToolCall() = runTest {
        val knowledge = scripted(KnowledgeLookup.Loading, KnowledgeLookup.Found(m3Pack))
        val issues = warmedUp(knowledge)
        assertTrue(answer(issues).startsWith("Records for the 2011 BMW M3"))
        assertEquals(listOf(0L, gapMs), knowledge.askedAtMs)
    }

    @Test
    fun recordsStillLoadingWhenTheToolStopsWaitingSayOttoIsStillCheckingNeverThatHeCannotCheck() = runTest {
        val issues = warmedUp(scripted(KnowledgeLookup.Loading, takesMs = 3_000))
        val answer = answer(issues)
        assertEquals(
            "Still loading: the records for the 2011 BMW M3 are not here yet. This does not mean the car has no recalls. For " +
                "now, say you are still checking them, and call this again in a moment.",
            answer,
        )
        assertFalse("cannot check" in answer, answer)
    }

    @Test
    fun aToolCallWhileRecordsLoadAsksNoSoonerThanTheGapAfterEachAnswer() = runTest {
        val knowledge = scripted(KnowledgeLookup.Loading, takesMs = 500)
        answer(warmedUp(knowledge))
        assertEquals(listOf(0L, 500 + gapMs, 2 * (500 + gapMs)), knowledge.askedAtMs)
        assertTrue(testScheduler.currentTime <= KnownIssues.WAIT_FOR_LOOKUP.inWholeMilliseconds)
    }

    @Test
    fun recordsThatCouldNotLoadAreAskedForOnceMoreAfterTheGapNotKeptForTheWholeCall() = runTest {
        val knowledge = scripted(unavailable, KnowledgeLookup.Found(m3Pack))
        val issues = warmedUp(knowledge)
        assertTrue(answer(issues).startsWith("Records for the 2011 BMW M3"))
        assertEquals(listOf(0L, gapMs), knowledge.askedAtMs)
    }

    @Test
    fun recordsThatStillCannotLoadAreAskedForOncePerToolCall() = runTest {
        val knowledge = scripted(unavailable)
        val issues = warmedUp(knowledge)
        assertTrue(answer(issues).startsWith("Not available:"))
        advanceTimeBy(10_000)
        assertTrue(answer(issues).startsWith("Not available:"))
        assertEquals(listOf(0L, gapMs, gapMs + 10_000), knowledge.askedAtMs)
    }

    @Test
    fun foundRecordsAreKeptForTheWholeCall() = runTest {
        val knowledge = scripted(KnowledgeLookup.Found(m3Pack))
        val issues = warmedUp(knowledge)
        repeat(2) {
            answer(issues)
            advanceTimeBy(10_000)
        }
        assertEquals(listOf(0L), knowledge.askedAtMs)
    }
}
