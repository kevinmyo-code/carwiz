package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class TimeoutRecoveryTest {
    private val marks = RecordedMarks()

    private class Parts(scope: TestScope, marks: RecordedMarks, warmUpMs: List<Long>, failedWarmUps: Int = 0) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val speechOut = FakeSpeechOut(clock)
        val warmUpsStartedAtMs = mutableListOf<Long>()
        val recovery = TimeoutRecovery(speechOut, TurnTimer(scope.testScheduler.timeSource, marks)) {
            warmUpsStartedAtMs += clock.nowMs
            if (warmUpsStartedAtMs.size <= failedWarmUps) throw IllegalStateException("no signal")
            delay(warmUpMs[(warmUpsStartedAtMs.size - 1) % warmUpMs.size])
        }
    }

    private val answer = replyOf("You have ", "one code.")

    @Test
    fun aTurnWaitsForTheWarmUpThenGetsItsAnswer() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.warmUp(this)
        val said = parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        assertEquals(listOf("You have ", "one code."), said)
        assertEquals(900L, parts.clock.nowMs)
        assertEquals(listOf(0L), parts.warmUpsStartedAtMs)
    }

    @Test
    fun aWarmUpThatTimesOutApologisesOnceMarksItAndLeavesTheTurnUnanswered() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(60_000))
        parts.recovery.warmUp(this)
        val said = parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        assertEquals(emptyList(), said)
        assertEquals(listOf(WARM_UP_TIMEOUT_MS), parts.speechOut.apologisedAtMs)
        assertEquals(listOf(VendorWait.WarmUp), marks.all<TurnMark.TimedOut>().map { it.wait })
    }

    @Test
    fun theTurnAfterAWarmUpTimeoutWarmsUpAgainAndIsAnswered() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(60_000, 500))
        parts.recovery.warmUp(this)
        parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        val said = parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        assertEquals(listOf("You have ", "one code."), said)
        assertEquals(listOf(0L, WARM_UP_TIMEOUT_MS), parts.warmUpsStartedAtMs)
    }

    @Test
    fun anAppTurnWhoseWarmUpAgainFailsPlaysTheAppTurnLine() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(60_000))
        parts.recovery.warmUp(this)
        parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        parts.recovery.answerOnceWarm(this, TurnAsker.App, { "allowed" }) { answer }.words()
        assertEquals(listOf(TurnAsker.User, TurnAsker.App), parts.speechOut.apologisedTo)
    }

    @Test
    fun aTurnDuringAWarmUpSharesItInsteadOfStartingAnother() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.warmUp(this)
        delay(400)
        parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        assertEquals(listOf(0L), parts.warmUpsStartedAtMs)
    }

    @Test
    fun aStartThatFailsIsTriedAgainWithNoApologyAndAnswersTheTurnThatWaited() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900), failedWarmUps = 2)
        parts.recovery.warmUp(this)
        val said = parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        assertEquals(listOf("You have ", "one code."), said)
        assertEquals(listOf(0L, 500L, 2_100L), parts.warmUpsStartedAtMs)
        assertEquals(emptyList(), parts.speechOut.apologisedAtMs)
    }

    @Test
    fun aStartThatFailsFourTimesApologisesOnceAndTheNextTurnTriesOnceMore() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900), failedWarmUps = 5)
        parts.recovery.warmUp(this).await()
        assertEquals(listOf(4_200L), parts.speechOut.apologisedAtMs)
        delay(800)
        parts.recovery.answerOnceWarm(this, TurnAsker.User, { "Any codes?" }) { answer }.words()
        assertEquals(listOf(0L, 500L, 2_100L, 4_200L, 5_000L), parts.warmUpsStartedAtMs)
        assertEquals(listOf(4_200L, 5_000L), parts.speechOut.apologisedAtMs)
    }

    @Test
    fun aVendorTimeoutInAReplyBecomesAnApology() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.apologiseWhenVendorFails(TurnAsker.User) {
            delay(3_000)
            throw VendorTimeout(VendorWait.ModelFirstToken)
        }
        assertEquals(listOf(3_000L), parts.speechOut.apologisedAtMs)
    }

    @Test
    fun aVendorFailureInAReplyBecomesAnApology() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        parts.recovery.apologiseWhenVendorFails(TurnAsker.User) { throw VendorFailure(VendorWait.TextToSpeechFirstAudio, IllegalStateException("refused")) }
        assertEquals(listOf(0L), parts.speechOut.apologisedAtMs)
    }

    @Test
    fun aFailureOutsideAVendorWaitStillFailsLoudly() = runTest {
        val parts = Parts(this, marks, warmUpMs = listOf(900))
        assertFailsWith<IllegalStateException> { parts.recovery.apologiseWhenVendorFails(TurnAsker.User) { error("model sent garbage") } }
        assertEquals(emptyList(), parts.speechOut.apologisedAtMs)
    }
}
