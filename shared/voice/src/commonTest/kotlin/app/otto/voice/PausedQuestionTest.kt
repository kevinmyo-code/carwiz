package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class PausedQuestionTest {
    private class Call(val scope: TestScope, turns: TurnDetection, heard: List<String> = listOf("Any codes", "on my car?")) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val speechToText = FakeSpeechToText(clock, heard = heard, finalTextMs = listOf(400, 200))
        val answerer = FakeAnswerer(clock, listOf("You have ", "one code."))
        val speechOut = FakeSpeechOut(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(5_000)),
            turns,
            speechToText,
            answerer,
            speechOut,
            FakeMemory(),
            TurnTimer(scope.testScheduler.timeSource, RecordedMarks()),
        )

        fun transcriptAt(atMs: Long): List<List<TranscriptLine>> {
            val seen = mutableListOf<List<TranscriptLine>>()
            scope.launch {
                delay(atMs)
                seen += coordinator.transcript.value.untimed()
            }
            return seen
        }
    }

    private val pauseThenResume = ScriptedTurns(
        1_000L to TurnEvent.UserStarted(),
        2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        2_200L to TurnEvent.UserStarted(),
        3_000L to TurnEvent.UserFinished(TurnEndReason.Early),
    )

    @Test
    fun theModelGetsTheWholeQuestionWhenTheUserResumesBeforeTheFirstPartsFinalTextArrives() = runTest {
        val call = Call(this, pauseThenResume)
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(3_200L, call.answerer.askedAtMs)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
    }

    @Test
    fun thePartsOfAPausedQuestionShowAsOneLine() = runTest {
        val call = Call(this, pauseThenResume)
        launch {
            delay(1_500)
            call.speechToText.heardSoFar.emit("Any")
            delay(1_100)
            call.speechToText.heardSoFar.emit("on my")
        }
        val whileResuming = call.transcriptAt(2_700L)
        call.coordinator.call()
        assertEquals(listOf(otto("Otto here!"), user("Any codes on my")), whileResuming.single())
        assertEquals(
            listOf(otto("Otto here!"), user("Any codes on my car?"), otto("You have one code.")),
            call.coordinator.transcript.value.untimed(),
        )
    }

    @Test
    fun aPartThatHeardNoWordsDropsOutOfTheQuestion() = runTest {
        val call = Call(this, pauseThenResume, heard = listOf("", "on my car?"))
        call.coordinator.call()
        assertEquals(listOf("on my car?"), call.answerer.asked)
        assertEquals(emptyList(), call.speechOut.apologisedAtMs)
    }

    @Test
    fun aQuestionOttoAlreadyAnsweredIsNotAskedAgainAfterABargeIn() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_800L to TurnEvent.BargeIn,
            2_800L to TurnEvent.UserStarted(),
            3_500L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        val call = Call(this, turns)
        launch {
            delay(2_850)
            call.speechToText.heardSoFar.emit("on my")
        }
        call.coordinator.call()
        assertEquals(listOf("Any codes", "on my car?"), call.answerer.asked)
        assertEquals(
            listOf(otto("Otto here!"), user("Any codes"), otto("You have "), user("on my car?"), otto("You have one code.")),
            call.coordinator.transcript.value.untimed(),
        )
    }

    private fun user(text: String) = TranscriptLine(TranscriptLine.Who.User, text)

    private fun otto(text: String) = TranscriptLine(TranscriptLine.Who.Otto, text)
}
