package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Miles
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class PhotoOdometerTest {
    private val book = RecordingBook()
    private val now = Instant.parse("2026-12-17T18:00:00Z")
    private val readOffTheDash = ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "84213"))
    private val confirmed = ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "84213", "odometer_confirmed" to "true"))

    private fun TestScope.answerer(vararg rounds: List<ModelEvent>): Pair<ModelAndTools, FakeLanguageModel> {
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())
        val tools = SavingCarTools(gtiNotSetUp, gtiNotSetUp, now, book)
        val answerer = ModelAndTools(
            model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()),
            unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
        )
        return answerer to model
    }

    private fun answered(model: FakeLanguageModel): String =
        model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().last().result

    @Test
    fun anOdometerReadFromAPhotoIsReadBackAndNotSaved() = runTest {
        val (answerer, model) = answerer(listOf(readOffTheDash), listOf(ModelEvent.Text("I see 84,213 miles on the dash, want me to save that?")))
        answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList()
        assertEquals(emptyList(), book.saved)
        assertTrue("I see 84,213 miles on the dash, want me to save that?" in answered(model), answered(model))
    }

    @Test
    fun aPhotoSentOnWithTheNextSpokenTurnIsStillReadBack() = runTest {
        val (answerer, _) = answerer(listOf(ModelEvent.Text("Hi.")), listOf(readOffTheDash), listOf(ModelEvent.Text("Want me to save that?")))
        val showing = launch { answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList() }
        delay(100)
        showing.cancel()
        answerer.answer(ModelMessage.UserSaid("What do you see?")).toList()
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun aPhotoTurnCannotConfirmItsOwnReading() = runTest {
        val (answerer, model) = answerer(listOf(confirmed), listOf(ModelEvent.Text("Want me to save that?")))
        answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList()
        assertEquals(emptyList(), book.saved)
    }

    @Test
    fun theReadingIsSavedOnceTheUserSaysYes() = runTest {
        val (answerer, _) = answerer(listOf(readOffTheDash), listOf(ModelEvent.Text("Want me to save that?")), listOf(confirmed), listOf(ModelEvent.Text("Saved.")))
        answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList()
        answerer.answer(ModelMessage.UserSaid("Yes, save it.")).toList()
        assertEquals(listOf(SavedDetails(CarDetails.None, Miles(84_213))), book.saved)
    }

    @Test
    fun otherDetailsReadFromAPhotoStillSaveWithoutTheOdometer() = runTest {
        val withMake = ModelEvent.ToolCall("save_car_details", mapOf("make" to "Volkswagen", "odometer_miles" to "84213"))
        val (answerer, _) = answerer(listOf(withMake), listOf(ModelEvent.Text("Want me to save the miles?")))
        answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList()
        assertEquals(listOf(SavedDetails(CarDetails("Volkswagen", null, null, null, null), null)), book.saved)
    }

    @Test
    fun anOdometerTheUserSaysIsSavedAtOnce() = runTest {
        val (answerer, _) = answerer(listOf(readOffTheDash), listOf(ModelEvent.Text("Saved.")))
        answerer.answer(ModelMessage.UserSaid("It has 84,213 miles.")).toList()
        assertEquals(listOf(SavedDetails(CarDetails.None, Miles(84_213))), book.saved)
    }
}
