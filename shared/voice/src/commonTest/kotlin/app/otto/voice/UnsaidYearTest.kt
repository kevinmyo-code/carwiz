package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class UnsaidYearTest {
    private val m3In2003 = ModelEvent.ToolCall("use_another_car", mapOf("make" to "BMW", "model" to "M3", "year" to "2003", "reason" to "friend"))

    @Test
    fun aGuestCarNamedWithoutAYearKeepsNoYearTheModelMadeUp() = runTest {
        val (tools, model) = call(listOf(m3In2003), "It's my friend's E46 M3.")
        assertEquals("BMW M3", tools.car().name)
        assertTrue(lastToolAnswer(model).contains("has not said this car's year"))
    }

    @Test
    fun aYearTheUserSaidIsKept() = runTest {
        val (tools, _) = call(listOf(m3In2003), "It's my friend's 2003 M3.")
        assertEquals("2003 BMW M3", tools.car().name)
    }

    @Test
    fun aYearTheUserSaidOnAnEarlierTurnIsKept() = runTest {
        val (tools, _) = call(listOf(m3In2003), "My friend's M3, an oh three.", "Yes, the BMW.")
        assertEquals("2003 BMW M3", tools.car().name)
    }

    private suspend fun TestScope.call(calls: List<ModelEvent.ToolCall>, vararg said: String): Pair<CallCarTools, FakeLanguageModel> {
        val replies = said.dropLast(1).map { listOf(ModelEvent.Text("Okay.")) } + listOf(calls, listOf(ModelEvent.Text("Got it.")))
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), replies)
        val tools = CallCarTools(FakeCarTools(snapshot = gtiWithACatalystCode), noGuestReads, { TimeZone.UTC })
        val answerer = ModelAndTools(
            model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {},
            SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
        )
        said.forEach { answerer.answer(ModelMessage.UserSaid(it)).toList() }
        return tools to model
    }

    private fun lastToolAnswer(model: FakeLanguageModel): String =
        model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().last().result
}
