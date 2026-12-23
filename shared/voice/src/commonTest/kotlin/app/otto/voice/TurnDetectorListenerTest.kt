package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class TurnDetectorListenerTest {
    private val marks = RecordedMarks()
    private val spoken = mutableListOf<AudioWindow>()

    private suspend fun TestScope.heard(voice: ScriptedVoice, listener: TurnListener?, model: TurnEndModel = FakeTurnEndModel(), playing: () -> Boolean = { false }): List<TurnEvent> =
        TurnDetector(voice, model, TurnTimer(testScheduler.timeSource, marks), listener = listener)
            .events(voice.windows().onEach { spoken += it }, playing).toList()

    @Test
    fun aListenerThatHearsTheEndMarksThePauseAfter64MsWithItsScore() = runTest {
        val events = heard(ScriptedVoice(speech(640), quiet(1_000)), FakeTurnListener(score = 0.42f, takesMs = 3))
        assertEquals(listOf(TurnEvent.UserStarted(), TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)), events)
        assertEquals(listOf(TurnMark.TurnOver(0.42f, 64.milliseconds, 3.milliseconds)), marks.all<TurnMark.TurnOver>())
    }

    @Test
    fun speakingAgainAfterAnEarlyPauseIsPassedOn() = runTest {
        val events = heard(ScriptedVoice(speech(640), quiet(96), speech(320), quiet(1_000)), FakeTurnListener())
        assertEquals(listOf(TurnEvent.UserStarted(), TurnEvent.UserPaused, TurnEvent.UserKeptTalking, TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)), events)
    }

    @Test
    fun aListenerThatHearsMoreComingHoldsATurnThatSmartTurnCallsFinished() = runTest {
        val events = heard(ScriptedVoice(speech(1_600), quiet(3_000)), FakeTurnListener(score = 0.01f))
        assertEquals(TurnEvent.UserFinished(TurnEndReason.Cap), events.last())
        assertEquals(192.milliseconds, marks.all<TurnMark.TurnOver>().single().silence)
    }

    @Test
    fun eachTurnIsHeardAfreshFromTheMomentBeforeItStartedWithNoWindowLostOrRepeated() = runTest {
        val listener = FakeTurnListener()
        heard(ScriptedVoice(quiet(320), speech(640), quiet(1_000), speech(320), quiet(1_000)), listener)
        assertEquals(2, listener.turns.size)
        for (turn in listener.turns) {
            val from = spoken.indexOf(turn.first())
            assertEquals(spoken.subList(from, from + turn.size), turn)
        }
        assertTrue(spoken.indexOf(listener.turns[0].last()) < spoken.indexOf(listener.turns[1].first()))
        assertTrue(listener.turns[0].takeWhile { ScriptedVoice().probabilityOf(it) < EndOfTurnPolicy.START_PROB }.size * AudioWindow.MS >= 200)
    }

    @Test
    fun aTurnTheGateStartsIsHeardWithNoWindowLostOrRepeated() = runTest {
        val listener = FakeTurnListener()
        heard(ScriptedVoice(echo(3_200), speech(640, level = 25_000), quiet(1_000)), listener, playing = { testScheduler.currentTime < 3_200 })
        val turn = listener.turns.single()
        val from = spoken.indexOf(turn.first())
        assertEquals(spoken.subList(from, from + turn.size), turn)
    }

    @Test
    fun aFailingListenerIsMarkedOnceAndEveryTurnEndsAsItDoesWithoutOne() = runTest {
        fun voice() = ScriptedVoice(speech(640), quiet(1_000), speech(640), quiet(1_000))
        val withoutOne = heard(voice(), listener = null)
        val expected = marks.marks.toList()
        marks.marks.clear()
        assertEquals(withoutOne, heard(voice(), FakeTurnListener(fails = true)))
        assertEquals(listOf(TurnMark.TurnListenerFailed("IllegalStateException: listener failed")), marks.all<TurnMark.TurnListenerFailed>())
        assertEquals(expected, marks.marks.filter { it !is TurnMark.TurnListenerFailed })
    }

    @Test
    fun aTurnThatStartsBeforeTheListenerHasLoadedEndsWithoutItAndTheNextTurnUsesIt() = runTest {
        heard(ScriptedVoice(speech(640), quiet(1_000), speech(640), quiet(1_000)), FakeTurnListener(loaded = { turn -> turn > 1 }))
        assertEquals(2, marks.all<TurnMark.EndOfTurn>().size)
        assertEquals(64.milliseconds, marks.all<TurnMark.TurnOver>().single().silence)
        assertTrue(marks.marks.indexOfFirst { it is TurnMark.EndOfTurn } < marks.marks.indexOfFirst { it is TurnMark.TurnOver })
    }

    @Test
    fun hangingUpWhileTheListenerWorksIsNotAFailure() = runTest {
        val call = launch { heard(ScriptedVoice(speech(640), quiet(1_000)), FakeTurnListener(takesMs = 60_000)) }
        advanceTimeBy(1_000)
        call.cancelAndJoin()
        assertEquals(emptyList(), marks.marks)
    }
}
