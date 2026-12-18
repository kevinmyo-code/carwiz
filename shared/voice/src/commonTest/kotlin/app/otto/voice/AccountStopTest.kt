package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

internal class AccountStopTest : CoordinatedCallTest() {
    @Test
    fun aModelTheAccountRefusesEndsTheCallWithNoApologyAndShowsWhy() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = refused(AccountStop.BedrockQuota))
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(AccountStop.BedrockQuota, call.coordinator.stop.value)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(listOf(TurnMark.CallStopped(AccountStop.BedrockQuota)), call.marks.all<TurnMark.CallStopped>())
    }

    @Test
    fun aSpeechToTextTheAccountRefusesMidCallEndsTheCallInsteadOfDroppingTheTurn() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextRefusal = refused(AccountStop.CartesiaCredits))
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(emptyList(), call.marks.all<TurnMark.TurnDropped>())
        assertEquals(AccountStop.CartesiaCredits, call.coordinator.stop.value)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aWarmUpTheAccountRefusesEndsTheCallBeforeAnyTurnWithNoApology() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextWarmUpRefusal = refused(AccountStop.CartesiaCredits))
        call.coordinator.call()
        assertEquals(emptyList(), call.answerer.asked)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(AccountStop.CartesiaCredits, call.coordinator.stop.value)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aCallThatEndsForAnyOtherReasonShowsNoAccountStop() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(null, call.coordinator.stop.value)
    }

    @Test
    fun theStopIsLoggedWithItsAccountAndReason() {
        val lines = mutableListOf<String>()
        TurnMarkLog { lines += it }.mark(TurnMark.CallStopped(AccountStop.CartesiaCredits))
        assertEquals(listOf("call_stopped account=cartesia reason=credits"), lines)
    }

    private fun refused(stop: AccountStop) = AccountRefused(stop, IllegalStateException("refused"))
}
