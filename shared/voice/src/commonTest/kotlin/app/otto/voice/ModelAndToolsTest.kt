package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ModelAndToolsTest {
    private val marks = RecordedMarks()
    private val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools = FakeCarTools(emptyMap())) =
        ModelAndTools(model, tools, TurnTimer(testScheduler.timeSource, marks))

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun aTurnWithNoToolIsOneModelRoundStreamedAsItComes() = runTest {
        val model = model(listOf(ModelEvent.Text("Your car "), ModelEvent.Text("looks fine.")))
        assertEquals(listOf("Your car ", "looks fine."), answerer(model).answer("How's my car?").toList())
        assertEquals(listOf(TurnMark.ModelFirstToken(1, 350.milliseconds)), marks.all<TurnMark.ModelFirstToken>())
    }

    @Test
    fun aToolCallRunsTheToolAndSendsItsResultInASecondRound() = runTest {
        val model = model(
            listOf(ModelEvent.Text("Let me check."), readCodes),
            listOf(ModelEvent.Text("You have P0420.")),
        )
        val tools = FakeCarTools(mapOf("read_codes" to "P0420"))
        val said = answerer(model, tools).answer("Any codes?").toList()
        assertEquals(listOf("Let me check.", "\n", "You have P0420."), said)
        assertEquals(listOf(readCodes), tools.ran)
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Any codes?"),
                ModelMessage.OttoSaid("Let me check."),
                ModelMessage.ToolCalled(readCodes),
                ModelMessage.ToolAnswered("read_codes", "P0420"),
            ),
            model.asked.last(),
        )
        assertEquals(listOf(1, 2), marks.all<TurnMark.ModelFirstToken>().map { it.round })
        assertEquals(listOf(TurnMark.ToolTime("read_codes", 12.milliseconds)), marks.all<TurnMark.ToolTime>())
    }

    @Test
    fun aModelThatNeverStopsCallingToolsFailsLoudly() = runTest {
        val model = model(listOf(readCodes))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420"))
        assertFailsWith<IllegalStateException> { answerer(model, tools).answer("Any codes?").toList() }
        assertEquals(ModelAndTools.MAX_ROUNDS, tools.ran.size)
    }

    @Test
    fun theNextTurnCarriesTheConversationSoFar() = runTest {
        val model = model(listOf(ModelEvent.Text("Hi.")))
        val answerer = answerer(model)
        answerer.answer("Hello").toList()
        answerer.answer("And now?").toList()
        assertEquals(
            listOf(ModelMessage.UserSaid("Hello"), ModelMessage.OttoSaid("Hi."), ModelMessage.UserSaid("And now?")),
            model.asked.last(),
        )
    }

    @Test
    fun aModelThatNeverAnswersTimesOutWithANamedErrorAndAMark() = runTest {
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(ModelEvent.Text("Too late."))), firstTokenMs = 60_000)
        val timeout = assertFailsWith<VendorTimeout> { answerer(model).answer("Any codes?").toList() }
        assertEquals(VendorWait.ModelFirstToken, timeout.wait)
        val waited = MODEL_FIRST_TOKEN_TIMEOUT_MS.milliseconds
        assertEquals(listOf(TurnMark.TimedOut(VendorWait.ModelFirstToken, waited)), marks.all<TurnMark.TimedOut>())
    }
}
