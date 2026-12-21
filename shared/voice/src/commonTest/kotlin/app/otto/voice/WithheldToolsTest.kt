package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class WithheldToolsTest {
    private val marks = RecordedMarks()
    private val heat = ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 243, limit = 239, unit = TemperatureUnit.Fahrenheit)))
    private val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())
    private val runningHot = ModelEvent.Text("Your engine's running hot.")

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    @Test
    fun aTurnThatMayNotUseToolsStillDeclaresThem() = runTest {
        val model = model(listOf(runningHot))
        answerer(model, FakeCarTools()).answer(heat).words()
        assertEquals(listOf(ToolUse.Withheld), model.asked.map { it.toolUse })
        assertEquals(emptyList(), marks.all<TurnMark.ToolRefused>())
    }

    @Test
    fun aWithheldToolCalledWithNoWordsIsNotRunAndTheTurnIsAskedAgainWithNoToolsDeclared() = runTest {
        val model = model(listOf(connect), listOf(runningHot))
        val tools = FakeCarTools(mapOf("connect_adapter" to "connected"))
        val said = answerer(model, tools).answer(heat).words()
        assertEquals(listOf("Your engine's running hot."), said)
        assertEquals(listOf(ToolUse.Withheld, ToolUse.Undeclared), model.asked.map { it.toolUse })
        assertEquals(emptyList(), tools.ran)
        assertEquals(listOf(TurnMark.ToolRefused(1, "connect_adapter")), marks.all<TurnMark.ToolRefused>())
        assertFalse(model.asked.last().conversation.any { it is ModelMessage.ToolCalled })
    }

    @Test
    fun wordsSaidBeforeAWithheldToolCallStandAndTheCallIsDropped() = runTest {
        val model = model(listOf(runningHot, connect))
        val tools = FakeCarTools(mapOf("connect_adapter" to "connected"))
        val said = answerer(model, tools).answer(heat).words()
        assertEquals(listOf("Your engine's running hot."), said)
        assertEquals(1, model.asked.size)
        assertEquals(emptyList(), tools.ran)
        assertEquals(listOf(TurnMark.ToolRefused(1, "connect_adapter")), marks.all<TurnMark.ToolRefused>())
    }

    @Test
    fun onlyAWithheldRequestEndsWithTheNoteToAnswerWithoutTools() = runTest {
        val model = model(listOf(connect), listOf(runningHot))
        answerer(model, FakeCarTools(mapOf("connect_adapter" to "connected"))).answer(heat).words()
        val (withheld, undeclared) = model.asked.map { ModelPrompt.turns(it) }
        assertEquals(PromptTurn.Note(ModelPrompt.ANSWER_WITHOUT_TOOLS), withheld.last())
        assertFalse(PromptTurn.Note(ModelPrompt.ANSWER_WITHOUT_TOOLS) in undeclared)
    }
}
