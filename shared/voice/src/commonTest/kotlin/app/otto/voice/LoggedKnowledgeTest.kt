package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TimeSource
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull

class LoggedKnowledgeTest {
    private suspend fun logged(answer: KnowledgeLookup, takesMs: Long, lines: MutableList<String>, clock: TimeSource): KnowledgeLookup =
        LoggedKnowledge(FakeVehicleKnowledge(answer, takesMs = takesMs), lines::add, clock).lookUp(m3)

    @Test
    fun aLookupThatCouldNotLoadLogsItsReasonAndNotTheCar() = runTest {
        val lines = mutableListOf<String>()
        logged(KnowledgeLookup.Unavailable("NHTSA did not answer and the backend has no copy"), 3_000, lines, testScheduler.timeSource)
        assertEquals(listOf("known_issues lookup=unavailable ms=3000 reason=NHTSA did not answer and the backend has no copy"), lines)
    }

    @Test
    fun foundNotMatchedAndLoadingLookupsLogTheirOutcome() = runTest {
        val lines = mutableListOf<String>()
        logged(KnowledgeLookup.Found(m3Pack), 400, lines, testScheduler.timeSource)
        logged(KnowledgeLookup.NotMatched, 200, lines, testScheduler.timeSource)
        logged(KnowledgeLookup.Loading, 3_000, lines, testScheduler.timeSource)
        assertEquals(listOf("known_issues lookup=found ms=400", "known_issues lookup=not_matched ms=200", "known_issues lookup=loading ms=3000"), lines)
    }

    @Test
    fun theLookupAnswerPassesThroughUnchanged() = runTest {
        assertEquals(KnowledgeLookup.Found(m3Pack), logged(KnowledgeLookup.Found(m3Pack), 0, mutableListOf(), testScheduler.timeSource))
    }

    @Test
    fun aLookupCutShortByTheToolsWaitLogsATimeout() = runTest {
        val lines = mutableListOf<String>()
        val knowledge = LoggedKnowledge(FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack), takesMs = 20_000), lines::add, testScheduler.timeSource)
        assertEquals(null, withTimeoutOrNull(KnownIssues.WAIT_FOR_LOOKUP) { knowledge.lookUp(m3) })
        assertEquals(listOf("known_issues lookup=timeout ms=${KnownIssues.WAIT_FOR_LOOKUP.inWholeMilliseconds}"), lines)
    }
}
