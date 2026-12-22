package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ConfirmQuestionThroughNoiseTest {
    private class ClearingCarTools : CarTools by FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.ConnectedNow("OBDLink CX")) {
        var clears = 0
            private set

        override suspend fun clearCheck(): ClearStart = ClearStart.Ready(listOf("P0420"))

        override suspend fun clearCodes(): ClearOutcome = ClearOutcome.Sent(ClearSent.Cleared).also { clears++ }
    }

    private val askToClear = 1_000L..2_000L to "Clear the light."
    private val noiseOverTheQuestion = 5_000L..5_300L to ""

    private suspend fun TestScope.clearsAfter(vararg heard: Pair<LongRange, String>): Int {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val tools = ClearingCarTools()
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.ToolCall(OttoTool.ClearCodes.toolName, emptyMap())), listOf(ModelEvent.Text("Okay."))))
        CallCoordinator(
            ScriptedVoice(),
            OnsetTurns(heard.map { it.first }, endsAtMs = 60_000),
            FakeSpeechToText(clock, heard = heard.map { it.second }),
            ModelAndTools(
                model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {},
                SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
            ),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock, audioMs = 3_000), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        ).call()
        return tools.clears
    }

    @Test
    fun aYesClearsOnceOttoHasAskedTheWholeQuestionAgainAfterANoise() = runTest {
        assertEquals(1, clearsAfter(askToClear, noiseOverTheQuestion, 25_000L..25_600L to "Yes."))
    }

    @Test
    fun aYesClearsAfterTwoNoisesOverTheQuestion() = runTest {
        assertEquals(1, clearsAfter(askToClear, noiseOverTheQuestion, 10_000L..10_300L to "", 30_000L..30_600L to "Yes."))
    }

    @Test
    fun aYesBeforeTheUserHasHeardTheWholeQuestionClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, 5_000L..5_600L to "Yes."))
    }

    @Test
    fun aYesBeforeOttoHasAskedTheWholeQuestionAgainClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, noiseOverTheQuestion, 10_000L..10_600L to "Yes."))
    }

    @Test
    fun aYesRightAfterANoiseBeforeOttoTalksAgainClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, noiseOverTheQuestion, 5_400L..6_000L to "Yes."))
    }
}
