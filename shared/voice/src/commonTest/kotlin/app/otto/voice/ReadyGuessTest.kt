package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ReadyGuessTest {
    private class HeldTurn(private val scope: TestScope, vararg rounds: List<ModelEvent>, guess: String = "any codes on my car", nextTokenMs: Long = 0) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        private val turns = ScriptedTurns(2_000L to TurnEvent.UserStarted(), 2_500L to TurnEvent.UserPaused, 3_500L to TurnEvent.UserFinished(TurnEndReason.Finished))
        private val timedTurns = TurnDetection { windows, playing ->
            turns.events(windows, playing).onEach {
                when (it) {
                    TurnEvent.UserPaused -> timer.userPaused(SILENCE)
                    is TurnEvent.UserFinished -> timer.turnEnded(it.reason, SILENCE)
                    else -> Unit
                }
            }
        }
        private val speechToText = FakeSpeechToText(clock, heard = listOf("Any codes on my car?"))
        private val tools = FakeCarTools(mapOf(LOOK_UP.name to "P0420"), snapshot = gtiWithACatalystCode, takesMs = 0)
        private val coordinator = CallCoordinator(
            ScriptedVoice(quiet(6_000)),
            timedTurns,
            speechToText,
            ModelAndTools(FakeLanguageModel(clock, rounds.toList(), nextTokenMs = nextTokenMs), tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )
        val quickSoundsAfterLastWord: List<Duration?> get() = marks.all<TurnMark.AckPlayed>().map { it.afterLastWord }

        init {
            at(2_450) { speechToText.heardSoFar.emit(guess) }
        }

        suspend fun run() = apply { coordinator.call() }

        fun scanLandsAfterTheGuess() = apply { at(3_000) { tools.snapshot = gtiWithACatalystCode.copy(codes = emptyList()) } }

        private fun at(ms: Long, happens: suspend () -> Unit) {
            scope.launch {
                delay(ms)
                happens()
            }
        }
    }

    @Test
    fun aTurnWhoseGuessIsReadyGetsNoQuickSoundAndItsAnswerPlaysAtOnce() = runTest {
        val turn = HeldTurn(this, listOf(ModelEvent.Text("You have one code. "), ModelEvent.Text("It is P0420."), DONE)).run()
        assertEquals(emptyList(), turn.quickSoundsAfterLastWord)
        assertEquals(listOf(TurnMark.FirstAudio(FINAL_WORDS + VOICE, behindSound = Duration.ZERO)), turn.marks.all<TurnMark.FirstAudio>())
        assertEquals(1, turn.marks.all<TurnMark.SpeculationKept>().size)
    }

    @Test
    fun aFinishedGuessWithNoFullStopIsReadyToo() = runTest {
        assertEquals(emptyList(), HeldTurn(this, listOf(ModelEvent.Text("[tone:relaxed] Just the one"), DONE)).run().quickSoundsAfterLastWord)
    }

    @Test
    fun aGuessThatSpeaksBeforeItsToolCallIsReady() = runTest {
        val turn = HeldTurn(this, listOf(ModelEvent.Text("Let me check."), LOOK_UP, DONE), listOf(ModelEvent.Text("You have one code."), DONE)).run()
        assertEquals(emptyList(), turn.quickSoundsAfterLastWord)
    }

    @Test
    fun aGuessWhoseFirstSentenceIsInBoldIsReadyWhileItsSecondIsStillWritten() = runTest {
        val turn = HeldTurn(this, listOf(ModelEvent.Text("**Yes.** You can"), ModelEvent.Text(" drive it home."), DONE), nextTokenMs = 2_000).run()
        assertEquals(emptyList(), turn.quickSoundsAfterLastWord)
    }

    @Test
    fun aGuessWithHalfASentenceGetsTheQuickSoundAtOnce() = runTest {
        val turn = HeldTurn(this, listOf(ModelEvent.Text("You have one"), ModelEvent.Text(" code."), DONE), nextTokenMs = 2_000).run()
        assertEquals(listOf<Duration?>(FINAL_WORDS), turn.quickSoundsAfterLastWord)
    }

    @Test
    fun aGuessWithOnlyItsToneTagGetsTheQuickSoundAtOnce() = runTest {
        val turn = HeldTurn(this, listOf(ModelEvent.Text("[tone:relaxed] "), ModelEvent.Text("You have one code."), DONE), nextTokenMs = 2_000).run()
        assertEquals(listOf<Duration?>(FINAL_WORDS), turn.quickSoundsAfterLastWord)
    }

    @Test
    fun aGuessForOtherWordsGetsTheQuickSoundAtOnce() = runTest {
        val turn = HeldTurn(this, listOf(ModelEvent.Text("You have one code."), DONE), guess = "any codes").run()
        assertEquals(listOf<Duration?>(FINAL_WORDS), turn.quickSoundsAfterLastWord)
    }

    @Test
    fun aGuessThatStartsWithAToolCallGetsTheQuickSoundAtOnce() = runTest {
        val turn = HeldTurn(this, listOf(LOOK_UP, DONE), listOf(ModelEvent.Text("You have one code."), DONE)).run()
        assertEquals(listOf<Duration?>(FINAL_WORDS), turn.quickSoundsAfterLastWord)
    }

    @Test
    fun aReadyGuessThatIsDroppedGetsTheQuickSoundTwoHundredMillisecondsLater() = runTest {
        val turn = HeldTurn(this, listOf(ModelEvent.Text("You have one code."), DONE)).scanLandsAfterTheGuess().run()
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), turn.marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(listOf<Duration?>(FINAL_WORDS + 200.milliseconds), turn.quickSoundsAfterLastWord)
    }

    private companion object {
        val DONE = ModelEvent.Finished(ModelFinish.Stop)
        val LOOK_UP = ModelEvent.ToolCall("read_codes", emptyMap())
        val SILENCE = 300.milliseconds
        val FINAL_WORDS = 500.milliseconds
        val VOICE = 250.milliseconds
    }
}
