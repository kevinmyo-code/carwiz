package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class TurnDetectorTest {
    private val marks = RecordedMarks()

    private suspend fun TestScope.heard(voice: ScriptedVoice, model: TurnEndModel, playing: () -> Boolean = { false }): List<TurnEvent> {
        val detector = TurnDetector(voice, model, TurnTimer(testScheduler.timeSource, marks))
        return detector.events(voice.windows(), playing).toList()
    }

    @Test
    fun aClearFinishedScoreEndsTheTurnEarlyAndMarksIt() = runTest {
        val events = heard(ScriptedVoice(quiet(320), speech(640), quiet(1_000)), FakeTurnEndModel())
        assertEquals(listOf(TurnEvent.UserStarted, TurnEvent.UserFinished(TurnEndReason.Early)), events)
        assertEquals(listOf(TurnMark.EndOfTurn(TurnEndReason.Early, 320.milliseconds)), marks.all<TurnMark.EndOfTurn>())
    }

    @Test
    fun anUnfinishedScoreHoldsTheTurnPastTheBaseWait() = runTest {
        val events = heard(ScriptedVoice(speech(640), quiet(3_000)), FakeTurnEndModel(score = 0.1f))
        assertEquals(TurnEvent.UserFinished(TurnEndReason.Cap), events.last())
        assertTrue(marks.all<TurnMark.EndOfTurn>().single().afterLastWord > EndOfTurnPolicy.BASE_MS.milliseconds)
    }

    @Test
    fun theTurnEndModelHearsTheMomentBeforeTheUserStarted() = runTest {
        val voice = ScriptedVoice(quiet(320), speech(640), quiet(1_000))
        val model = FakeTurnEndModel()
        heard(voice, model)
        val before = model.lastTurn.takeWhile { voice.probabilityOf(it) < EndOfTurnPolicy.START_PROB }
        assertTrue(before.size * AudioWindow.MS >= 200)
    }

    @Test
    fun aFailingSmartTurnIsMarkedWithItsCauseThenFallsBackToSilence() = runTest {
        val events = heard(ScriptedVoice(speech(640), quiet(1_000)), FakeTurnEndModel(fails = true))
        assertEquals(TurnEvent.UserFinished(TurnEndReason.Fallback), events.last())
        assertEquals(
            listOf(
                TurnMark.TurnEndCheckFailed("IllegalStateException: smart turn failed"),
                TurnMark.EndOfTurn(TurnEndReason.Fallback, 704.milliseconds),
            ),
            marks.marks,
        )
    }

    @Test
    fun afterAFailedCheckTheCallStopsAskingTheModelAndLaterTurnsEndOnSilence() = runTest {
        val model = FakeTurnEndModel(fails = true)
        val events = heard(ScriptedVoice(speech(640), quiet(1_000), speech(640), quiet(1_000)), model)
        assertEquals(1, model.checks)
        assertEquals(listOf(TurnEndReason.Fallback, TurnEndReason.Fallback), events.filterIsInstance<TurnEvent.UserFinished>().map { it.reason })
        assertEquals(1, marks.all<TurnMark.TurnEndCheckFailed>().size)
    }

    @Test
    fun ottosOwnEchoNeverStartsAUserTurn() = runTest {
        val events = heard(ScriptedVoice(Heard(3_200, 0.9f, 4_000)), FakeTurnEndModel(), playing = { true })
        assertEquals(emptyList(), events)
    }

    @Test
    fun theUserTalkingOverOttoAfterTheEchoWarmUpBargesIn() = runTest {
        val events = heard(ScriptedVoice(echo(3_200), speech(320, level = 25_000)), FakeTurnEndModel(), playing = { true })
        assertEquals(listOf(TurnEvent.BargeIn, TurnEvent.UserStarted), events)
    }

    @Test
    fun theUserTalkingOverThePickupClipIsIgnoredWhileTheEchoCancellerWarmsUp() = runTest {
        val events = heard(ScriptedVoice(speech(320, level = 25_000)), FakeTurnEndModel(), playing = { true })
        assertEquals(emptyList(), events)
    }

    @Test
    fun aMicCutJustAfterSpeechEndsTheTurnAsMutedAndTheNextTurnStartsFresh() = runTest {
        val detector = TurnDetector(ScriptedVoice(), FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks), micCuts = flow {
            delay(1_120)
            emit(Unit)
        })
        val windows = flow {
            emitAll(ScriptedVoice(quiet(320), speech(640)).windows())
            delay(1_000)
            emitAll(ScriptedVoice(speech(640), quiet(1_000)).windows())
        }
        val events = detector.events(windows) { false }.toList()
        assertEquals(
            listOf(TurnEvent.UserStarted, TurnEvent.UserFinished(TurnEndReason.Muted), TurnEvent.MicCut, TurnEvent.UserStarted, TurnEvent.UserFinished(TurnEndReason.Early)),
            events,
        )
        assertEquals(TurnMark.EndOfTurn(TurnEndReason.Muted, 0.milliseconds), marks.all<TurnMark.EndOfTurn>().first())
    }

    @Test
    fun aMicCutWithNoTurnOpenEndsNoTurnButIsStillPassedOn() = runTest {
        val detector = TurnDetector(ScriptedVoice(), FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks), micCuts = flow {
            delay(500)
            emit(Unit)
        })
        val events = detector.events(ScriptedVoice(quiet(1_000), speech(640), quiet(1_000)).windows()) { false }.toList()
        assertEquals(listOf(TurnEvent.MicCut, TurnEvent.UserStarted, TurnEvent.UserFinished(TurnEndReason.Early)), events)
    }
}
