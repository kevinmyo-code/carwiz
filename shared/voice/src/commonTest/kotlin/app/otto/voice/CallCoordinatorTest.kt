package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

internal class CallCoordinatorTest : CoordinatedCallTest() {
    @Test
    fun aWholeTurnRoutesTheUsersWordsToTheModelAndTheReplyToSpeech() = runTest {
        val call = CoordinatedCall(this, aTurn)
        call.coordinator.call()
        assertEquals(0L, call.speechOut.pickedUpAtMs)
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertTrue(call.speechToText.sent.isNotEmpty())
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun ottosReplyStartsTheMomentTheTurnEndsSoAFillerCanCoverTheWait() = runTest {
        val call = CoordinatedCall(this, aTurn)
        call.coordinator.call()
        assertEquals(listOf(2_000L), call.speechOut.speakStartedAtMs)
        assertEquals(2_200L, call.answerer.askedAtMs)
    }

    @Test
    fun hangingUpMidReplyStopsOttoAndEndsTheCall() = runTest {
        val call = CoordinatedCall(this, aTurn)
        val calling = launch { call.coordinator.call() }
        delay(2_600)
        calling.cancelAndJoin()
        assertEquals(1, call.speechOut.stops)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(listOf("You have "), call.speechOut.spoken)
    }

    @Test
    fun hangingUpWhileTheUserTalksClosesSpeechToText() = runTest {
        val call = CoordinatedCall(this, aTurn)
        val calling = launch { call.coordinator.call() }
        delay(1_500)
        assertEquals(0, call.speechToText.closes)
        calling.cancelAndJoin()
        assertEquals(1, call.speechToText.closes)
    }

    @Test
    fun aCallThatEndsClosesSpeechToText() = runTest {
        val call = CoordinatedCall(this, aTurn)
        call.coordinator.call()
        assertEquals(1, call.speechToText.closes)
    }

    @Test
    fun aTurnThatEndsWhileThePipelineWarmsUpWaitsForItThenAnswers() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(100L to TurnEvent.UserStarted(), 400L to TurnEvent.UserFinished(TurnEndReason.Early)))
        call.coordinator.call()
        assertEquals(900L, call.answerer.askedAtMs)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
    }

    @Test
    fun theCallStateFollowsTheTurn() = runTest {
        val call = CoordinatedCall(this, aTurn)
        val seen = mutableListOf<CallState>()
        launch {
            for (atMs in listOf(500L, 900L, 2_100L, 2_400L, 2_600L, 3_000L)) {
                delay(atMs - call.clock.nowMs)
                seen += call.coordinator.state.value
            }
        }
        call.coordinator.call()
        assertEquals(
            listOf(CallState.Speaking, CallState.Listening, CallState.Thinking, CallState.Thinking, CallState.Speaking, CallState.Listening),
            seen,
        )
    }

    @Test
    fun aBargeInStopsOttoAndTheUserStartingAgainDropsTheRestOfTheReply() = runTest {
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
            delay(50)
            assertEquals(1, call.speechOut.stops)
            assertEquals(CallState.Listening, call.coordinator.state.value)
        }
        call.coordinator.call()
        assertEquals(listOf("One."), call.speechOut.spoken)
    }

    @Test
    fun ottoSaysNothingMoreWhileABargeInWaitsForTheUsersWords() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted(),
        )
        val call = CoordinatedCall(this, turns, reply = listOf("One.", " Two.", " Three."))
        launch {
            delay(3_500)
            call.speechToText.heardSoFar.emit("Wait")
        }
        call.coordinator.call()
        assertEquals(listOf("One."), call.speechOut.spoken)
    }

    @Test
    fun aBargeInThatHearsNoWordsLetsOttoSayTheRestOfTheReply() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted(),
            2_900L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        val call = CoordinatedCall(this, turns, reply = listOf("One.", " Two.", " Three."), heard = listOf("Any codes on my car?", ""))
        call.coordinator.call()
        assertEquals("One. Two. Three.", call.speechOut.spoken.joinToString(""))
    }

    @Test
    fun aBargeInTellsTheModelHowMuchOfTheReplyWasHeard() = runTest {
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
        assertEquals(listOf("One.".length), call.answerer.heard.distinct())
    }

    @Test
    fun aReplyTheUserCutIsNotSaidAgainAfterALaterHold() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted(),
        )
        val call = CoordinatedCall(this, turns, reply = listOf("One.", " Two.", " Three."), sentenceAudio = 1.seconds)
        launch {
            delay(2_650)
            call.speechToText.heardSoFar.emit("Wait")
            delay(50)
            call.coordinator.hold()
            delay(300)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf("One."), call.speechOut.spoken)
        assertEquals(listOf("One.".length), call.answerer.heard.distinct())
    }

    @Test
    fun aGreetingTheUserCutBeforeItPlayedIsNotOwedAfterAHold() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(500L to TurnEvent.UserStarted()), pickupStartsIn = 1.seconds)
        launch {
            delay(550)
            call.speechToText.heardSoFar.emit("Wait")
            delay(50)
            call.coordinator.hold()
            delay(300)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(0L, call.speechOut.pickedUpAtMs)
    }

    @Test
    fun speechToTextGetsTheUsersFirstWordsAtABargeIn() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_600L to TurnEvent.BargeIn,
            2_600L to TurnEvent.UserStarted(),
        )
        val call = CoordinatedCall(this, turns, voice = ScriptedVoice(quiet(2_304), speech(512), quiet(384)))
        call.coordinator.call()
        assertEquals(16, call.speechWindowsSent())
    }

    @Test
    fun speechToTextGetsWhatTheUserSaidOverThePickupClipOnlyFromTheFirstTurnsPreRoll() = runTest {
        val turns = ScriptedTurns(1_100L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val call = CoordinatedCall(this, turns, voice = ScriptedVoice(quiet(64), speech(1_024), quiet(2_112)))
        call.coordinator.call()
        assertEquals(BargeInGate.PRE_ROLL_WINDOWS, call.speechWindowsSent())
    }

    @Test
    fun theTranscriptShowsOttosPickupTheUsersWordsAndOttosReply() = runTest {
        val call = CoordinatedCall(this, aTurn)
        call.coordinator.call()
        assertEquals(
            listOf(otto("Otto here!"), user("Any codes on my car?"), otto("You have one code.")),
            call.coordinator.transcript.value.untimed(),
        )
    }

    @Test
    fun theUsersWordsShowWhileTheyTalkAndTheFinalTextReplacesThem() = runTest {
        val call = CoordinatedCall(this, aTurn)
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
        val call = CoordinatedCall(this, aTurn)
        val seen = call.transcriptAt(2_600L)
        call.coordinator.call()
        assertEquals(listOf(otto("Otto here!"), user("Any codes on my car?"), otto("You have ")), seen.single())
    }

    @Test
    fun aSpokenTurnHandsSpeechTheUsersWordsOnceTheyAreFinalSoOttoCanAcknowledgeThem() = runTest {
        val call = CoordinatedCall(this, aTurn)
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.speechOut.heards.map { it?.await()?.text })
    }

    @Test
    fun aTypedTurnGetsNoAcknowledgement() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns())
        launch {
            delay(1_500)
            call.coordinator.type("Is it safe to drive?")
        }
        call.coordinator.call()
        assertEquals(listOf<Deferred<FinalWords>?>(null), call.speechOut.heards)
    }

    @Test
    fun aTypedTurnRunsTheSameAnswerPathAsASpokenOne() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns())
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
            ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            FakeSpeechOut(clock),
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
        val call = CoordinatedCall(this, ScriptedTurns())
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
        val call = CoordinatedCall(this, aTurn)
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
    fun aHoldMidReplyStopsTheSpeakerButKeepsTheReplyForTheResay() = runTest {
        val call = CoordinatedCall(this, aTurn)
        val whileHeld = call.transcriptAt(3_000)
        launch {
            delay(2_600)
            call.coordinator.hold()
            delay(1)
            assertEquals(1, call.speechOut.stops)
            assertEquals(CallState.Listening, call.coordinator.state.value)
        }
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(listOf(listOf(otto("Otto here!"), user("Any codes on my car?"), otto("You have one code."))), whileHeld)
    }

    @Test
    fun aPhotoStartsATurnOnItsOwnAndShowsInTheTranscript() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns())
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
        val call = CoordinatedCall(this, ScriptedTurns())
        launch {
            delay(1_500)
            call.coordinator.type("Is it safe to drive?")
        }
        call.coordinator.call()
        assertEquals(listOf(0L, 1_500L, 1_800L), call.coordinator.transcript.value.map { it.at.inWholeMilliseconds })
    }
}
