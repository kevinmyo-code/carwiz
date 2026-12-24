package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest

internal class CallFailureTest : CoordinatedCallTest() {
    @Test
    fun aTurnTheDailyLimitRefusesEndsTheCallWithTheLimitLineAndNoApology() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(FakeSpeechOut.limitLine.words, call.coordinator.transcript.value.last().text)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aSpeechToTextRefusedAtTheDailyLimitMidCallEndsTheCallWithTheLimitLineAndNoApology() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(FakeSpeechOut.limitLine.words, call.coordinator.transcript.value.last().text)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aCallThatBreaksShowsAsDroppedAndStopsOtto() = runTest {
        val call = CoordinatedCall(this, TurnDetection { _, _ -> flow { error("the microphone did not open") } })
        assertFailsWith<IllegalStateException> { call.coordinator.call() }
        assertEquals(CallState.Dropped, call.coordinator.state.value)
        assertEquals(CallBreak.BrokeOff, call.coordinator.broken.value)
        assertEquals(1, call.speechOut.stops)
    }

    @Test
    fun aWarmUpThatTimesOutIsRetriedOnTheNextTurnWhichIsThenAnswered() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextWarmUpMs = listOf(60_000, 500), voice = ScriptedVoice(quiet(16_000)))
        val states = call.stateAt(10_100L)
        call.coordinator.call()
        assertEquals(listOf(WARM_UP_TIMEOUT_MS), call.speechOut.apologisedAtMs)
        val waited = WARM_UP_TIMEOUT_MS.milliseconds
        assertEquals(listOf(TurnMark.TimedOut(VendorWait.WarmUp, waited)), call.marks.all<TurnMark.TimedOut>())
        assertEquals(listOf(CallState.Listening), states)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(13_000L + 900, call.answerer.askedAtMs)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aWarmUpThatTimesOutTwiceInARowApologisesEachTimeAndKeepsListening() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextWarmUpMs = listOf(60_000), voice = ScriptedVoice(quiet(26_000)))
        val states = call.stateAt(10_100L, 23_100L)
        call.coordinator.call()
        val retryTimedOutAtMs = 13_000L + WARM_UP_TIMEOUT_MS
        assertEquals(listOf(WARM_UP_TIMEOUT_MS, retryTimedOutAtMs), call.speechOut.apologisedAtMs)
        val waited = WARM_UP_TIMEOUT_MS.milliseconds
        assertEquals(List(2) { TurnMark.TimedOut(VendorWait.WarmUp, waited) }, call.marks.all<TurnMark.TimedOut>())
        assertEquals(listOf(CallState.Listening, CallState.Listening), states)
        assertEquals(emptyList(), call.answerer.asked)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aModelTimeoutEndsOnlyThatTurnWithAnApologyAndTheNextTurnIsAnswered() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelTimeouts = 1, voice = ScriptedVoice(quiet(16_000)))
        val states = call.stateAt(10_300L)
        call.coordinator.call()
        assertEquals(listOf(2_200L + MODEL_FIRST_TOKEN_TIMEOUT_MS), call.speechOut.apologisedAtMs)
        assertEquals(listOf(CallState.Listening), states)
        assertEquals(listOf("Any codes on my car?", "Any codes on my car?"), call.answerer.asked)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aCallThatHangsUpBeforeItEverConnectsSaysSo() = runTest {
        val call = CoordinatedCall(this, hangsUpAfterAMinute, speechToTextWarmUpMs = listOf(600_000))
        call.coordinator.call()
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(CallBreak.NeverConnected, call.coordinator.broken.value)
    }

    @Test
    fun aCallThatConnectedAndThenHungUpIsNotBroken() = runTest {
        val call = CoordinatedCall(this, hangsUpAfterAMinute)
        call.coordinator.call()
        assertEquals(null, call.coordinator.broken.value)
    }

    private val hangsUpAfterAMinute = TurnDetection { _, _ ->
        flow {
            delay(1.minutes)
            throw OttoHangsUp(Goodbye.Idle)
        }
    }
}
