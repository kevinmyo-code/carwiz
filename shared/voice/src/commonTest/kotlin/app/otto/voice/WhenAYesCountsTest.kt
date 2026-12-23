package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class WhenAYesCountsTest {
    private class ClearingCarTools : CarTools by FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.ConnectedNow("OBDLink CX")) {
        var clears = 0
            private set

        override suspend fun clearCheck(): ClearStart = ClearStart.Ready(listOf("P0420"))

        override suspend fun clearCodes(): ClearOutcome = ClearOutcome.Sent(ClearSent.Cleared).also { clears++ }
    }

    private val askToClear = 1_000L..2_000L to "Clear the light."
    private val noiseOverTheQuestion = 5_000L..5_300L to ""
    private val asTheQuestionBegins = QUESTION_BEGINS_MS + 400..QUESTION_BEGINS_MS + 600

    private suspend fun TestScope.clearsAfter(vararg heard: Pair<LongRange, String>, alertAtMs: Long? = null, yesTakesMs: Long = 200): Int {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val tools = ClearingCarTools()
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.ToolCall(OttoTool.ClearCodes.toolName, emptyMap())), listOf(ModelEvent.Text("Okay."))))
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(CALL_MS.toInt())),
            OnsetTurns(heard.map { it.first }, endsAtMs = CALL_MS),
            FakeSpeechToText(clock, heard = heard.map { it.second }, finalTextMs = listOf(200, yesTakesMs)),
            ModelAndTools(
                model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {},
                SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
            ),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock, audioMs = 3_000), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
            guard = CallGuard(RecordedTalk(), { TimeZone.UTC }),
        )
        alertAtMs?.let {
            launch {
                delay(it)
                coordinator.alerted(RaisedAlert(CarAlert.HotEngine(coolant = 117, limit = 115, unit = TemperatureUnit.Celsius)) {}, promised = true)
            }
        }
        coordinator.call()
        return tools.clears
    }

    @Test
    fun aYesClearsOnceOttoHasAskedTheWholeQuestion() = runTest {
        assertEquals(1, clearsAfter(askToClear, 20_000L..20_600L to "Yes."))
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
    fun aYesOverASentenceBeforeTheQuestionGoesByAndALaterYesStillClears() = runTest {
        assertEquals(1, clearsAfter(askToClear, 5_000L..5_200L to "Yes.", 20_000L..20_600L to "Yes."))
    }

    @Test
    fun aYesOverTheQuestionItselfClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, QUESTION_BEGINS_MS + 1_000..QUESTION_BEGINS_MS + 1_200 to "Yes."))
    }

    @Test
    fun aYesAsTheQuestionBeginsClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, QUESTION_BEGINS_MS + 100..QUESTION_BEGINS_MS + 300 to "Yes."))
    }

    @Test
    fun aYesAfterTheQuestionClearsEvenWhenAnEarlierYesCameAsItBegan() = runTest {
        assertEquals(1, clearsAfter(askToClear, asTheQuestionBegins to "Yes.", QUESTION_BEGINS_MS + 3_700..QUESTION_BEGINS_MS + 4_200 to "Yes."))
    }

    @Test
    fun aYesBegunDuringTheQuestionClearsNothingWhenItsWordsComeAfterIt() = runTest {
        assertEquals(0, clearsAfter(askToClear, asTheQuestionBegins to "Yes please.", yesTakesMs = 2_800))
    }

    @Test
    fun aYesBegunDuringTheQuestionClearsNothingWhenANoiseFollowsTheQuestion() = runTest {
        val rightAfterTheQuestion = QUESTION_BEGINS_MS + 3_100..QUESTION_BEGINS_MS + 3_300
        assertEquals(0, clearsAfter(askToClear, asTheQuestionBegins to "Yes.", rightAfterTheQuestion to "", yesTakesMs = 2_800))
    }

    @Test
    fun aYesRightAfterANoiseBeforeOttoTalksAgainClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, noiseOverTheQuestion, 5_400L..6_000L to "Yes."))
    }

    @Test
    fun aYesToStillThereClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, 52_000L..52_600L to "Yes."))
    }

    @Test
    fun anOkayToADrivingAlertClearsNothing() = runTest {
        assertEquals(0, clearsAfter(askToClear, 30_000L..30_600L to "Okay.", alertAtMs = 20_000))
    }

    private companion object {
        const val CALL_MS = 60_000L
        const val QUESTION_BEGINS_MS = 12_000L
    }
}
