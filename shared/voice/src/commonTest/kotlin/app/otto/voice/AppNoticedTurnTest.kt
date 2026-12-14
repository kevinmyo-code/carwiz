package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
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

    private val noiseTurn = ScriptedTurns(
        1_000L to TurnEvent.UserStarted(),
        2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        5_000L to TurnEvent.UserStarted(),
        6_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        30_000L to TurnEvent.MicCut,
    )

    private val laterTurn = ScriptedTurns(
        5_000L to TurnEvent.UserStarted(),
        6_000L to TurnEvent.UserFinished(TurnEndReason.Early),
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
    fun anAppTurnAfterADroppedUserTurnTimesNothingFromThatTurn() = runTest {
        val call = CoordinatedCall(this, noiseTurn, heard = listOf("Any codes on my car?", ""))
        launch {
            delay(6_000)
            call.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        }
        call.allowAt(8_000)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertEquals(emptyList(), call.marks.all<TurnMark.ModelRequest>())
    }

    @Test
    fun anAllowDuringATurnThatHearsNothingIsAnsweredOnceTheTurnIsDropped() = runTest {
        val call = CoordinatedCall(this, noiseTurn, heard = listOf("Any codes on my car?", ""))
        call.allowAt(5_500)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] in 6_000L..7_000L, "app turn at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun anAllowDuringABlipThatIsLetGoIsAnsweredOnceOttoFinishesPlaying() = runTest {
        val call = CoordinatedCall(
            this,
            ScriptedTurns(
                1_000L to TurnEvent.UserStarted(),
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                3_000L to TurnEvent.UserStarted(),
                3_400L to TurnEvent.UserFinished(TurnEndReason.Early),
                30_000L to TurnEvent.MicCut,
            ),
            heard = listOf("Any codes on my car?", ""),
            sentenceAudio = 2_000.milliseconds,
            replyAudioPlays = true,
        )
        call.allowAt(3_200)
        call.coordinator.call()
        assertEquals(listOf(TurnMark.TurnLetGo(WordsMissing.NoWords)), call.marks.all<TurnMark.TurnLetGo>())
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 4_800, "app turn at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun anAllowDuringAHoldIsAnsweredWhenTheCallResumes() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        launch {
            delay(5_000)
            call.coordinator.hold()
            delay(500)
            call.answerer.owesAppTurn = true
            call.coordinator.notice(allowed)
            delay(1_500)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 7_000, "app turn at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun anAllowWhileOttosLastWordsStillPlayWaitsForThemAndStopsNothing() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet, sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.allowAt(3_000)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 4_800, "app turn at ${call.answerer.turnsAtMs}")
        assertTrue(call.speechOut.stoppedAtMs.none { it < 4_800 }, "stopped at ${call.speechOut.stoppedAtMs}")
    }

    @Test
    fun twoSendsOfTheSameAllowAtTheReplysEndGiveOneAppTurn() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.answerer.appTurnStopsAgain = true
        call.allowAt(2_300)
        call.coordinator.call()
        assertEquals(1, call.answerer.turns.count { it == allowed }, "turns ${call.answerer.turns}")
    }

    @Test
    fun anAllowWhilePlaybackOutlastsItsEstimateWaitsWithoutSpinning() = runTest {
        val call = CoordinatedCall(this, laterTurn, playingAfterFinishMs = 500)
        call.allowAt(100)
        call.coordinator.call()
        assertEquals(listOf(allowed, heardQuestion), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[0] >= 1_300, "app turn at ${call.answerer.turnsAtMs}")
        assertTrue(call.answerer.owedChecks < 10, "owed checks ${call.answerer.owedChecks}")
    }

    @Test
    fun anAllowDuringANoiseTurnInSilenceIsAnsweredWhenTheTurnIsDropped() = runTest {
        val call = CoordinatedCall(
            this,
            ScriptedTurns(
                1_000L to TurnEvent.UserStarted(),
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                8_000L to TurnEvent.UserStarted(),
                9_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                30_000L to TurnEvent.MicCut,
            ),
            heard = listOf("Any codes on my car?", ""),
        )
        call.allowAt(8_500)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(heardQuestion, allowed), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] in 9_000L..10_000L, "app turn at ${call.answerer.turnsAtMs}")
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
