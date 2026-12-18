package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

internal class CallMarksTest : CoordinatedCallTest() {
    private class SpokenCall(
        private val scope: TestScope,
        turns: TurnDetection,
        clips: ClipLibrary = FakeClipLibrary(),
        firstAudioMs: List<Long> = listOf(250),
        perPieceMs: Long = 300,
    ) {
        val marks = RecordedMarks()
        private val clock = TestClock(scope.testScheduler.timeSource)
        val speechToText = FakeSpeechToText(clock)
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(5_000)),
            turns,
            speechToText,
            FakeAnswerer(clock, listOf("You have ", "one code."), perPieceMs = perPieceMs),
            SentenceSpeech(FakeTextToSpeech(clock, firstAudioMs = firstAudioMs), FakeSpeaker(clock), ClipPicker(clips, Random(1)), timer),
            timer,
        )

        fun wordsAt(atMs: Long) = scope.launch {
            delay(atMs - clock.nowMs)
            speechToText.heardSoFar.emit("Wait")
        }
    }

    @Test
    fun aTurnThatStartsWhileOttoThinksLogsTheReplyCutWithTheTextShownButNotYetSpoken() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.UserStarted(),
        )
        val call = SpokenCall(this, turns)
        call.wordsAt(2_650)
        call.coordinator.call()
        assertEquals(listOf(TurnMark.TurnStart(CallState.Listening), TurnMark.TurnStart(CallState.Thinking)), call.marks.all<TurnMark.TurnStart>())
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.TurnStart, shownChars = "You have ".length, spokenChars = 0)), call.marks.all<TurnMark.ReplyCut>())
    }

    @Test
    fun aTurnThatStartsWhileTheGreetingIsFetchedLogsTheGreetingCut() = runTest {
        val unrecorded = FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup)
        val call = SpokenCall(this, ScriptedTurns(400L to TurnEvent.UserStarted()), unrecorded, firstAudioMs = listOf(1_200))
        call.wordsAt(450)
        call.coordinator.call()
        assertEquals(listOf(TurnMark.TurnStart(CallState.PickingUp)), call.marks.all<TurnMark.TurnStart>())
        assertEquals(listOf(TurnMark.GreetingCut(CutReason.TurnStart, shownChars = 0, spokenChars = 0)), call.marks.all<TurnMark.GreetingCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ReplyCut>())
    }

    @Test
    fun aSlowAnswerLogsTheFillerFromTheTurnEnd() = runTest {
        val call = SpokenCall(this, aTurn, clips = FakeClipLibrary.withoutAcks, perPieceMs = 2_000)
        call.coordinator.call()
        assertEquals(listOf(TurnMark.FillerPlayed(SentenceSpeech.FILLER_AFTER_TURN_END_MS.milliseconds)), call.marks.all<TurnMark.FillerPlayed>())
    }

    @Test
    fun aReplyThatFinishedInTimeLogsNoFillerAndIsNotCutByTheNextTurn() = runTest {
        val call = SpokenCall(this, twoTurns)
        call.coordinator.call()
        assertEquals(emptyList(), call.marks.all<TurnMark.FillerPlayed>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ReplyCut>().filter { it.reason != CutReason.HangUp })
        assertEquals(emptyList(), call.marks.all<TurnMark.GreetingCut>())
        assertEquals(listOf(TurnMark.TurnStart(CallState.Listening), TurnMark.TurnStart(CallState.Listening)), call.marks.all<TurnMark.TurnStart>())
    }

    @Test
    fun aBargeInThatDropsTheReplyLogsTheCutAsABargeIn() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted(),
        )
        val call = CoordinatedCall(this, turns, reply = listOf("One.", " Two.", " Three."))
        launch {
            delay(2_650)
            call.speechToText.heardSoFar.emit("Wait")
        }
        call.coordinator.call()
        assertEquals(TurnMark.TurnStart(CallState.Speaking), call.marks.all<TurnMark.TurnStart>().last())
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.BargeIn, shownChars = 4, spokenChars = 4)), call.marks.all<TurnMark.ReplyCut>())
    }

    @Test
    fun typingOverOttoLogsTheCutAsTypedAndNoTurnStart() = runTest {
        val call = CoordinatedCall(this, aTurn)
        launch {
            delay(2_600)
            call.coordinator.type("Is it safe to drive?")
        }
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.Typed, shownChars = 9, spokenChars = 9)), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(listOf(TurnMark.TurnStart(CallState.Listening)), call.marks.all<TurnMark.TurnStart>())
    }

    @Test
    fun aVendorFailureLogsTheApologyWithTheWaitThatFailed() = runTest {
        val failure = VendorFailure(VendorWait.ModelFirstToken, IllegalStateException("server_error"))
        val call = CoordinatedCall(this, aTurn, modelRefusal = failure)
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ApologyPlayed(ApologyReason.Vendor(VendorWait.ModelFirstToken))), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun aWarmUpThatTimesOutLogsTheApology() = runTest {
        val call = CoordinatedCall(this, twoTurns, speechToTextWarmUpMs = listOf(60_000, 500), voice = ScriptedVoice(quiet(16_000)))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ApologyPlayed(ApologyReason.Vendor(VendorWait.WarmUp))), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun theDailyLimitLineLogsAsTheDailyLimitGoodbyeNotAnApology() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(listOf(TurnMark.SaidGoodbye(Goodbye.DailyLimit)), call.marks.all<TurnMark.SaidGoodbye>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }
}
