package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest

internal class AccountStopTest : CoordinatedCallTest() {
    @Test
    fun aModelTheAccountRefusesEndsTheCallWithTheCannotTalkLineAndNoApologyAndShowsWhy() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = refused(AccountStop.BedrockQuota))
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(listOf<Goodbye>(Goodbye.CannotTalk), call.speechOut.goodbyes)
        assertEquals(otto("Goodbye, cannot_talk."), call.coordinator.transcript.value.untimed().last())
        assertEquals(AccountStop.BedrockQuota, call.coordinator.stop.value)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(listOf(TurnMark.CallStopped(AccountStop.BedrockQuota)), call.marks.all<TurnMark.CallStopped>())
    }

    @Test
    fun aSpeechToTextTheAccountRefusesMidCallEndsTheCallWithTheCannotTalkLineInsteadOfDroppingTheTurn() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextRefusal = refused(AccountStop.CartesiaCredits))
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(listOf<Goodbye>(Goodbye.CannotTalk), call.speechOut.goodbyes)
        assertEquals(otto("Goodbye, cannot_talk."), call.coordinator.transcript.value.untimed().last())
        assertEquals(emptyList(), call.marks.all<TurnMark.TurnDropped>())
        assertEquals(AccountStop.CartesiaCredits, call.coordinator.stop.value)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aWarmUpTheAccountRefusesEndsTheCallBeforeAnyTurnWithTheCannotTalkLineAndNoApology() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextWarmUpRefusal = refused(AccountStop.CartesiaCredits))
        call.coordinator.call()
        assertEquals(emptyList(), call.answerer.asked)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(listOf<Goodbye>(Goodbye.CannotTalk), call.speechOut.goodbyes)
        assertEquals(otto("Goodbye, cannot_talk."), call.coordinator.transcript.value.untimed().last())
        assertEquals(AccountStop.CartesiaCredits, call.coordinator.stop.value)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aPhoneTheAppCheckRefusesHearsTheCannotTalkLine() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = refused(AccountStop.AppUnconfirmed))
        call.coordinator.call()
        assertEquals(listOf<Goodbye>(Goodbye.CannotTalk), call.speechOut.goodbyes)
        assertEquals(AccountStop.AppUnconfirmed, call.coordinator.stop.value)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun theStopShowsWhileOttoStillSaysTheCannotTalkLine() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextWarmUpRefusal = refused(AccountStop.CartesiaCredits))
        val whileHeSaysTheLine = async {
            delay(1_000)
            call.coordinator.state.value to call.coordinator.stop.value
        }
        call.coordinator.call()
        assertEquals(CallState.Speaking to AccountStop.CartesiaCredits, whileHeSaysTheLine.await())
    }

    @Test
    fun aCallThatEndsForAnyOtherReasonShowsNoAccountStop() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(null, call.coordinator.stop.value)
    }

    @Test
    fun theAccountThatStopsACallIsReportedOnceBeforeOttoSaysGoodbye() = runTest {
        val stops = mutableListOf<Pair<AccountStop, List<String>>>()
        lateinit var parts: OttoCallParts
        parts = OttoCallParts(this, AudioMode.ChatOnly, failingRounds = mapOf(0 to refused(AccountStop.BedrockCredits)), accounts = { stops += it to parts.call.transcript.value.map { line -> line.text } })

        parts.call.run(CallAsk.findCause(listOf("P0420")))

        assertEquals(listOf(AccountStop.BedrockCredits to listOf("Help me find the cause of P0420.")), stops)
        assertEquals(AccountStop.BedrockCredits, parts.call.stop.value)
    }

    @Test
    fun theStopIsLoggedWithItsAccountAndReason() {
        val lines = mutableListOf<String>()
        TurnMarkLog { lines += it }.mark(TurnMark.CallStopped(AccountStop.CartesiaCredits))
        assertEquals(listOf("call_stopped account=cartesia reason=credits"), lines)
    }

    private fun refused(stop: AccountStop) = AccountRefused(stop, IllegalStateException("refused"))
}
