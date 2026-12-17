package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class SaveClaimTest {
    private val saveEngine = ModelEvent.ToolCall("save_car_details", mapOf("engine_liters" to "2.4"))

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun aReplyThatSaysItSavedWithNoToolCallGetsOneMoreRoundToSaveIt() = runTest {
        val model = model(listOf(ModelEvent.Text("Got it, I've updated your car details.")), listOf(saveEngine), listOf(ModelEvent.Text("")))
        val tools = FakeCarTools(mapOf("save_car_details" to "Saved: engine 2.4 L."))
        answerer(model, tools).answer(ModelMessage.UserSaid("My Accord has the 2.4 liter four cylinder.")).words()
        assertEquals(listOf(saveEngine), tools.ran)
        assertTrue(SaveClaim.NOTHING_SAVED in model.asked[1].conversation, model.asked[1].conversation.toString())
    }

    @Test
    fun aReplyThatClaimsNoSaveIsOneRound() = runTest {
        val model = model(listOf(ModelEvent.Text("A 2.4 liter is a solid engine.")))
        val tools = FakeCarTools()
        answerer(model, tools).answer(ModelMessage.UserSaid("My Accord has the 2.4 liter four cylinder.")).words()
        assertEquals(1, model.asked.size)
        assertEquals(emptyList(), tools.ran)
    }

    @Test
    fun aSaveClaimAfterAToolCallIsBacked() {
        val turn = listOf(
            ModelMessage.UserSaid("Oil changed today."),
            ModelMessage.ToolCalled(ModelEvent.ToolCall("log_service", emptyMap())),
            ModelMessage.ToolAnswered("log_service", "Saved."),
            ModelMessage.OttoSaid("I've logged it."),
        )
        assertEquals(false, SaveClaim.unbacked(turn))
        listOf("Okay, I noted that.", "Got it, I have that saved.", "That's saved.", "I've updated your car details.").forEach {
            assertEquals(true, SaveClaim.unbacked(listOf(ModelMessage.UserSaid("It's the 2.4."), ModelMessage.OttoSaid(it))), it)
        }
        listOf("I have not saved anything.", "A 2.4 liter is a solid engine.").forEach {
            assertEquals(false, SaveClaim.unbacked(listOf(ModelMessage.UserSaid("It's the 2.4."), ModelMessage.OttoSaid(it))), it)
        }
    }
}
