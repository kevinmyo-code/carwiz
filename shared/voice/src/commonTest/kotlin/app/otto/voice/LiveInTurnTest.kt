package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LiveInTurnTest {
    private val marks = RecordedMarks()
    private val lines = mutableListOf<String>()
    private val clearCodes = ModelEvent.ToolCall("clear_codes", emptyMap())
    private val idle = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(engineSpeed(9 to 790.0), coolant(7 to 91.6)))
    private val revving = LiveWindow(secondsIn(20), LiveState.Sampling(emptyList()), listOf(engineSpeed(19 to 3100.0), coolant(18 to 92.0)))
    private val noAdapter = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), TurnTimer(testScheduler.timeSource, TurnMarkLog(lines::add)), unusedConsultant, {})

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun everyRoundOfATurnSendsTheSnapshotTakenWhenTheTurnStarted() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"), window = idle, windowAfter = mapOf("clear_codes" to revving))
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf(LiveBlock.of(idle), LiveBlock.of(idle)), model.asked.map { it.live })
    }

    @Test
    fun theNextTurnTakesAFreshSnapshot() = runTest {
        val model = model(listOf(ModelEvent.Text("Idling.")))
        val tools = FakeCarTools(window = idle)
        val answerer = answerer(model, tools)
        answerer.answer(ModelMessage.UserSaid("What's the idle?")).toList()
        tools.window = revving
        answerer.answer(ModelMessage.UserSaid("And now?")).toList()
        assertEquals(listOf(LiveBlock.of(idle), LiveBlock.of(revving)), model.asked.map { it.live })
    }

    @Test
    fun aGuessIsKeptWhenOnlyTheLiveValuesChangedAndItsSnapshotServesTheWholeTurn() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"), window = idle)
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), TurnTimer(testScheduler.timeSource, marks).apply { turnEnded(TurnEndReason.Early, Duration.ZERO) }, unusedConsultant, {})
        val speculation = answerer.speculate(this, ModelMessage.UserSaid("clear my codes"))
        delay(200)
        tools.window = revving
        answerer.answer(ModelMessage.UserSaid("Clear my codes."), speculation).toList()
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
        assertEquals(emptyList(), marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(listOf(LiveBlock.of(idle), LiveBlock.of(idle)), model.asked.map { it.live })
    }

    @Test
    fun eachTurnLogsTheBlockSizeAndTheNewestValuesAgeOnceWithNoValues() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"), window = idle)
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        val logged = lines.filter { it.startsWith("live_in_turn") }
        assertEquals(listOf("live_in_turn chars=${LiveBlock.of(idle).text.length} newest_age_ms=1000 state=sampling"), logged)
        assertFalse("790" in logged.single())
    }

    @Test
    fun aTurnWithNoAdapterLogsNoAgeAndTellsOttoThereIsNoLiveData() = runTest {
        val model = model(listOf(ModelEvent.Text("I can't see live data.")))
        answerer(model, FakeCarTools(window = noAdapter)).answer(ModelMessage.UserSaid("What's the coolant temperature?")).toList()
        val block = model.asked.single().live
        assertEquals(listOf("live_in_turn chars=${block.text.length} newest_age_ms=none state=no_adapter"), lines.filter { it.startsWith("live_in_turn") })
        assertEquals(
            "Live data the app added to this turn. The user did not say it.\nLive data is not available: the adapter is not connected.",
            block.text,
        )
    }

    @Test
    fun theBlockGivesTheNewestValueOfEachWithItsAgeAndWhatTheCarDoesNotReport() {
        val live = LiveWindow(secondsIn(10), notOnThisCar, listOf(engineSpeed(8 to 790.0, 9 to 2150.25), coolant(7 to 91.6)))
        assertEquals(
            """
            Live data the app added to this turn. The user did not say it.
            Live values now, newest reading of each:
            - engine speed: 2150 rpm, 1 s ago
            - coolant temperature: 92 °C, 3 s ago
            Not supported by this car: fuel level, mass air flow.
            Values are read one at a time, about a second apart, so they are not simultaneous.
            """.trimIndent(),
            LiveBlock.of(live).text,
        )
    }

    @Test
    fun liveDataThatIsOnButHasNoValueYetNeverReadsAsNormal() {
        val block = LiveBlock.of(LiveWindow(secondsIn(0), LiveState.Sampling(emptyList()), emptyList()))
        assertTrue("Live data is on, but no value has been read yet." in block.text, block.text)
        assertEquals(null, block.newestAge)
    }

    @Test
    fun theNewestAgeIgnoresAReadThatFailed() {
        val speed = LiveSeries("vehicle speed", "mph", 0, listOf(LivePoint.Value(secondsIn(1), 40.0), LivePoint.Failed(secondsIn(2), "no data")))
        assertEquals(2.seconds, LiveBlock.of(LiveWindow(secondsIn(3), LiveState.Sampling(emptyList()), listOf(speed))).newestAge)
    }
}
