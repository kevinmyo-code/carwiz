package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class WordsAfterTheEndTest {
    private class Call(val scope: TestScope, turns: TurnDetection, final: String = ASKED, wordsAfterEnd: List<Pair<Long, String>> = emptyList()) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(REPLY))), firstTokenMs = listOf(MODEL_WAIT_MS))
        val speechToText = FakeSpeechToText(clock, heard = listOf(final), finalTextMs = listOf(FINAL_MS), wordsAfterEnd = wordsAfterEnd)
        private val timedTurns = TurnDetection { windows, playing ->
            turns.events(windows, playing).onEach { if (it is TurnEvent.UserFinished) timer.turnEnded(it.reason, 200.milliseconds) }
        }
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(5_000)),
            timedTurns,
            speechToText,
            ModelAndTools(model, FakeCarTools(snapshot = gtiWithACatalystCode), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )

        fun guessAt(atMs: Long, words: String) {
            scope.launch {
                delay(atMs - clock.nowMs)
                speechToText.heardSoFar.emit(words)
            }
        }

        fun askedWords() = model.asked.map { (it.conversation.last() as ModelMessage.UserSaid).text }
    }

    private val aTurn = ScriptedTurns(2_000L to TurnEvent.UserStarted(), END_MS to TurnEvent.UserFinished(TurnEndReason.Early))

    @Test
    fun wordsThatLandAfterTheEndReplaceTheGuessAndAreKeptWhenTheFinalWordsMatch() = runTest {
        val call = Call(this, aTurn, wordsAfterEnd = listOf(120L to ASKED))
        call.guessAt(2_900, "any codes on")
        call.coordinator.call()
        assertEquals(listOf("any codes on", ASKED), call.askedWords())
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), call.marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(listOf(TurnMark.SpeculationKept((FINAL_MS - 120).milliseconds)), call.marks.all<TurnMark.SpeculationKept>())
        assertEquals(REPLY, call.coordinator.transcript.value.last().text)
    }

    @Test
    fun wordsAfterTheEndThatDifferFromTheFinalWordsAreDroppedAndTheFinalWordsAskedAfresh() = runTest {
        val call = Call(this, aTurn, final = "Any codes on my truck?", wordsAfterEnd = listOf(120L to ASKED))
        call.guessAt(2_900, "any codes on")
        call.coordinator.call()
        assertEquals(listOf("any codes on", ASKED, "Any codes on my truck?"), call.askedWords())
        assertEquals(emptyList(), call.marks.all<TurnMark.SpeculationKept>())
    }

    @Test
    fun theAnswerStartsSoonerWhenTheWordsLandBeforeTheFinalText() = runTest {
        suspend fun TestScope.askedAtMs(wordsAfterEnd: List<Pair<Long, String>>): Long {
            val call = Call(this, aTurn, wordsAfterEnd = wordsAfterEnd)
            call.guessAt(2_900, "any codes on")
            call.coordinator.call()
            return call.marks.all<TurnMark.FirstAudio>().single().afterLastWord.inWholeMilliseconds
        }
        val withoutLateWords = askedAtMs(emptyList())
        val withLateWords = askedAtMs(listOf(120L to ASKED))
        assertEquals(FINAL_MS - 120, withoutLateWords - withLateWords)
    }

    @Test
    fun wordsAfterTheEndAskNothingOnceTheUserTalksAgain() = runTest {
        val call = Call(this, ScriptedTurns(2_000L to TurnEvent.UserStarted(), END_MS to TurnEvent.UserFinished(TurnEndReason.Early), END_MS + 50 to TurnEvent.UserStarted()), wordsAfterEnd = listOf(120L to ASKED))
        call.guessAt(2_900, "any codes on")
        call.coordinator.call()
        assertEquals(listOf("any codes on"), call.askedWords())
    }

    private companion object {
        const val ASKED = "Any codes on my car?"
        const val REPLY = "You have one code."
        const val END_MS = 3_000L
        const val FINAL_MS = 250L
        const val MODEL_WAIT_MS = 350L
    }
}
