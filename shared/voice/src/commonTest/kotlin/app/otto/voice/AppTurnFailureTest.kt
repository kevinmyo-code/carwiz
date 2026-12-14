package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

internal class AppTurnFailureTest : CoordinatedCallTest() {
    private val noUserTurn = ScriptedTurns(30_000L to TurnEvent.MicCut)

    @Test
    fun aVendorFailureInAnAppTurnPlaysTheAppTurnLine() = runTest {
        val call = CoordinatedCall(this, noUserTurn, modelTimeouts = 1)
        launch {
            delay(10_000)
            call.answerer.owesAppTurn = true
            call.coordinator.notice(ModelMessage.AppNoticed(SetupReport.PERMISSION_ALLOWED))
        }
        call.coordinator.call()
        assertEquals(1, call.answerer.turns.size)
        assertEquals(listOf(TurnAsker.App), call.speechOut.apologisedTo)
    }

    @Test
    fun aVendorFailureInAUserTurnStillPlaysTheApology() = runTest {
        val call = CoordinatedCall(this, aTurn, modelTimeouts = 1)
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(listOf(TurnAsker.User), call.speechOut.apologisedTo)
    }

    @Test
    fun aResayAfterAHoldThatFailsInAnAppTurnPlaysTheAppTurnLine() = runTest {
        val call = heldAndFailedOnResay(noUserTurn, holdAtMs = 10_700) {
            delay(10_000)
            it.answerer.owesAppTurn = true
            it.coordinator.notice(ModelMessage.AppNoticed(SetupReport.PERMISSION_ALLOWED))
        }
        call.coordinator.call()
        assertEquals(2, call.speechOut.speakStartedAtMs.size)
        assertEquals(listOf(TurnAsker.App), call.speechOut.apologisedTo)
    }

    @Test
    fun aResayAfterAHoldThatFailsInAUserTurnStillPlaysTheApology() = runTest {
        val call = heldAndFailedOnResay(aTurn, holdAtMs = 2_700) {}
        call.coordinator.call()
        assertEquals(2, call.speechOut.speakStartedAtMs.size)
        assertEquals(listOf(TurnAsker.User), call.speechOut.apologisedTo)
    }

    private fun TestScope.heldAndFailedOnResay(turns: TurnDetection, holdAtMs: Long, start: suspend (CoordinatedCall) -> Unit): CoordinatedCall {
        val call = CoordinatedCall(this, turns, reply = listOf("One.", " Two.", " Three."), sentenceAudio = 1.seconds, failingSpeaks = setOf(1))
        launch {
            start(call)
            delay(holdAtMs - call.clock.nowMs)
            call.coordinator.hold()
            delay(500)
            call.coordinator.resume()
        }
        return call
    }
}
