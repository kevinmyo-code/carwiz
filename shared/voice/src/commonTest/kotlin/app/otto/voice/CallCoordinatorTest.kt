package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CallCoordinatorTest {
    private class Call(
        val scope: TestScope,
        turns: TurnDetection,
        reply: List<String> = listOf("You have ", "one code."),
        speechToTextWarmUpMs: List<Long> = listOf(500),
        modelTimeouts: Int = 0,
        modelRefusal: Exception? = null,
        speechToTextRefusal: Exception? = null,
        val voice: ScriptedVoice = ScriptedVoice(quiet(3_200)),
    ) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val speechToText = FakeSpeechToText(clock, warmUpMs = speechToTextWarmUpMs, turnRefusal = speechToTextRefusal, refusedFromTurn = 1)
        val answerer = FakeAnswerer(clock, reply, timeouts = modelTimeouts, refusal = modelRefusal)
        val speechOut = FakeSpeechOut(clock)
        val coordinator = CallCoordinator(
            voice,
            turns,
            speechToText,
            answerer,
            speechOut,
            FakeMemory(),
            TurnTimer(scope.testScheduler.timeSource, marks),
        )
    }

    private val aTurn = ScriptedTurns(1_000L to TurnEvent.UserStarted, 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    private val twoTurns = ScriptedTurns(
        1_000L to TurnEvent.UserStarted,
        2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        12_000L to TurnEvent.UserStarted,
        13_000L to TurnEvent.UserFinished(TurnEndReason.Early),
    )

    @Test
    fun aTurnTheDailyLimitRefusesEndsTheCallWithTheLimitLineAndNoApology() = runTest {
        val call = Call(this, twoTurns, modelRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(FakeSpeechOut.limitLine.words, call.coordinator.transcript.value.last().text)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aSpeechToTextRefusedAtTheDailyLimitMidCallEndsTheCallWithTheLimitLineAndNoApology() = runTest {
        val call = Call(this, twoTurns, speechToTextRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(FakeSpeechOut.limitLine.words, call.coordinator.transcript.value.last().text)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aWholeTurnRoutesTheUsersWordsToTheModelAndTheReplyToSpeech() = runTest {
        val call = Call(this, aTurn)
        call.coordinator.call()
        assertEquals(0L, call.speechOut.pickedUpAtMs)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(FakeMemory().recall(), call.answerer.recalled)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertTrue(call.speechToText.sent.isNotEmpty())
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aCallThatBreaksShowsAsDroppedAndStopsOtto() = runTest {
        val call = Call(this, TurnDetection { _, _ -> flow { error("the microphone did not open") } })
        assertFailsWith<IllegalStateException> { call.coordinator.call() }
        assertEquals(CallState.Dropped, call.coordinator.state.value)
        assertEquals(1, call.speechOut.stops)
    }

    @Test
    fun ottosReplyStartsTheMomentTheTurnEndsSoAFillerCanCoverTheWait() = runTest {
        val call = Call(this, aTurn)
        call.coordinator.call()
        assertEquals(listOf(2_000L), call.speechOut.speakStartedAtMs)
        assertEquals(2_200L, call.answerer.askedAtMs)
    }

    @Test
    fun hangingUpMidReplyStopsOttoAndEndsTheCall() = runTest {
        val call = Call(this, aTurn)
        val calling = launch { call.coordinator.call() }
        delay(2_600)
        calling.cancelAndJoin()
        assertEquals(1, call.speechOut.stops)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(listOf("You have "), call.speechOut.spoken)
    }

    @Test
    fun hangingUpWhileTheUserTalksClosesSpeechToText() = runTest {
        val call = Call(this, aTurn)
        val calling = launch { call.coordinator.call() }
        delay(1_500)
        assertEquals(0, call.speechToText.closes)
        calling.cancelAndJoin()
        assertEquals(1, call.speechToText.closes)
    }

    @Test
    fun aCallThatEndsClosesSpeechToText() = runTest {
        val call = Call(this, aTurn)
        call.coordinator.call()
        assertEquals(1, call.speechToText.closes)
    }

    @Test
    fun aTurnThatEndsWhileThePipelineWarmsUpWaitsForItThenAnswers() = runTest {
        val call = Call(this, ScriptedTurns(100L to TurnEvent.UserStarted, 400L to TurnEvent.UserFinished(TurnEndReason.Early)))
        call.coordinator.call()
        assertEquals(900L, call.answerer.askedAtMs)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
    }

    @Test
    fun theCallStateFollowsTheTurn() = runTest {
        val call = Call(this, aTurn)
        val seen = mutableListOf<CallState>()
        launch {
            for (atMs in listOf(500L, 2_100L, 2_400L, 2_600L, 3_000L)) {
                delay(atMs - call.clock.nowMs)
                seen += call.coordinator.state.value
            }
        }
        call.coordinator.call()
        assertEquals(
            listOf(CallState.Listening, CallState.Thinking, CallState.Thinking, CallState.Speaking, CallState.Listening),
            seen,
        )
    }

    @Test
    fun aBargeInStopsOttoAndTheUserStartingAgainDropsTheRestOfTheReply() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted,
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted,
        )
        val call = Call(this, turns, reply = listOf("One.", " Two.", " Three."))
        launch {
            delay(2_700)
            assertEquals(1, call.speechOut.stops)
            assertEquals(CallState.Listening, call.coordinator.state.value)
        }
        call.coordinator.call()
        assertEquals(listOf("One."), call.speechOut.spoken)
    }

    @Test
    fun aWarmUpThatTimesOutIsRetriedOnTheNextTurnWhichIsThenAnswered() = runTest {
        val call = Call(this, twoTurns, speechToTextWarmUpMs = listOf(60_000, 500), voice = ScriptedVoice(quiet(16_000)))
        val states = call.stateAt(10_100L)
        call.coordinator.call()
        assertEquals(listOf(WARM_UP_TIMEOUT_MS), call.speechOut.apologisedAtMs)
        val waited = WARM_UP_TIMEOUT_MS.milliseconds
        assertEquals(listOf(TurnMark.TimedOut(VendorWait.WarmUp, waited)), call.marks.all<TurnMark.TimedOut>())
        assertEquals(listOf(CallState.Listening), states)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(13_000L + 900, call.answerer.askedAtMs)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aWarmUpThatTimesOutTwiceInARowApologisesEachTimeAndKeepsListening() = runTest {
        val call = Call(this, twoTurns, speechToTextWarmUpMs = listOf(60_000), voice = ScriptedVoice(quiet(26_000)))
        val states = call.stateAt(10_100L, 23_100L)
        call.coordinator.call()
        val retryTimedOutAtMs = 13_000L + WARM_UP_TIMEOUT_MS
        assertEquals(listOf(WARM_UP_TIMEOUT_MS, retryTimedOutAtMs), call.speechOut.apologisedAtMs)
        val waited = WARM_UP_TIMEOUT_MS.milliseconds
        assertEquals(List(2) { TurnMark.TimedOut(VendorWait.WarmUp, waited) }, call.marks.all<TurnMark.TimedOut>())
        assertEquals(listOf(CallState.Listening, CallState.Listening), states)
        assertEquals(emptyList(), call.answerer.asked)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aModelTimeoutEndsOnlyThatTurnWithAnApologyAndTheNextTurnIsAnswered() = runTest {
        val call = Call(this, twoTurns, modelTimeouts = 1, voice = ScriptedVoice(quiet(16_000)))
        val states = call.stateAt(10_300L)
        call.coordinator.call()
        assertEquals(listOf(2_200L + MODEL_FIRST_TOKEN_TIMEOUT_MS), call.speechOut.apologisedAtMs)
        assertEquals(listOf(CallState.Listening), states)
        assertEquals(listOf("Any codes on my car?", "Any codes on my car?"), call.answerer.asked)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun speechToTextGetsTheUsersFirstWordsAtABargeIn() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted,
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted,
        )
        val call = Call(this, turns, voice = ScriptedVoice(quiet(2_304), speech(512), quiet(384)))
        call.coordinator.call()
        assertEquals(16, call.speechWindowsSent())
    }

    @Test
    fun speechToTextGetsWhatTheUserSaysOverThePickupClip() = runTest {
        val turns = ScriptedTurns(1_100L to TurnEvent.UserStarted, 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val call = Call(this, turns, voice = ScriptedVoice(quiet(64), speech(1_024), quiet(2_112)))
        call.coordinator.call()
        assertEquals(32, call.speechWindowsSent())
    }

    @Test
    fun theTranscriptShowsOttosPickupTheUsersWordsAndOttosReply() = runTest {
        val call = Call(this, aTurn)
        call.coordinator.call()
        assertEquals(
            listOf(otto("Otto here!"), user("Any codes on my car?"), otto("You have one code.")),
            call.coordinator.transcript.value.untimed(),
        )
    }

    @Test
    fun theUsersWordsShowWhileTheyTalkAndTheFinalTextReplacesThem() = runTest {
        val call = Call(this, aTurn)
        launch {
            delay(1_200)
            call.speechToText.heardSoFar.emit("Any")
            delay(300)
            call.speechToText.heardSoFar.emit("Any codes")
        }
        val seen = call.transcriptAt(1_300L, 1_600L)
        call.coordinator.call()
        assertEquals(
            listOf(listOf(otto("Otto here!"), user("Any")), listOf(otto("Otto here!"), user("Any codes"))),
            seen,
        )
        assertEquals(
            listOf(otto("Otto here!"), user("Any codes on my car?"), otto("You have one code.")),
            call.coordinator.transcript.value.untimed(),
        )
    }

    @Test
    fun ottosReplyGrowsInTheTranscriptAsItArrives() = runTest {
        val call = Call(this, aTurn)
        val seen = call.transcriptAt(2_600L)
        call.coordinator.call()
        assertEquals(listOf(otto("Otto here!"), user("Any codes on my car?"), otto("You have ")), seen.single())
    }

    @Test
    fun aTypedTurnRunsTheSameAnswerPathAsASpokenOne() = runTest {
        val call = Call(this, ScriptedTurns())
        launch {
            delay(1_500)
            call.coordinator.type("Is it safe to drive?")
        }
        call.coordinator.call()
        assertEquals(listOf("Is it safe to drive?"), call.answerer.asked)
        assertEquals(1_500L, call.answerer.askedAtMs)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertEquals(
            listOf(otto("Otto here!"), user("Is it safe to drive?"), otto("You have one code.")),
            call.coordinator.transcript.value.untimed(),
        )
    }

    @Test
    fun aTypedTurnAfterASpokenTurnThatHeardNoWordsIsNotTimedFromThatTurnsEnd() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val marks = RecordedMarks()
        val timer = TurnTimer(testScheduler.timeSource, marks)
        val turns = TurnDetection { windows, playing ->
            aTurn.events(windows, playing).onEach { if (it is TurnEvent.UserFinished) timer.turnEnded(it.reason, 300.milliseconds) }
        }
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text("It is safe."))))
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(12_000)),
            turns,
            FakeSpeechToText(clock, heard = listOf("")),
            ModelAndTools(model, FakeCarTools(), timer, unusedConsultant, {}),
            FakeSpeechOut(clock),
            FakeMemory(),
            timer,
        )
        launch {
            delay(10_000)
            coordinator.type("Is it safe to drive?")
        }
        coordinator.call()
        assertEquals(1, model.asked.size)
        assertEquals(1, marks.all<TurnMark.HeardNoWords>().size)
        assertEquals(emptyList(), marks.all<TurnMark.ModelRequest>())
    }

    @Test
    fun typedWordsShowAtOnceWhileThePipelineWarmsUp() = runTest {
        val call = Call(this, ScriptedTurns())
        launch {
            delay(100)
            call.coordinator.type("Hello?")
        }
        val seen = call.transcriptAt(200L)
        call.coordinator.call()
        assertEquals(listOf(otto("Otto here!"), user("Hello?")), seen.single())
        assertEquals(900L, call.answerer.askedAtMs)
    }

    @Test
    fun typingWhileOttoSpeaksStopsHimAndAnswersTheNewQuestion() = runTest {
        val call = Call(this, aTurn)
        launch {
            delay(2_600)
            call.coordinator.type("Is it safe to drive?")
            delay(100)
            assertEquals(1, call.speechOut.stops)
        }
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?", "Is it safe to drive?"), call.answerer.asked)
        assertEquals(listOf("You have ", "You have ", "one code."), call.speechOut.spoken)
        assertEquals(
            listOf(
                otto("Otto here!"),
                user("Any codes on my car?"),
                otto("You have "),
                user("Is it safe to drive?"),
                otto("You have one code."),
            ),
            call.coordinator.transcript.value.untimed(),
        )
    }

    @Test
    fun aPhotoStartsATurnOnItsOwnAndShowsInTheTranscript() = runTest {
        val call = Call(this, ScriptedTurns())
        launch {
            delay(1_500)
            call.coordinator.show(aCoolantLeak)
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(ModelMessage.UserShowed(aCoolantLeak)), call.answerer.turns)
        assertEquals(1_500L, call.answerer.askedAtMs)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertEquals(
            listOf(otto("Otto here!"), TranscriptLine(TranscriptLine.Who.User, "", aCoolantLeak), otto("You have one code.")),
            call.coordinator.transcript.value.untimed(),
        )
    }

    @Test
    fun eachLineKeepsTheCallTimeItStartedAt() = runTest {
        val call = Call(this, ScriptedTurns())
        launch {
            delay(1_500)
            call.coordinator.type("Is it safe to drive?")
        }
        call.coordinator.call()
        assertEquals(listOf(0L, 1_500L, 1_800L), call.coordinator.transcript.value.map { it.at.inWholeMilliseconds })
    }

    private fun user(text: String) = TranscriptLine(TranscriptLine.Who.User, text)

    private fun otto(text: String) = TranscriptLine(TranscriptLine.Who.Otto, text)

    private fun Call.transcriptAt(vararg atMs: Long): List<List<TranscriptLine>> {
        val seen = mutableListOf<List<TranscriptLine>>()
        scope.launch {
            for (at in atMs) {
                delay(at - clock.nowMs)
                seen += coordinator.transcript.value.untimed()
            }
        }
        return seen
    }

    private fun Call.stateAt(vararg atMs: Long): List<CallState> {
        val seen = mutableListOf<CallState>()
        scope.launch {
            for (at in atMs) {
                delay(at - clock.nowMs)
                seen += coordinator.state.value
            }
        }
        return seen
    }

    private fun Call.speechWindowsSent() = speechToText.sent.count { voice.probabilityOf(it) > 0.5f }
}
