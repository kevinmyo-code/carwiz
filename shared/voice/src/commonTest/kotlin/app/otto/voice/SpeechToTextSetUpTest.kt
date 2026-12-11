package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SpeechToTextSetUpTest {
    private class Call(scope: TestScope, turns: TurnDetection, heard: List<String> = listOf("Any codes on my car?")) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val answerer = FakeAnswerer(clock, listOf("You have one code."))
        val speechOut = FakeSpeechOut(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(20_000)),
            turns,
            SlowSetUpSpeechToText(setUpMs = 6_000, heard = heard),
            answerer,
            speechOut,
            FakeMemory(),
            TurnTimer(scope.testScheduler.timeSource, marks),
        )
    }

    @Test
    fun theFinalTextLimitStartsOnlyOnceSpeechToTextIsSetUp() = runTest {
        val call = Call(this, ScriptedTurns(1_000L to TurnEvent.UserStarted, 2_000L to TurnEvent.UserFinished(TurnEndReason.Early)))
        call.coordinator.call()
        assertEquals(emptyList(), call.marks.all<TurnMark.TimedOut>())
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
    }

    @Test
    fun aTurnTheUserResumesBeforeSpeechToTextIsSetUpGetsNoApology() = runTest {
        val call = Call(
            this,
            ScriptedTurns(
                1_000L to TurnEvent.UserStarted,
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                2_500L to TurnEvent.UserStarted,
                8_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            ),
            heard = listOf("Any codes", "on my car?"),
        )
        call.coordinator.call()
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
    }
}
