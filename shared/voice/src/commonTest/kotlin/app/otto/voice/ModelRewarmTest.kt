package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ModelRewarmTest {
    private val marks = RecordedMarks()

    private lateinit var speechOut: FakeSpeechOut

    private fun TestScope.rewarm(refusal: Exception? = null): ModelRewarm {
        val clock = TestClock(testScheduler.timeSource)
        val answerer = FakeAnswerer(clock, reply = emptyList(), warmUpMs = WARM_UP_MS, warmUpRefusal = refusal)
        speechOut = FakeSpeechOut(clock)
        return ModelRewarm(answerer, speechOut, TurnTimer(testScheduler.timeSource, marks))
    }

    @Test
    fun aTurnAfterThirtyQuietSecondsWarmsTheModelAgainAndLogsHowLongItTook() = runTest {
        val rewarm = rewarm()
        delay(31.seconds)
        rewarm.turnStarted(this)
        delay(1.seconds)
        assertEquals(listOf<TurnMark>(TurnMark.ModelRewarmed(31.seconds, WARM_UP_MS.milliseconds)), marks.marks)
    }

    @Test
    fun theVoiceIsWarmedAgainWithTheModel() = runTest {
        val rewarm = rewarm()
        delay(31.seconds)
        rewarm.turnStarted(this)
        delay(1.seconds)
        assertEquals(1, speechOut.warmUps)
    }

    @Test
    fun turnsLessThanThirtySecondsApartLeaveTheWarmConnectionAlone() = runTest {
        val rewarm = rewarm()
        delay(20.seconds)
        rewarm.turnStarted(this)
        delay(25.seconds)
        rewarm.turnStarted(this)
        delay(1.seconds)
        assertEquals(emptyList<TurnMark>(), marks.marks)
    }

    @Test
    fun aRewarmThatFailsIsLoggedAndLeavesTheTurnToItsOwnRequest() = runTest {
        val rewarm = rewarm(refusal = IllegalStateException("no network"))
        delay(40.seconds)
        rewarm.turnStarted(this)
        delay(1.seconds)
        assertEquals(listOf<TurnMark>(TurnMark.ModelRewarmFailed(40.seconds, "IllegalStateException")), marks.marks)
    }

    private companion object {
        const val WARM_UP_MS = 150L
    }
}
