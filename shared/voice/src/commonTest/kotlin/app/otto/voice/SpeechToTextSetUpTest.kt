package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SpeechToTextSetUpTest {
    private class Call(
        scope: TestScope,
        turns: TurnDetection,
        setUpMs: Long = 4_500,
        finalTextMs: Long = 200,
        heard: List<String> = listOf("Any codes on my car?"),
    ) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val answerer = FakeAnswerer(clock, listOf("You have one code."))
        val speechOut = FakeSpeechOut(clock)
        val speechToText = SlowSetUpSpeechToText(clock, setUpMs = setUpMs, finalTextMs = finalTextMs, heard = heard)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(20_000)),
            turns,
            speechToText,
            answerer,
            speechOut,
            FakeMemory(),
            TurnTimer(scope.testScheduler.timeSource, marks),
        )
    }

    private val aTurn = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    @Test
    fun theFinalTextLimitStartsOnlyOnceSpeechToTextIsSetUp() = runTest {
        val call = Call(this, aTurn, finalTextMs = 1_000)
        call.coordinator.call()
        assertEquals(emptyList(), call.marks.all<TurnMark.TimedOut>())
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
    }

    @Test
    fun theWaitForSpeechToTextSetUpIsLogged() = runTest {
        val call = Call(this, aTurn)
        call.coordinator.call()
        assertEquals(listOf(TurnMark.SpeechToTextSetUpWait(2_500.milliseconds)), call.marks.all<TurnMark.SpeechToTextSetUpWait>())
    }

    @Test
    fun aSetUpThatHangsGetsAnApologyAtTheSetUpLimitAfterTheUserStops() = runTest {
        val call = Call(this, aTurn, setUpMs = 60_000)
        call.coordinator.call()
        val limit = SPEECH_TO_TEXT_SET_UP_TIMEOUT_MS
        assertEquals(2_000L + limit, call.speechOut.apologisedAtMs.first())
        assertEquals(TurnMark.TimedOut(VendorWait.SpeechToTextSetUp, limit.milliseconds), call.marks.all<TurnMark.TimedOut>().first())
        assertEquals(2_000L + limit, call.speechToText.closedAtMs.first())
        assertEquals(emptyList(), call.answerer.asked)
    }

    @Test
    fun aTurnTheUserResumesBeforeSpeechToTextIsSetUpGetsNoApology() = runTest {
        val call = Call(
            this,
            ScriptedTurns(
                1_000L to TurnEvent.UserStarted(),
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                2_500L to TurnEvent.UserStarted(),
                8_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            ),
            heard = listOf("Any codes", "on my car?"),
        )
        call.coordinator.call()
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
    }
}
