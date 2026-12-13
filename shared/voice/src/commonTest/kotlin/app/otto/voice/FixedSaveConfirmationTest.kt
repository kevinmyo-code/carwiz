package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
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
    )
    private val needsEngine = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Engine))))
    private val saveOdometer = ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "48200"))
    private val modelConfirms = listOf(ModelEvent.Text("Saved, 48,200 miles."))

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

    @Test
    fun aCleanOdometerSaveInSetupSpeaksTheConfirmationAndTheNextGapQuestionInOneModelCall() = runTest {
        val parts = setUpCall(listOf(listOf(saveOdometer), modelConfirms))
        val calling = launch { parts.call.run() }
        parts.typed("48,200")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(1, parts.model.asked.size)
        assertTrue("48,200 miles" in reply, reply)
        assertTrue(reply.endsWith("What engine does your car have?"), reply)
        assertTrue(parts.log.any { it.endsWith("confirm_fixed tool=save_car_details next=gap_question") }, parts.log.joinToString("\n"))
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
    fun aCleanServiceLogOutsideSetupSpeaksTheLineInOneModelCallAndAsksNothingMore() = runTest {
        val logOilChange = ModelEvent.ToolCall("log_service", mapOf("item" to "oil_change", "months_ago" to "3", "mileage_miles" to "38000"))
        val parts = OttoCallParts(
            this,
            AudioMode.ChatOnly,
            tools = SavingCarTools(gtiWithACatalystCode, gtiWithACatalystCode, now),
            rounds = listOf(listOf(logOilChange), listOf(ModelEvent.Text("Logged it. Anything else?"))),
        )
        val calling = launch { parts.call.run() }
        parts.typed("My oil was changed three months ago at 38,000 miles.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(1, parts.model.asked.size)
        assertTrue("oil change, about 3 months ago, at 38,000 miles" in reply, reply)
        assertTrue('?' !in reply, reply)
        assertTrue(parts.log.any { it.endsWith("confirm_fixed tool=log_service next=wait") }, parts.log.joinToString("\n"))
    }

    @Test
    fun theHistoryAfterAFixedConfirmationHoldsTheLineAndTheQuestionForTheNextAnswer() = runTest {
        val parts = setUpCall(listOf(listOf(saveOdometer), modelConfirms))
        val calling = launch { parts.call.run() }
        parts.typed("48,200", "A 2.0 litre.")
        calling.cancel()
        val answer = ModelMessage.UserSaid("A 2.0 litre.")
        val history = parts.model.asked.first { it.conversation.last() == answer }.conversation
        val said = history.dropLast(1).last()
        assertTrue(said is ModelMessage.OttoSaid && "48,200 miles" in said.text && said.text.endsWith("What engine does your car have?"), "$said")
        assertTrue(said.text in parts.ottoLines(), "${parts.ottoLines()}")
    }

    @Test
    fun wordsTheModelSaidBeforeTheSaveAreNotSaidTwiceAndNoGapQuestionFollows() = runTest {
        val parts = setUpCall(listOf(listOf(ModelEvent.Text("Got it."), saveOdometer), modelConfirms))
        val calling = launch { parts.call.run() }
        parts.typed("48,200")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(1, parts.model.asked.size)
        val confirmation = reply.lines().last()
        assertTrue(reply.startsWith("Got it.\n"), reply)
        assertTrue(listOf("Got it", "Okay", "Thanks").none { it in confirmation }, reply)
        assertTrue("48,200 miles" in confirmation && "What engine" !in confirmation, reply)
    }

    @Test
    fun aSaveBesideAToolWhoseAnswerTheModelMustReadStillAsksTheModel() = runTest {
        val summarize = ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "10"))
        val parts = setUpCall(listOf(listOf(saveOdometer, summarize), modelConfirms))
        val calling = launch { parts.call.run() }
        parts.typed("48,200")
        calling.cancel()
        assertEquals(2, parts.model.asked.size)
        assertEquals("Saved, 48,200 miles.", parts.ottoLines().last())
    }

    @Test
    fun afterSafetyAdviceFromTheModelTheSaveIsReadBackWithNoGapQuestion() = runTest {
        val advice = ModelEvent.Text("A flashing check engine light means a bad misfire, so pull over when it's safe and don't drive it hard.")
        val parts = setUpCall(listOf(listOf(advice, saveOdometer.copy(arguments = mapOf("odometer_miles" to "48000"))), modelConfirms))
        val calling = launch { parts.call.run() }
        parts.typed("My check engine light is flashing, and it's at 48,000 miles.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(1, parts.model.asked.size)
        assertTrue("48,000 miles" in reply.lines().last(), reply)
        assertTrue("What engine" !in reply && "That's all I need" !in reply, reply)
        assertTrue(parts.log.any { it.endsWith("confirm_fixed tool=save_car_details next=wait") }, parts.log.joinToString("\n"))
    }

    @Test
    fun aSaveThatFillsTheLastGapClosesSetUpInOneModelCall() = runTest {
        val needsOdometer = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer))))
        val setUp = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = emptyList()))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, car = needsOdometer, tools = SavingCarTools(needsOdometer, setUp, now), rounds = listOf(listOf(saveOdometer), modelConfirms))
        val calling = launch { parts.call.run() }
        parts.typed("48,200")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(1, parts.model.asked.size)
        assertTrue("48,200 miles" in reply, reply)
        assertTrue(Regex("""That's all I need\. [^.?]+\?$""").containsMatchIn(reply), reply)
        assertTrue(parts.log.any { it.endsWith("confirm_fixed tool=save_car_details next=close_out") }, parts.log.joinToString("\n"))
    }

    @Test
    fun aSilentSaveInALaterRoundAfterWordsInTheFirstStillAsksNothing() = runTest {
        val advice = ModelEvent.Text("A flashing check engine light means a bad misfire, so pull over when it's safe.")
        val lookUp = ModelEvent.ToolCall("look_up_known_issues", emptyMap())
        val parts = setUpCall(listOf(listOf(advice, lookUp), listOf(saveOdometer.copy(arguments = mapOf("odometer_miles" to "48000"))), modelConfirms))
        val calling = launch { parts.call.run() }
        parts.typed("My check engine light is flashing, and it's at 48,000 miles.")
        calling.cancel()
        val confirmation = parts.ottoLines().last().lines().last()
        assertEquals(2, parts.model.asked.size)
        assertTrue("48,000 miles" in confirmation, confirmation)
        assertTrue(listOf("Got it", "Okay", "Thanks", "What engine").none { it in confirmation }, confirmation)
    }

    @Test
    fun twoCleanSavesInOneRoundGiveOneLineAndOneQuestion() = runTest {
        val needsOdometer = CarSnapshot.NotScanned("GTI", CarSetup(gtiDetails, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer))))
        val saveEngine = ModelEvent.ToolCall("save_car_details", mapOf("engine_liters" to "2.0"))
        val logOil = ModelEvent.ToolCall("log_service", mapOf("item" to "oil_change", "months_ago" to "3"))
        val parts = setUpCall(listOf(listOf(saveEngine, logOil), modelConfirms), after = needsOdometer)
        val calling = launch { parts.call.run() }
        parts.typed("It's a 2.0 litre, and the oil was changed three months ago.")
        calling.cancel()
        val reply = parts.ottoLines().last()
        assertEquals(1, parts.model.asked.size)
        assertTrue("engine, 2.0 litre" in reply && "oil change, about 3 months ago" in reply && reply.endsWith("What does your odometer read?"), reply)
        assertTrue(parts.log.any { it.endsWith("confirm_fixed tool=save_car_details+log_service next=gap_question") }, parts.log.joinToString("\n"))
    }

    @Test
    fun aCleanSaveBesideAHeldSaveStillAsksTheModel() = runTest {
        val lastWeek = OdometerReading(Miles(41_200), now - 7.days, OdometerSource.Told)
        val held = saveOdometer.copy(arguments = mapOf("odometer_miles" to "92000"))
        val clean = ModelEvent.ToolCall("save_car_details", mapOf("engine_liters" to "2.0"))
        val parts = setUpCall(listOf(listOf(held, clean), listOf(ModelEvent.Text("Did you say 92,000 miles?"))), RecordingBook(last = lastWeek))
        val calling = launch { parts.call.run() }
        parts.typed("92,000, and it's a 2.0 litre.")
        calling.cancel()
        assertEquals(2, parts.model.asked.size)
        assertEquals("Did you say 92,000 miles?", parts.ottoLines().last())
    }
}
