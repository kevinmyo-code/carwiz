package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class TimeoutRecoveryTest {
    private val marks = RecordedMarks()

    private class Parts(scope: TestScope, marks: RecordedMarks, warmUpMs: List<Long>) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val speechOut = FakeSpeechOut(clock)
        val warmUpsStartedAtMs = mutableListOf<Long>()
        val recovery = TimeoutRecovery(speechOut, TurnTimer(scope.testScheduler.timeSource, marks)) {
            warmUpsStartedAtMs += clock.nowMs
            delay(warmUpMs[(warmUpsStartedAtMs.size - 1) % warmUpMs.size])
        }
    }

    private val answer = flowOf("You have ", "one code.")

    @Test
    fun aTurnWaitsForTheWarmUpThenGetsItsAnswer() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.warmUp(this)
        val said = parts.recovery.answerOnceWarm(this, { "Any codes?" }) { answer }.toList()
        assertEquals(listOf("You have ", "one code."), said)
        assertEquals(900L, parts.clock.nowMs)
        assertEquals(listOf(0L), parts.warmUpsStartedAtMs)
    }

    @Test
    fun aWarmUpThatTimesOutApologisesOnceMarksItAndLeavesTheTurnUnanswered() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(60_000))
        parts.recovery.warmUp(this)
        val said = parts.recovery.answerOnceWarm(this, { "Any codes?" }) { answer }.toList()
        assertEquals(emptyList(), said)
        assertEquals(listOf(WARM_UP_TIMEOUT_MS), parts.speechOut.apologisedAtMs)
        assertEquals(listOf(VendorWait.WarmUp), marks.all<TurnMark.TimedOut>().map { it.wait })
    }

    @Test
    fun theTurnAfterAWarmUpTimeoutWarmsUpAgainAndIsAnswered() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(60_000, 500))
        parts.recovery.warmUp(this)
        parts.recovery.answerOnceWarm(this, { "Any codes?" }) { answer }.toList()
        val said = parts.recovery.answerOnceWarm(this, { "Any codes?" }) { answer }.toList()
        assertEquals(listOf("You have ", "one code."), said)
        assertEquals(listOf(0L, WARM_UP_TIMEOUT_MS), parts.warmUpsStartedAtMs)
    }

    @Test
    fun aTurnDuringAWarmUpSharesItInsteadOfStartingAnother() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.warmUp(this)
        delay(400)
        parts.recovery.answerOnceWarm(this, { "Any codes?" }) { answer }.toList()
        parts.recovery.answerOnceWarm(this, { "Any codes?" }) { answer }.toList()
        assertEquals(listOf(0L), parts.warmUpsStartedAtMs)
    }

    @Test
    fun aVendorTimeoutInAReplyBecomesAnApology() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.apologiseWhenVendorFails {
            delay(3_000)
            throw VendorTimeout(VendorWait.ModelFirstToken)
        }
        assertEquals(listOf(3_000L), parts.speechOut.apologisedAtMs)
    }

    @Test
    fun aVendorFailureInAReplyBecomesAnApology() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.apologiseWhenVendorFails { throw VendorFailure(VendorWait.TextToSpeechFirstAudio, IllegalStateException("refused")) }
        assertEquals(listOf(0L), parts.speechOut.apologisedAtMs)
    }

    @Test
    fun aFailureOutsideAVendorWaitStillFailsLoudly() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        assertFailsWith<IllegalStateException> { parts.recovery.apologiseWhenVendorFails { error("model sent garbage") } }
        assertEquals(emptyList(), parts.speechOut.apologisedAtMs)
    }
}
