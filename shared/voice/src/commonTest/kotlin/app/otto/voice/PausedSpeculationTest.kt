package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class PausedSpeculationTest {
    private class Call(val scope: TestScope, turns: TurnDetection, firstTokenMs: Long = 350) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val textToSpeech = FakeTextToSpeech(clock)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(REPLY))), firstTokenMs = listOf(firstTokenMs))
        val speechToText = FakeSpeechToText(clock, heard = listOf(ASKED))
        private val timedTurns = TurnDetection { windows, playing ->
            turns.events(windows, playing).onEach {
                when (it) {
                    TurnEvent.UserPaused -> timer.userPaused(SILENCE)
                    is TurnEvent.UserFinished -> timer.turnEnded(it.reason, SILENCE)
                    else -> Unit
                }
            }
        }
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(5_000)),
            timedTurns,
            speechToText,
            ModelAndTools(model, FakeCarTools(snapshot = gtiWithACatalystCode, takesMs = 0), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(textToSpeech, FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )

        fun guessAt(atMs: Long, words: String) {
            scope.launch {
                delay(atMs - clock.nowMs)
                speechToText.heardSoFar.emit(words)
            }
        }
    }

    @Test
    fun aGuessAskedAtThePauseIsKeptWhenTheFinalWordsMatchAndTheModelIsAskedOnce() = runTest {
        val call = Call(this, ScriptedTurns(2_000L to TurnEvent.UserStarted(), 2_900L to TurnEvent.UserPaused, 3_100L to TurnEvent.UserFinished(TurnEndReason.Finished)))
        call.guessAt(2_800, "any codes on my car")
        call.coordinator.call()
        assertEquals(1, call.model.asked.size)
        assertEquals(1, call.marks.all<TurnMark.SpeculationOnPause>().size)
        assertEquals(1, call.marks.all<TurnMark.SpeculationKept>().size)
        assertEquals(REPLY, call.coordinator.transcript.value.last().text)
    }

    @Test
    fun aPauseAsksSpeechToTextForItsFinalWordsSoFar() = runTest {
        val call = Call(this, ScriptedTurns(2_000L to TurnEvent.UserStarted(), 2_900L to TurnEvent.UserPaused, 3_100L to TurnEvent.UserFinished(TurnEndReason.Finished)))
        call.coordinator.call()
        assertEquals(1, call.speechToText.flushes)
    }

    @Test
    fun speakingAgainAfterAPauseTellsSpeechToTextThatItsLastFlushMissesWords() = runTest {
        val call = Call(
            this,
            ScriptedTurns(
                2_000L to TurnEvent.UserStarted(),
                2_600L to TurnEvent.UserPaused,
                2_700L to TurnEvent.UserKeptTalking,
                3_400L to TurnEvent.UserFinished(TurnEndReason.Early),
            ),
        )
        call.coordinator.call()
        assertEquals(1, call.speechToText.moreHeard)
    }

    @Test
    fun theAnswerStartsSoonerThanAGuessAskedAtTheEndOfTheTurn() = runTest {
        suspend fun TestScope.firstAudio(turns: TurnDetection): Long {
            val call = Call(this, turns)
            call.guessAt(2_800, "any codes on my car")
            call.coordinator.call()
            return call.marks.all<TurnMark.FirstAudio>().single().afterLastWord.inWholeMilliseconds
        }
        val onPause = firstAudio(ScriptedTurns(2_000L to TurnEvent.UserStarted(), 2_900L to TurnEvent.UserPaused, 3_100L to TurnEvent.UserFinished(TurnEndReason.Finished)))
        val atEnd = firstAudio(ScriptedTurns(2_000L to TurnEvent.UserStarted(), 3_100L to TurnEvent.UserFinished(TurnEndReason.Finished)))
        assertTrue(onPause + 150 <= atEnd, "on pause $onPause ms, at end $atEnd ms")
    }

    @Test
    fun wordsThatChangeAfterThePauseReplaceTheGuessAndOnlyTheNewOneIsKept() = runTest {
        val call = Call(
            this,
            ScriptedTurns(
                2_000L to TurnEvent.UserStarted(),
                2_600L to TurnEvent.UserPaused,
                3_400L to TurnEvent.UserPaused,
                3_600L to TurnEvent.UserFinished(TurnEndReason.Finished),
            ),
        )
        call.guessAt(2_500, "any codes")
        call.guessAt(3_300, "any codes on my car")
        call.coordinator.call()
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), call.marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(1, call.marks.all<TurnMark.SpeculationKept>().size)
        assertEquals(REPLY, call.coordinator.transcript.value.last().text)
    }

    @Test
    fun aSecondPauseOnTheSameWordsKeepsTheFirstGuess() = runTest {
        val call = Call(
            this,
            ScriptedTurns(
                2_000L to TurnEvent.UserStarted(),
                2_900L to TurnEvent.UserPaused,
                3_000L to TurnEvent.UserPaused,
                3_100L to TurnEvent.UserFinished(TurnEndReason.Finished),
            ),
        )
        call.guessAt(2_800, "any codes on my car")
        call.coordinator.call()
        assertEquals(1, call.marks.all<TurnMark.SpeculationOnPause>().size)
        assertEquals(1, call.model.asked.size)
    }

    @Test
    fun wordsThatGrowDuringThePauseReplaceTheGuessSoTheLatestOneIsKept() = runTest {
        val call = Call(this, ScriptedTurns(2_000L to TurnEvent.UserStarted(), 2_900L to TurnEvent.UserPaused, 3_300L to TurnEvent.UserFinished(TurnEndReason.Base)))
        call.guessAt(2_800, "any codes")
        call.guessAt(3_000, "any codes on my car")
        call.coordinator.call()
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), call.marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(listOf(TurnMark.SpeculationKept(THE_WHOLE_MODEL_WAIT)), call.marks.all<TurnMark.SpeculationKept>())
        assertEquals(listOf("any codes", "any codes on my car"), call.model.asked.map { it.latestUserWords() })
        assertEquals(REPLY, call.coordinator.transcript.value.last().text)
    }

    @Test
    fun wordsThatChangeOnlyInCaseOrPunctuationDuringThePauseAskTheModelOnce() = runTest {
        val call = Call(this, ScriptedTurns(2_000L to TurnEvent.UserStarted(), 2_900L to TurnEvent.UserPaused, 3_300L to TurnEvent.UserFinished(TurnEndReason.Base)))
        call.guessAt(2_800, "any codes on my car")
        call.guessAt(3_000, "Any codes on my car?")
        call.coordinator.call()
        assertEquals(1, call.model.asked.size)
        assertEquals(1, call.marks.all<TurnMark.SpeculationKept>().size)
    }

    @Test
    fun speakingAgainAfterThePauseDropsTheGuessAndNewWordsAskNothingUntilTheNextPause() = runTest {
        val call = Call(
            this,
            ScriptedTurns(
                2_000L to TurnEvent.UserStarted(),
                2_600L to TurnEvent.UserPaused,
                2_700L to TurnEvent.UserKeptTalking,
                3_400L to TurnEvent.UserFinished(TurnEndReason.Early),
            ),
        )
        call.guessAt(2_500, "any codes")
        call.guessAt(2_800, "any codes on")
        call.guessAt(3_300, "any codes on my car")
        call.coordinator.call()
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.KeptTalking)), call.marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(listOf("any codes", "any codes on my car"), call.model.asked.map { it.latestUserWords() })
    }

    private companion object {
        const val ASKED = "Any codes on my car?"
        const val REPLY = "You have one code."
        val SILENCE = 300.milliseconds
        val THE_WHOLE_MODEL_WAIT = 350.milliseconds
    }
}
