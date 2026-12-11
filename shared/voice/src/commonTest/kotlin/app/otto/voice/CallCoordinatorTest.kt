package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CallCoordinatorTest {
    private class Call(
        scope: TestScope,
        turns: TurnDetection,
        reply: List<String> = listOf("You have ", "one code."),
        speechToTextWarmUpMs: Long = 500,
        val voice: ScriptedVoice = ScriptedVoice(quiet(3_200)),
    ) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val speechToText = FakeSpeechToText(clock, warmUpMs = speechToTextWarmUpMs)
        val answerer = FakeAnswerer(clock, reply)
        val speechOut = FakeSpeechOut(clock)
        val coordinator = CallCoordinator(
            voice,
            turns,
            speechToText,
            answerer,
            speechOut,
            FakeMemory(),
            TurnTimer(scope.testScheduler.timeSource, marks),
        )
    }

    private val aTurn = ScriptedTurns(1_000L to TurnEvent.UserStarted, 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    @Test
    fun aWholeTurnRoutesTheUsersWordsToTheModelAndTheReplyToSpeech() = runTest {
        val call = Call(this, aTurn)
        call.coordinator.call()
        assertEquals(0L, call.speechOut.pickedUpAtMs)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(FakeMemory().recall(), call.answerer.recalled)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertTrue(call.speechToText.sent.isNotEmpty())
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun ottosReplyStartsTheMomentTheTurnEndsSoAFillerCanCoverTheWait() = runTest {
        val call = Call(this, aTurn)
        call.coordinator.call()
        assertEquals(listOf(2_000L), call.speechOut.speakStartedAtMs)
        assertEquals(2_200L, call.answerer.askedAtMs)
    }

    @Test
    fun hangingUpMidReplyStopsOttoAndEndsTheCall() = runTest {
        val call = Call(this, aTurn)
        val calling = launch { call.coordinator.call() }
        delay(2_600)
        calling.cancelAndJoin()
        assertEquals(1, call.speechOut.stops)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(listOf("You have "), call.speechOut.spoken)
    }

    @Test
    fun aTurnThatEndsWhileThePipelineWarmsUpWaitsForItThenAnswers() = runTest {
        val call = Call(this, ScriptedTurns(100L to TurnEvent.UserStarted, 400L to TurnEvent.UserFinished(TurnEndReason.Early)))
        call.coordinator.call()
        assertEquals(1_100L, call.answerer.askedAtMs)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
    }

    @Test
    fun theCallStateFollowsTheTurn() = runTest {
        val call = Call(this, aTurn)
        val seen = mutableListOf<CallState>()
        launch {
            for (atMs in listOf(500L, 2_100L, 2_400L, 2_600L, 3_000L)) {
                delay(atMs - call.clock.nowMs)
                seen += call.coordinator.state.value
            }
        }
        call.coordinator.call()
        assertEquals(
            listOf(CallState.Listening, CallState.Thinking, CallState.Thinking, CallState.Speaking, CallState.Listening),
            seen,
        )
    }

    @Test
    fun aBargeInStopsOttoAndTheUserStartingAgainDropsTheRestOfTheReply() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted,
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted,
        )
        val call = Call(this, turns, reply = listOf("One.", " Two.", " Three."))
        launch {
            delay(2_700)
            assertEquals(1, call.speechOut.stops)
            assertEquals(CallState.Listening, call.coordinator.state.value)
        }
        call.coordinator.call()
        assertEquals(listOf("One."), call.speechOut.spoken)
    }

    @Test
    fun aWarmUpThatNeverFinishesEndsTheCallWithANamedTimeoutAndAMark() = runTest {
        val call = Call(this, aTurn, speechToTextWarmUpMs = 60_000)
        val timeout = assertFailsWith<VendorTimeout> { call.coordinator.call() }
        assertEquals(VendorWait.WarmUp, timeout.wait)
        val waited = WARM_UP_TIMEOUT_MS.milliseconds
        assertEquals(listOf(TurnMark.TimedOut(VendorWait.WarmUp, waited)), call.marks.all<TurnMark.TimedOut>())
        assertEquals(emptyList(), call.answerer.asked)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun speechToTextGetsTheUsersFirstWordsAtABargeIn() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted,
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted,
        )
        val call = Call(this, turns, voice = ScriptedVoice(quiet(2_304), speech(512), quiet(384)))
        call.coordinator.call()
        assertEquals(16, call.speechWindowsSent())
    }

    @Test
    fun speechToTextGetsWhatTheUserSaysOverThePickupClip() = runTest {
        val turns = ScriptedTurns(1_100L to TurnEvent.UserStarted, 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val call = Call(this, turns, voice = ScriptedVoice(quiet(64), speech(1_024), quiet(2_112)))
        call.coordinator.call()
        assertEquals(32, call.speechWindowsSent())
    }

    private fun Call.speechWindowsSent() = speechToText.sent.count { voice.speechProbability(it) > 0.5f }
}
