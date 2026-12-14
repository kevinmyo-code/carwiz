package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

internal class AppNoticedTurnTest : CoordinatedCallTest() {
    private val allowed = ModelMessage.AppNoticed(SetupReport.PERMISSION_ALLOWED)
    private val heardQuestion = ModelMessage.UserSaid("Any codes on my car?")
    private val aTurnThenQuiet = ScriptedTurns(
        1_000L to TurnEvent.UserStarted(),
        2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        30_000L to TurnEvent.MicCut,
    )

    private fun CoordinatedCall.allowAt(atMs: Long) = scope.launch {
        delay(atMs)
        answerer.owesAppTurn = true
        coordinator.notice(allowed)
    }

    @Test
    fun anAllowWhileOttoIsQuietIsAnsweredAsItsOwnTurn() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.allowAt(10_000)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertEquals(listOf("You have ", "one code.", "You have ", "one code."), call.speechOut.spoken)
    }

    @Test
    fun anAppTurnStartsItsOwnTurnMarkAndIsNotLoggedAsTyped() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.allowAt(10_000)
        call.coordinator.call()
        assertEquals(1, call.marks.all<TurnMark.AppTurn>().size)
        assertTrue(call.marks.all<TurnMark.TypedTurn>().isEmpty())
    }

    @Test
    fun anAllowWithNothingOwedDoesNothing() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        launch {
            delay(10_000)
            call.coordinator.notice(allowed)
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion), call.answerer.turns)
        assertTrue(call.marks.all<TurnMark.AppTurn>().isEmpty())
    }

    @Test
    fun anAllowWhileOttoIsReplyingWaitsForTheReplyToEnd() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.allowAt(2_300)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertEquals(listOf("You have ", "one code.", "You have ", "one code."), call.speechOut.spoken)
        assertTrue(call.answerer.turnsAtMs[1] >= 2_800, "app turn at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun anAllowWhileTheUserIsTalkingLeavesTheConnectToTheirTurn() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.allowAt(1_500)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion), call.answerer.turns)
    }

    @Test
    fun anAllowBetweenTheTurnEndAndItsWordsKeepsTheQuestion() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.allowAt(2_100)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion), call.answerer.turns)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
    }

    @Test
    fun anAllowWhileOttoIsReplyingIsDroppedWhenTheNextTurnCarriedIt() = runTest {
        val call = CoordinatedCall(
            this,
            ScriptedTurns(
                1_000L to TurnEvent.UserStarted(),
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                2_350L to TurnEvent.UserStarted(),
                2_400L to TurnEvent.UserFinished(TurnEndReason.Early),
                30_000L to TurnEvent.MicCut,
            ),
        )
        call.allowAt(2_300)
        call.coordinator.call()
        assertTrue(allowed !in call.answerer.turns, "turns ${call.answerer.turns}")
    }
}
