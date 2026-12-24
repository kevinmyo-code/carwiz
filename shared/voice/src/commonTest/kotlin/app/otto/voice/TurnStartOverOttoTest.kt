package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

internal class TurnStartOverOttoTest {
    private class Call(
        val scope: TestScope,
        turns: TurnDetection,
        heard: List<String>,
        reply: List<String> = listOf("You have one code. ", "It is P0420."),
        perPieceMs: Long = 1_000,
        clips: ClipLibrary = FakeClipLibrary.withoutAcks,
        firstAudioMs: List<Long> = listOf(250),
        finalTextMs: List<Long> = listOf(200),
        interimAfterEndMs: Long? = null,
    ) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        private val speechToText = FakeSpeechToText(clock, heard = heard, finalTextMs = finalTextMs, interimAfterEndMs = interimAfterEndMs)
        val answerer = FakeAnswerer(clock, reply, perPieceMs = perPieceMs)
        val textToSpeech = FakeTextToSpeech(clock, firstAudioMs = firstAudioMs)
        val speaker = FakeSpeaker(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(8_000)),
            turns,
            speechToText,
            answerer,
            SentenceSpeech(textToSpeech, speaker, ClipPicker(clips, Random(1)), timer),
            timer,
        )

        fun wordsAt(atMs: Long, words: String) = scope.launch {
            delay(atMs - clock.nowMs)
            speechToText.heardSoFar.emit(words)
        }

        fun stateAt(atMs: Long): List<CallState> {
            val seen = mutableListOf<CallState>()
            scope.launch {
                delay(atMs - clock.nowMs)
                seen += coordinator.state.value
            }
            return seen
        }

        fun transcript() = coordinator.transcript.value.untimed()

        fun apologies(): Int {
            val apologies = FakeClipLibrary.recorded.getValue(ClipKind.Apology).map { it.id }
            return speaker.played.count { it.what in apologies }
        }
    }

    private fun turns(vararg startAndEndMs: Pair<Long, Long>) = ScriptedTurns(
        *startAndEndMs.flatMap { (start, end) -> listOf(start to TurnEvent.UserStarted(), end to TurnEvent.UserFinished(TurnEndReason.Early)) }.toTypedArray(),
    )

    @Test
    fun aTurnStartThatHearsNoWordsWhileOttoThinksLeavesTheReplyWhole() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_600L to 3_000L), heard = listOf(QUESTION, ""))
        val during = call.stateAt(2_700)
        call.coordinator.call()
        assertEquals(listOf(CallState.Thinking), during)
        assertEquals(listOf("You have one code.", "It is P0420."), call.textToSpeech.spoken)
        assertEquals(listOf(otto(PICKUP), user(QUESTION), otto(REPLY)), call.transcript())
        assertEquals(emptyList(), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
        assertEquals(listOf(QUESTION), call.answerer.asked)
    }

    @Test
    fun aTurnStartThatHearsNoWordsWhileOttoSpeaksLeavesTheReplyWhole() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 3_500L to 3_900L), heard = listOf(QUESTION, ""))
        val during = call.stateAt(3_600)
        call.coordinator.call()
        assertEquals(listOf(CallState.Speaking), during)
        assertEquals(listOf("You have one code.", "It is P0420."), call.textToSpeech.spoken)
        assertEquals(listOf(otto(PICKUP), user(QUESTION), otto(REPLY)), call.transcript())
        assertEquals(emptyList(), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun aTurnStartThatHearsNoWordsWhileTheGreetingIsFetchedLeavesTheGreetingWhole() = runTest {
        val unrecorded = FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup)
        val call = Call(this, turns(400L to 800L), heard = listOf(""), clips = unrecorded, firstAudioMs = listOf(1_200))
        call.coordinator.call()
        val greeting = call.textToSpeech.spoken.joinToString(" ")
        assertEquals(listOf(otto(greeting)), call.transcript())
        assertEquals(emptyList(), call.marks.all<TurnMark.GreetingCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun wordsHeardWhileOttoSpeaksCutTheReplyAndTheTranscriptKeepsOnlyWhatWasSpoken() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_900L to 3_400L), heard = listOf(QUESTION, FOLLOW_UP), reply = listOf("One. ", "Two. ", "Three."), perPieceMs = 300)
        call.wordsAt(2_950, "Is it")
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.TurnStart, shownChars = "One. Two. ".length, spokenChars = "One.".length)), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(
            listOf(otto(PICKUP), user(QUESTION), otto("One."), user(FOLLOW_UP), otto("One. Two. Three.")),
            call.transcript(),
        )
        assertEquals(listOf(QUESTION, FOLLOW_UP), call.answerer.asked)
    }

    @Test
    fun finalWordsHeardWhileOttoThinksCutTheReplyAndItsUnspokenTextLeavesTheTranscript() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_600L to 3_100L), heard = listOf(QUESTION, FOLLOW_UP))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.TurnStart, shownChars = "You have one code. ".length, spokenChars = 0)), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(listOf(otto(PICKUP), user(QUESTION), user(FOLLOW_UP), otto(REPLY)), call.transcript())
        assertEquals(listOf(QUESTION, FOLLOW_UP), call.answerer.asked)
    }

    @Test
    fun afterASplitTurnTheAnswerWhoseTextCameBeforeTheFillerIsDuePlaysNoFiller() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_600L to 3_500L), heard = listOf(QUESTION, FOLLOW_UP), perPieceMs = 900, firstAudioMs = listOf(700))
        call.wordsAt(2_650, "Is it")
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.TurnStart, shownChars = 0, spokenChars = 0)), call.marks.all<TurnMark.ReplyCut>())
        val fillers = FakeClipLibrary.recorded.getValue(ClipKind.Filler).map { it.id }
        assertEquals(emptyList(), call.speaker.played.filter { it.what in fillers })
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.FirstText)), call.marks.all<TurnMark.FillerSkipped>())
    }

    @Test
    fun aBlipWithNoInterimWordsWhoseFinalTextTimesOutWhileOttoThinksLeavesTheReplyWhole() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_600L to 3_000L), heard = listOf(QUESTION, ""), perPieceMs = 2_000, finalTextMs = listOf(200, FINAL_NEVER_COMES_MS))
        call.coordinator.call()
        assertEquals(listOf("You have one code.", "It is P0420."), call.textToSpeech.spoken)
        assertEquals(listOf(otto(PICKUP), user(QUESTION), otto(REPLY)), call.transcript())
        assertEquals(emptyList(), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
        assertEquals(listOf(TurnMark.TurnLetGo(WordsMissing.TimedOut)), call.marks.all<TurnMark.TurnLetGo>())
        assertEquals(listOf(FULL_FINAL_WAIT), call.marks.all<TurnMark.TimedOut>().map { it.after })
    }

    @Test
    fun aBlipWhoseFinalTextHasNoWordsWhileOttoSpeaksIsLoggedAsLetGo() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 3_500L to 3_900L), heard = listOf(QUESTION, ""))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.TurnLetGo(WordsMissing.NoWords)), call.marks.all<TurnMark.TurnLetGo>())
    }

    @Test
    fun interimWordsWhoseFinalTextTimesOutAreAnsweredFromTheLastInterim() = runTest {
        val call = Call(this, turns(1_000L to 2_000L), heard = listOf(QUESTION), finalTextMs = listOf(FINAL_NEVER_COMES_MS))
        call.wordsAt(1_400, "Any")
        call.wordsAt(1_800, "Any codes")
        call.coordinator.call()
        assertEquals(listOf("Any codes"), call.answerer.asked)
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
        assertEquals(listOf(TurnMark.FinalFromInterim("Any codes".length, WordsMissing.TimedOut)), call.marks.all<TurnMark.FinalFromInterim>())
        assertEquals(user("Any codes"), call.transcript()[1])
        assertEquals(listOf(FULL_FINAL_WAIT), call.marks.all<TurnMark.TimedOut>().map { it.after })
    }

    @Test
    fun aTurnWithNoInterimWhoseFinalTextNeverComesEndsQuietlyAtTheCapWhileOttoIsIdle() = runTest {
        val call = Call(this, turns(AFTER_OTTOS_OPENING_MS to TURN_END_MS), heard = listOf(QUESTION), finalTextMs = listOf(FINAL_NEVER_COMES_MS))
        val afterTheCap = call.stateAt(TURN_END_MS + NO_INTERIM_CAP.inWholeMilliseconds + FakeSpeaker.CLIP_MS + 100)
        call.coordinator.call()
        assertEquals(0, call.apologies())
        assertEquals(listOf(CallState.Listening), afterTheCap)
        assertEquals(listOf(NO_INTERIM_CAP), call.marks.all<TurnMark.TimedOut>().map { it.after })
        assertEquals(listOf(TurnMark.TurnDropped(VendorWait.SpeechToTextNoInterim, WordsMissing.TimedOut)), call.marks.all<TurnMark.TurnDropped>())
        assertEquals(emptyList(), call.answerer.asked)
    }

    @Test
    fun aQuietTurnWithNoWordsLeavesTheNextTurnAnswered() = runTest {
        val call = Call(
            this,
            turns(AFTER_OTTOS_OPENING_MS to TURN_END_MS, 6_800L to 7_300L),
            heard = listOf(QUESTION, FOLLOW_UP),
            finalTextMs = listOf(FINAL_NEVER_COMES_MS, 200),
        )
        call.coordinator.call()
        assertEquals(0, call.apologies())
        assertEquals(listOf(FOLLOW_UP), call.answerer.asked)
        assertEquals(listOf(otto(PICKUP), user(FOLLOW_UP), otto(REPLY)), call.transcript())
    }

    @Test
    fun aBlankFinalTextWithNoInterimEndsTheTurnQuietlyWhileOttoIsIdle() = runTest {
        val call = Call(this, turns(AFTER_OTTOS_OPENING_MS to TURN_END_MS), heard = listOf(""))
        val after = call.stateAt(TURN_END_MS + 300)
        call.coordinator.call()
        assertEquals(0, call.apologies())
        assertEquals(listOf(CallState.Listening), after)
        assertEquals(listOf(TurnMark.TurnDropped(VendorWait.SpeechToTextFinal, WordsMissing.NoWords)), call.marks.all<TurnMark.TurnDropped>())
        assertEquals(emptyList(), call.answerer.asked)
    }

    @Test
    fun aFinalTextWithNoInterimThatComesBeforeTheCapIsAnswered() = runTest {
        val call = Call(this, turns(AFTER_OTTOS_OPENING_MS to TURN_END_MS), heard = listOf(QUESTION), finalTextMs = listOf(660))
        call.coordinator.call()
        assertEquals(listOf(QUESTION), call.answerer.asked)
        assertEquals(emptyList(), call.marks.all<TurnMark.TimedOut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun anInterimHeardAfterTheTurnEndsButBeforeTheCapKeepsTheFullFinalWait() = runTest {
        val call = Call(this, turns(AFTER_OTTOS_OPENING_MS to TURN_END_MS), heard = listOf(QUESTION), finalTextMs = listOf(FINAL_NEVER_COMES_MS))
        call.wordsAt(TURN_END_MS + 900, "Any codes")
        call.coordinator.call()
        assertEquals(listOf("Any codes"), call.answerer.asked)
        assertEquals(listOf(FULL_FINAL_WAIT), call.marks.all<TurnMark.TimedOut>().map { it.after })
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun interimWordsOverOttoWhoseFinalTextTimesOutCutHimAndAreAnswered() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_600L to 3_000L), heard = listOf(QUESTION), finalTextMs = listOf(200, FINAL_NEVER_COMES_MS))
        call.wordsAt(2_700, "And the brakes?")
        call.coordinator.call()
        assertEquals(listOf(QUESTION, "And the brakes?"), call.answerer.asked)
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun anInterimTheSpeechToTextReportsOnlyAfterTheTurnEndsKeepsTheFullFinalWait() = runTest {
        val call = Call(this, turns(AFTER_OTTOS_OPENING_MS to TURN_END_MS), heard = listOf(QUESTION), finalTextMs = listOf(FINAL_NEVER_COMES_MS), interimAfterEndMs = 900)
        call.coordinator.call()
        assertEquals(listOf(FULL_FINAL_WAIT), call.marks.all<TurnMark.TimedOut>().map { it.after })
        assertEquals(1, call.apologies())
        assertEquals(emptyList(), call.marks.all<TurnMark.TurnDropped>())
    }

    @Test
    fun wordsThatCutOttoWhileHeThinksAreAskedWithTheCutQuestionStillBeforeThemEvenWhenTheFinalTextIsBlank() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val marks = RecordedMarks()
        val timer = TurnTimer(testScheduler.timeSource, marks)
        val speechToText = FakeSpeechToText(clock, heard = listOf(QUESTION, ""))
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(REPLY))), firstTokenMs = listOf(1_500, 350))
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(8_000)),
            turns(1_000L to 2_000L, 2_600L to 3_000L),
            speechToText,
            ModelAndTools(model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            FakeSpeechOut(clock),
            timer,
        )
        launch {
            delay(2_700)
            speechToText.heardSoFar.emit("And the brakes?")
        }
        coordinator.call()
        assertEquals(emptyList(), marks.all<TurnMark.ApologyPlayed>())
        assertEquals(2, model.asked.size)
        assertEquals(
            listOf<ModelMessage>(ModelMessage.UserSaid(QUESTION), ModelMessage.UserSaid("And the brakes?")),
            model.asked.last().conversation.filterIsInstance<ModelMessage.UserSaid>(),
        )
    }

    @Test
    fun wordsOverOttoWhoseFinalTextIsStillComingWhenTheUserTalksAgainAreAskedWithTheNextTurn() = runTest {
        val call = Call(
            this,
            turns(1_000L to 2_000L, 2_600L to 3_000L, 3_100L to 3_500L),
            heard = listOf(QUESTION, FOLLOW_UP, AND_THEN),
            finalTextMs = listOf(200, 600, 200),
        )
        call.wordsAt(3_050, "Is it")
        call.coordinator.call()
        assertEquals(listOf(QUESTION, "$FOLLOW_UP $AND_THEN"), call.answerer.asked)
    }

    private fun user(text: String) = TranscriptLine(TranscriptLine.Who.User, text)

    private fun otto(text: String) = TranscriptLine(TranscriptLine.Who.Otto, text)

    private companion object {
        const val QUESTION = "Any codes on my car?"
        const val FOLLOW_UP = "Is it safe to drive?"
        const val AND_THEN = "And the brakes?"
        const val REPLY = "You have one code. It is P0420."
        const val PICKUP = "Otto says pickup_1"
        const val FINAL_NEVER_COMES_MS = 60_000L
        const val AFTER_OTTOS_OPENING_MS = 4_000L
        const val TURN_END_MS = 5_000L
        val FULL_FINAL_WAIT = 3_000.milliseconds
        val NO_INTERIM_CAP = 1_500.milliseconds
    }
}
