package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class AnswerSpeedGateTest {
    private data class Vendors(val finalTextMs: List<Long>, val firstTokenMs: List<Long>, val firstAudioMs: List<Long>)

    private val onBudget = Vendors(
        finalTextMs = listOf(120, 180, 100, 150),
        firstTokenMs = listOf(300, 380, 260, 340),
        firstAudioMs = listOf(180, 220, 160, 200),
    )

    private val legionCloudSpeech = onBudget.copy(firstAudioMs = listOf(780))

    private class ScriptedCall(scope: TestScope, vendors: Vendors, interims: List<String> = emptyList()) {
        val marks = RecordedMarks()
        val clock = TestClock(scope.testScheduler.timeSource)
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val voice = ScriptedVoice(
            quiet(3_000),
            speech(1_000),
            quiet(3_000),
            speech(1_200),
            quiet(3_000),
            speech(800),
            quiet(3_000),
            speech(1_000),
            quiet(3_000),
        )
        val speechToText = FakeSpeechToText(clock, warmUpMs = listOf(500), finalTextMs = vendors.finalTextMs, interims = interims)
        val model = FakeLanguageModel(
            clock,
            listOf(
                listOf(ModelEvent.Text("You have one code, P0420.")),
                listOf(ModelEvent.Text("It points at the catalytic converter.")),
                listOf(ModelEvent.Text("Safe to drive for now.")),
                listOf(ModelEvent.Text("A shop can test it this week.")),
            ),
            warmUpMs = 900,
            firstTokenMs = vendors.firstTokenMs,
        )
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode, takesMs = PLAYBOOK_MS)
        val textToSpeech = FakeTextToSpeech(clock, warmUpMs = 600, firstAudioMs = listOf(vendors.firstAudioMs.first()) + vendors.firstAudioMs)
        val speaker = FakeSpeaker(clock)
        val coordinator = CallCoordinator(
            voice,
            TurnDetector(voice, FakeTurnEndModel(takesMs = 100, score = 0.97f), timer),
            speechToText,
            ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(textToSpeech, speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )

        fun answerFirstWords(): List<Duration> {
            val perTurn = marks.all<TurnMark.FirstAudio>().map { it.afterLastWord }
            assertEquals(TURNS, perTurn.size, "turns answered")
            return perTurn
        }

        fun averageAnswerFirstWord(): Duration = answerFirstWords().reduce(Duration::plus) / TURNS
    }

    private fun passesTheGate(average: Duration) = average <= AVERAGE_ANSWER_FIRST_WORD_BUDGET_MS.milliseconds

    @Test
    fun theAverageTurnFromTheUsersLastWordToOttosFirstWordIsWithinTheBudget() = runTest {
        val call = ScriptedCall(this, onBudget)
        call.coordinator.call()
        val average = call.averageAnswerFirstWord()
        assertTrue(passesTheGate(average), "average $average, budget $AVERAGE_ANSWER_FIRST_WORD_BUDGET_MS ms")
    }

    @Test
    fun theGateFailsACallWithLegionsCloudSpeechLatency() = runTest {
        val call = ScriptedCall(this, legionCloudSpeech)
        call.coordinator.call()
        val average = call.averageAnswerFirstWord()
        assertFalse(passesTheGate(average), "average $average passed a $AVERAGE_ANSWER_FIRST_WORD_BUDGET_MS ms budget")
    }

    @Test
    fun eachTurnRunsFromTheUsersLastWordThroughEveryStageToTheAnswersFirstAudio() = runTest {
        val call = ScriptedCall(this, onBudget)
        call.coordinator.call()
        val endOfTurn = 292L
        val expected = (0 until TURNS).map { turn ->
            (endOfTurn + onBudget.finalTextMs[turn] + PLAYBOOK_MS + onBudget.firstTokenMs[turn] + onBudget.firstAudioMs[turn]).milliseconds
        }
        assertEquals(expected, call.answerFirstWords())
    }

    @Test
    fun aStableInterimStartsTheModelAtThePauseMarkSoNoTurnWaitsForTheFinalText() = runTest {
        val call = ScriptedCall(this, onBudget, interims = listOf("any codes on my car"))
        call.coordinator.call()
        val pauseMark = 192L
        val endOfTurn = 292L
        val expected = (0 until TURNS).map { turn -> (pauseMark + PLAYBOOK_MS + onBudget.firstTokenMs[turn] + onBudget.firstAudioMs[turn]).milliseconds }
        assertEquals(expected, call.answerFirstWords())
        assertEquals(onBudget.finalTextMs.map { (it + endOfTurn - pauseMark).milliseconds }, call.marks.all<TurnMark.SpeculationKept>().map { it.saved })
        assertEquals(TURNS, call.model.asked.size)
    }

    @Test
    fun everyTurnIsAnsweredInOneModelRequestFromThePreloadedCarAndThePlaybookOfItsCode() = runTest {
        val call = ScriptedCall(this, onBudget)
        call.coordinator.call()
        assertEquals(List(TURNS) { gtiWithACatalystCode }, call.model.asked.map { it.car })
        assertEquals(List(TURNS) { ModelEvent.ToolCall("code_playbook", mapOf("code" to "P0420")) }, call.tools.ran)
    }

    @Test
    fun ottoHereFollowsTheRingBeforeAnyVendorRespondsAndIsMeasured() = runTest {
        val call = ScriptedCall(this, onBudget)
        call.coordinator.call()
        val (ring, pickup) = call.speaker.played
        assertEquals(FakeSpeaker.Played(0, "ring_1", 0), ring)
        assertEquals(0L to 800L, pickup.atMs to pickup.heardAtMs)
        assertTrue(clip(pickup.what) in FakeClipLibrary.recorded.getValue(ClipKind.Pickup), "played $pickup")
        assertEquals(listOf(TurnMark.Pickup(Duration.ZERO)), call.marks.all<TurnMark.Pickup>())
        val vendorsReady = listOf(call.speechToText.readyAtMs, call.textToSpeech.readyAtMs, call.model.readyAtMs)
        assertTrue(vendorsReady.all { it != null && it > 0 }, "vendors ready at $vendorsReady")
    }

    private companion object {
        const val TURNS = 4
        const val PLAYBOOK_MS = 12L
    }
}
