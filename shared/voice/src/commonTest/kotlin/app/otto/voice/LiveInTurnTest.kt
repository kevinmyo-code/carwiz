package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class LiveInTurnTest {
    private val marks = RecordedMarks()
    private val lines = mutableListOf<String>()
    private val clearCodes = ModelEvent.ToolCall("reset_light", emptyMap())
    private val idle = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(engineSpeed(9 to 790.0).copy(judged = JudgedReading(GaugeMeaning.IdlesNormally, 790.0)), coolant(7 to 91.6)))
    private val revving = LiveWindow(secondsIn(20), LiveState.Sampling(emptyList()), listOf(engineSpeed(19 to 3100.0).copy(judged = JudgedReading(GaugeMeaning.EngineRunning, 3100.0)), coolant(18 to 92.0)))
    private val noAdapter = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())

    private fun TestScope.answerer(model: LanguageModel, tools: CarTools) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, TurnMarkLog(lines::add)), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun everyRoundOfATurnSendsTheSnapshotTakenWhenTheTurnStarted() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"), window = idle, windowAfter = mapOf("reset_light" to revving))
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf(idle.note(), idle.note()), model.asked.map { it.live })
    }

    @Test
    fun theNextTurnTakesAFreshSnapshot() = runTest {
        val model = model(listOf(ModelEvent.Text("Idling.")))
        val tools = FakeCarTools(window = idle)
        val answerer = answerer(model, tools)
        answerer.answer(ModelMessage.UserSaid("What's the idle?")).words()
        tools.window = revving
        answerer.answer(ModelMessage.UserSaid("What is it now?")).words()
        val notes = model.asked.map { it.live.text }
        assertTrue("- engine speed: idling normally, 790 rpm" in notes[0], notes[0])
        assertTrue("- engine speed: running, 3100 rpm" in notes[1], notes[1])
    }

    @Test
    fun aGuessIsKeptWhenOnlyTheLiveValuesChangedAndItsSnapshotServesTheWholeTurn() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"), window = idle)
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks).apply { turnEnded(TurnEndReason.Early, Duration.ZERO) }, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("clear my codes"))
        delay(200)
        tools.window = revving
        answerer.answer(ModelMessage.UserSaid("Clear my codes."), speculation).words()
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
        assertEquals(emptyList(), marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(listOf(idle.note(), idle.note()), model.asked.map { it.live })
    }

    @Test
    fun finalWordsThatDifferFromTheGuessDecideWhichNumbersTheNoteHolds() = runTest {
        val model = model(listOf(ModelEvent.Text("Fine.")), listOf(ModelEvent.Text("Fine.")))
        val answerer = answerer(model, FakeCarTools(window = idle))
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("how's the coolant"))
        delay(200)
        answerer.answer(ModelMessage.UserSaid("How's the coolant hose look, and what's the idle?"), speculation).words()
        val (guessed, final) = model.asked.map { it.live.text }
        assertTrue("- coolant temperature: 92 °C" in guessed && "790" !in guessed, guessed)
        assertTrue("- coolant temperature: 92 °C" in final && "- engine speed: idling normally, 790 rpm" in final, final)
    }

    @Test
    fun aNumberAskedForInTheFinalWordsOnlyReachesTheNote() = runTest {
        val model = model(listOf(ModelEvent.Text("Fine.")), listOf(ModelEvent.Text("Fine.")))
        val answerer = answerer(model, FakeCarTools(window = idle))
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("how is it"))
        delay(200)
        answerer.answer(ModelMessage.UserSaid("How is it idling?"), speculation).words()
        assertEquals(listOf(false, true), model.asked.map { "790 rpm" in it.live.text })
    }

    @Test
    fun eachTurnLogsTheBlockSizeAndTheNewestValuesAgeOnceWithNoValues() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"), window = idle)
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        val logged = lines.filter { it.startsWith("live_in_turn") }
        assertEquals(listOf("live_in_turn chars=${idle.note().text.length} newest_age_ms=1000 state=sampling"), logged)
        assertFalse("790" in logged.single())
    }

    @Test
    fun aTurnWithNoAdapterLogsNoAgeAndTellsOttoThereIsNoLiveData() = runTest {
        val model = model(listOf(ModelEvent.Text("I can't see live data.")))
        answerer(model, FakeCarTools(window = noAdapter)).answer(ModelMessage.UserSaid("What's the coolant temperature?")).words()
        val block = model.asked.single().live
        assertEquals(listOf("live_in_turn chars=${block.text.length} newest_age_ms=none state=no_adapter"), lines.filter { it.startsWith("live_in_turn") })
        assertEquals(
            "Live data the app added to this turn. The user did not say it.\nLive data is not available: the adapter is not connected.",
            block.text,
        )
    }
}
