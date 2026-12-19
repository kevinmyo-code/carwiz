package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class FixedSaveConfirmationTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val gtiDetails = CarDetails("VOLKSWAGEN", "Golf GTI", 2019, null, null)
    private val needsOdometerThenEngine = CarSnapshot.NotScanned(
        "GTI",
        CarSetup(gtiDetails, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer), CriticalGap.Missing(CriticalDetail.Engine))),
        id = CarId("GTI"),
    )
    private val needsEngine = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Engine))), id = CarId("GTI"))
    private val saveOdometer = ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "48200"))
    private val nothingToAdd = emptyList<ModelEvent>()
    private val advice = ModelEvent.Text("A flashing check engine light means a bad misfire, so pull over when it's safe.")
    private val engineQuestion = "What engine does your car have?"

    private fun TestScope.setUpCall(rounds: List<List<ModelEvent>>, book: CarDetailsBook = RecordingBook(), after: CarSnapshot = needsEngine) =
        OttoCallParts(this, AudioMode.ChatOnly, car = needsOdometerThenEngine, tools = SavingCarTools(needsOdometerThenEngine, after, now, book), rounds = rounds)

    private suspend fun OttoCallParts.typed(vararg turns: String) {
        delay(1_000)
        turns.forEach { turn ->
            call.type(turn)
            delay(2_000)
        }
    }

    private fun OttoCallParts.ottoLines() = call.transcript.value.filter { it.who == Who.Otto }.map { it.text }

    private fun OttoCallParts.marked(next: String, tool: String = "save_car_details") =
        assertTrue(log.any { it.endsWith("confirm_fixed tool=$tool next=$next") }, log.joinToString("\n"))

    @Test
    fun anEmptySecondRoundInSetupFollowsTheLineWithTheNextGapQuestion() = runTest {
        val parts = setUpCall(listOf(listOf(saveOdometer), nothingToAdd))
        val calling = launch { parts.call.run() }
        parts.typed("48,200")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(2, parts.model.asked.size)
        assertTrue("48,200 miles" in reply.lines().first(), reply)
        assertTrue(reply.endsWith(engineQuestion), reply)
        assertTrue(parts.log.none { "apology_played" in it }, parts.log.joinToString("\n"))
        parts.marked("gap_question")
    }

    @Test
    fun adviceFromTheSecondRoundFollowsTheLineAndNoGapQuestionIsAsked() = runTest {
        val parts = setUpCall(listOf(listOf(saveOdometer.copy(arguments = mapOf("odometer_miles" to "48000"))), listOf(advice)))
        val calling = launch { parts.call.run() }
        parts.typed("My check engine light is flashing, and it's at 48,000 miles.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(2, parts.model.asked.size)
        assertTrue(reply.indexOf("48,000 miles") in 0 until reply.indexOf("pull over"), reply)
        assertTrue(engineQuestion !in reply, reply)
        parts.marked("model_words")
    }

    @Test
    fun anEmptySecondRoundAtTheLastGapClosesSetUp() = runTest {
        val needsOdometer = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer))), id = CarId("GTI"))
        val setUp = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = emptyList()), id = CarId("GTI"))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, car = needsOdometer, tools = SavingCarTools(needsOdometer, setUp, now), rounds = listOf(listOf(saveOdometer), nothingToAdd))
        val calling = launch { parts.call.run() }
        parts.typed("48,200")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(2, parts.model.asked.size)
        assertTrue("48,200 miles" in reply && Regex("""That's all I need\. [^.?]+\?$""").containsMatchIn(reply), reply)
        parts.marked("close_out")
    }

    @Test
    fun aHeldOdometerFarAboveTheLastReadingStillAsksTheModelASecondTime() = runTest {
        val lastWeek = OdometerReading(Miles(41_200), now - 7.days, OdometerSource.Told)
        val held = saveOdometer.copy(arguments = mapOf("odometer_miles" to "92000", "engine_liters" to "2.0"))
        val parts = setUpCall(listOf(listOf(held), listOf(ModelEvent.Text("Did you say 92,000 miles?"))), RecordingBook(last = lastWeek), needsOdometerThenEngine)
        val calling = launch { parts.call.run() }
        parts.typed("92,000, and it's a 2.0 litre.")
        calling.cancel()
        assertEquals(2, parts.model.asked.size)
        assertEquals("Did you say 92,000 miles?", parts.ottoLines().last())
        assertTrue(parts.log.none { "confirm_fixed" in it }, parts.log.joinToString("\n"))
    }

    @Test
    fun aCleanServiceLogOutsideSetupWithNothingToAddAsksNothingMore() = runTest {
        val logOilChange = ModelEvent.ToolCall("log_service", mapOf("item" to "oil_change", "months_ago" to "3", "mileage_miles" to "38000"))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, tools = SavingCarTools(gtiWithACatalystCode, gtiWithACatalystCode, now), rounds = listOf(listOf(logOilChange), nothingToAdd))
        val calling = launch { parts.call.run() }
        parts.typed("My oil was changed three months ago at 38,000 miles.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(2, parts.model.asked.size)
        assertTrue("oil change, about 3 months ago, at 38,000 miles" in reply && '?' !in reply, reply)
        parts.marked("wait", tool = "log_service")
    }

    @Test
    fun theSecondRoundIsToldTheLineAndTheHistoryHoldsTheLineAndTheQuestion() = runTest {
        val parts = setUpCall(listOf(listOf(saveOdometer), nothingToAdd))
        val calling = launch { parts.call.run() }
        parts.typed("48,200", "A 2.0 litre.")
        calling.cancel()
        val told = parts.model.asked[1].conversation.last() as ModelMessage.ToolAnswered
        assertTrue(told.told != null && "48,200 miles" in told.told, "$told")
        val answer = ModelMessage.UserSaid("A 2.0 litre.")
        val history = parts.model.asked.first { it.conversation.last() == answer }.conversation
        assertEquals(listOf(told, ModelMessage.OttoSaid(engineQuestion), answer), history.takeLast(3))
    }

    @Test
    fun wordsTheModelSaidBeforeTheSaveAreNotSaidTwiceAndNoGapQuestionFollows() = runTest {
        val parts = setUpCall(listOf(listOf(ModelEvent.Text("Got it."), saveOdometer), nothingToAdd))
        val calling = launch { parts.call.run() }
        parts.typed("48,200")
        calling.cancel()
        val reply = parts.ottoLines().last()
        val confirmation = reply.lines()[1]
        assertTrue(reply.startsWith("Got it.\n"), reply)
        assertTrue(listOf("Got it", "Okay", "Thanks").none { it in confirmation } && "48,200 miles" in confirmation, reply)
        assertTrue(engineQuestion !in reply, reply)
        parts.marked("wait")
    }

    @Test
    fun aSilentSaveInALaterRoundAfterWordsInTheFirstStillAsksNothing() = runTest {
        val lookUp = ModelEvent.ToolCall("look_up_known_issues", emptyMap())
        val parts = setUpCall(listOf(listOf(advice, lookUp), listOf(saveOdometer.copy(arguments = mapOf("odometer_miles" to "48000"))), nothingToAdd))
        val calling = launch { parts.call.run() }
        parts.typed("My check engine light is flashing, and it's at 48,000 miles.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(3, parts.model.asked.size)
        assertTrue("48,000 miles" in reply && listOf("Got it", "Okay", "Thanks", engineQuestion).none { it in reply }, reply)
    }

    @Test
    fun twoCleanSavesInOneRoundGiveOneLineAndOneQuestion() = runTest {
        val needsOdometer = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer))), id = CarId("GTI"))
        val saveEngine = ModelEvent.ToolCall("save_car_details", mapOf("engine_liters" to "2.0"))
        val logOil = ModelEvent.ToolCall("log_service", mapOf("item" to "oil_change", "months_ago" to "3"))
        val parts = setUpCall(listOf(listOf(saveEngine, logOil), nothingToAdd), after = needsOdometer)
        val calling = launch { parts.call.run() }
        parts.typed("It's a 2.0 litre, and the oil was changed three months ago.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(2, parts.model.asked.size)
        assertTrue("engine, 2.0 litre" in reply && "oil change, about 3 months ago" in reply && reply.endsWith("What does your odometer read?"), reply)
        parts.marked("gap_question", tool = "save_car_details+log_service")
    }

    @Test
    fun aSaveBesideAToolWhoseAnswerTheModelMustReadIsReadBackBeforeTheModelsWords() = runTest {
        val summarize = ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "10"))
        val parts = setUpCall(listOf(listOf(saveOdometer, summarize), listOf(ModelEvent.Text("The coolant held steady."))))
        val calling = launch { parts.call.run() }
        parts.typed("48,200, and how does the coolant look?")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(2, parts.model.asked.size)
        assertTrue("48,200 miles" in reply.lines().first() && reply.endsWith("The coolant held steady."), reply)
        parts.marked("model_words")
    }

    @Test
    fun aCleanSaveBesideAHeldSaveIsReadBackAndTheModelStillAsksAboutTheHeldOne() = runTest {
        val lastWeek = OdometerReading(Miles(41_200), now - 7.days, OdometerSource.Told)
        val held = saveOdometer.copy(arguments = mapOf("odometer_miles" to "92000"))
        val clean = ModelEvent.ToolCall("save_car_details", mapOf("engine_liters" to "2.0"))
        val parts = setUpCall(listOf(listOf(held, clean), listOf(ModelEvent.Text("Did you say 92,000 miles?"))), RecordingBook(last = lastWeek))
        val calling = launch { parts.call.run() }
        parts.typed("92,000, and it's a 2.0 litre.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertTrue("engine, 2.0 litre" in reply.lines().first() && reply.endsWith("Did you say 92,000 miles?"), reply)
    }
}
