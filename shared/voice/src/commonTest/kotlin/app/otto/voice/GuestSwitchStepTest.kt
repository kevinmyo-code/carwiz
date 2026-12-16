package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GuestSwitchStepTest {
    @Test
    fun aSaveInTheSameStepAsASwitchToAGuestCarNeverReachesTheGarageCar() = runTest {
        val save = ModelEvent.ToolCall("save_car_details", mapOf("make" to "Chrysler", "model" to "Pacifica"))
        val switch = ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "model" to "Pacifica", "reason" to "friend"))
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(save, switch), listOf(ModelEvent.Text("Got it."))))
        val garage = FakeCarTools(mapOf("save_car_details" to "Saved."), snapshot = gtiWithACatalystCode)
        val tools = CallCarTools(garage, noGuestReads, { TimeZone.UTC })
        val answerer = ModelAndTools(
            model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {},
            SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
        )
        answerer.answer(ModelMessage.UserSaid("It's my friend's Pacifica.")).toList()
        assertEquals(emptyList(), garage.ran)
        assertEquals(ModelMessage.ToolAnswered("save_car_details", CallCarTools.NOT_SAVED), model.asked.last().conversation.first { it is ModelMessage.ToolAnswered })
    }
}
