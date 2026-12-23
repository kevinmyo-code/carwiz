package app.otto.voice

import app.otto.model.Vin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GuestSwitchStepTest {
    private val garage = FakeCarTools(mapOf("save_car_details" to "Saved."), snapshot = gtiWithACatalystCode)
    private val withAVin = ModelEvent.ToolCall("use_another_car", mapOf("vin" to "1HGCM82633A004352", "reason" to "buying"))

    private fun TestScope.answerer(model: FakeLanguageModel, reads: GuestReads = noGuestReads) = ModelAndTools(
        model, CallCarTools(garage, reads, { TimeZone.UTC }), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {},
        SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
    )

    private suspend fun TestScope.wordsWhenTheLookupTakes(ms: Long): List<String> {
        val reads = object : GuestReads by noGuestReads {
            override suspend fun lookUp(vin: Vin): GuestVin {
                delay(ms)
                return GuestVin.LookedUp(vin, VinLookup.UnknownVin)
            }
        }
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(withAVin), listOf(ModelEvent.Text("It's not on file."))))
        return answerer(model, reads).answer(ModelMessage.UserSaid("Here's the VIN.")).words()
    }

    @Test
    fun aSlowVinLookupIsNotSilent() = runTest {
        assertEquals(listOf(OttoBrief.CHECKING_THE_CAR, "\n", "It's not on file."), wordsWhenTheLookupTakes(3_000))
    }

    @Test
    fun aQuickVinLookupGetsNoCheckingLine() = runTest {
        assertEquals(listOf("It's not on file."), wordsWhenTheLookupTakes(50))
    }

    @Test
    fun aSaveInTheSameStepAsASwitchToAGuestCarNeverReachesTheGarageCar() = runTest {
        val save = ModelEvent.ToolCall("save_car_details", mapOf("make" to "Chrysler", "model" to "Pacifica"))
        val switch = ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "model" to "Pacifica", "reason" to "friend"))
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(save, switch), listOf(ModelEvent.Text("Got it."))))
        answerer(model).answer(ModelMessage.UserSaid("It's my friend's Pacifica.")).toList()
        assertEquals(emptyList(), garage.ran)
        assertEquals(ModelMessage.ToolAnswered("save_car_details", CallCarTools.NOT_SAVED), model.asked.last().conversation.first { it is ModelMessage.ToolAnswered })
    }
}
