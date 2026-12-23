package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

internal class InjectedTurnTest : CoordinatedCallTest() {
    private class TimedCall(scope: TestScope, turns: (TurnTimer) -> TurnDetection) {
        val marks = RecordedMarks()
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val answerer = FakeAnswerer(clock, listOf("You have ", "one code."), requested = timer::modelRequested)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(6_000)),
            turns(timer),
            FakeSpeechToText(clock, heard = listOf(QUESTION)),
            answerer,
            SentenceSpeech(FakeTextToSpeech(clock, firstAudioMs = listOf(250)), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )

        fun timingMarks() = marks.marks.filter { it is TurnMark.TurnStart || it is TurnMark.EndOfTurn || it is TurnMark.ModelRequest || it is TurnMark.FirstAudio }
    }

    private fun TestScope.spokenCall() = TimedCall(this) { timer ->
        TurnDetection { windows, playing ->
            aTurn.events(windows, playing).onEach { if (it is TurnEvent.UserFinished) timer.turnEnded(it.reason, Duration.ZERO) }
        }
    }

    private fun TestScope.injectedCall() = TimedCall(this) { ScriptedTurns() }.also { call ->
        launch {
            delay(2_000)
            call.coordinator.inject(QUESTION)
        }
    }

    @Test
    fun anInjectedTurnReachesTheModelAsTheSameUserTurnASpokenFinalTranscriptDoes() = runTest {
        val spoken = spokenCall()
        val injected = injectedCall()
        launch { spoken.coordinator.call() }
        injected.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(ModelMessage.UserSaid(QUESTION)), injected.answerer.turns)
        assertEquals(spoken.answerer.turns, injected.answerer.turns)
        assertEquals(spoken.coordinator.transcript.value.untimed(), injected.coordinator.transcript.value.untimed())
    }

    @Test
    fun anInjectedTurnLogsTheSameTimingMarksAsASpokenTurnMarkedAsInjected() = runTest {
        val spoken = spokenCall()
        val injected = injectedCall()
        launch { spoken.coordinator.call() }
        injected.coordinator.call()
        assertEquals(spoken.timingMarks().map { it::class }, injected.timingMarks().map { it::class })
        assertEquals(
            listOf(
                TurnMark.TurnStart(CallState.Listening, TurnStartVia.Injected),
                TurnMark.EndOfTurn(TurnEndReason.Injected, Duration.ZERO),
                TurnMark.ModelRequest(Duration.ZERO),
                TurnMark.FirstAudio(850.milliseconds, behindSound = Duration.ZERO),
            ),
            injected.timingMarks(),
        )
    }

    @Test
    fun anInjectedTurnWhileOttoThinksCutsTheReplyAsASpokenTurnWould() = runTest {
        val call = TimedCall(this) { aTurn }
        launch {
            delay(2_600)
            call.coordinator.inject(QUESTION)
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(ModelMessage.UserSaid(QUESTION), ModelMessage.UserSaid(QUESTION)), call.answerer.turns)
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.TurnStart, shownChars = 9, spokenChars = 0)), call.marks.all<TurnMark.ReplyCut>())
    }

    @Test
    fun blankInjectedWordsAreRefused() = runTest {
        val call = TimedCall(this) { ScriptedTurns() }
        assertFailsWith<IllegalArgumentException> { call.coordinator.inject("  ") }
    }

    private companion object {
        const val QUESTION = "What's wrong with my car?"
    }
}
