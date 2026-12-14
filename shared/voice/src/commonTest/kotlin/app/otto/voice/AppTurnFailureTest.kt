package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
}
