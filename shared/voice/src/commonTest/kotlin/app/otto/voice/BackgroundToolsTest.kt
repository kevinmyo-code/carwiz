package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundToolsTest {
    private val log = mutableListOf<String>()
    private val findPort = ModelEvent.ToolCall("find_obd_port", emptyMap())
    private val saveOdometer = ModelEvent.ToolCall("save_car_details", mapOf("odometer" to "41200"))
    private val consult = ModelEvent.ToolCall("consult", mapOf("question" to "Is it bad?"))
    private val whereIsThePort = ModelMessage.UserSaid("Where's the port?")
    private val andTheOil = ModelMessage.UserSaid("And when is the oil due?")
    private val onIt = listOf(ModelEvent.Text("I'm looking that up, keep talking."))
    private val oilAnswer = listOf(ModelEvent.Text("By the way, it's under the dash. Oil is due in May."))
    private var backs = 0

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools, consultant: Consultant = unusedConsultant) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), consultant, log::add, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
            .also { it.runToolsIn(backgroundScope) { backs++ } }

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.slowSecondRound(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList(), firstTokenMs = listOf(350, 3_000))

    private fun portTools(takesMs: Long, results: Map<String, String> = mapOf("find_obd_port" to "under the dash, left of the steering column")) =
        FakeCarTools(results, snapshot = civicWithTwoCodes, takesMsFor = mapOf("find_obd_port" to takesMs))

    private fun ModelRequest.toolResults() = conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }

    private fun ModelRequest.appRan() = conversation.filterIsInstance<ModelMessage.AppRan>().single().text

    @Test
    fun aSlowLookupGetsAStillRunningAnswerAndTheReplyStreamsBeforeTheLookupEnds() = runTest {
        val model = model(listOf(findPort), onIt)
        val said = answerer(model, portTools(takesMs = 5_000)).answer(whereIsThePort).words()
        assertEquals(listOf(FIRST_CHECK_IN, "\n", "I'm looking that up, keep talking."), said)
        assertTrue(testScheduler.currentTime < 5_000, "the turn took ${testScheduler.currentTime} ms")
        assertEquals(listOf(ToolsBackNotice.STILL_RUNNING), model.asked.last().toolResults())
        assertEquals(0, backs)
    }

    @Test
    fun theNextUserTurnCarriesTheResultToBeToldFirstBeforeTheUserIsAnswered() = runTest {
        val model = model(listOf(findPort), onIt, oilAnswer)
        val answerer = answerer(model, portTools(takesMs = 5_000))
        answerer.answer(whereIsThePort).words()
        delay(5_000)
        assertEquals(1, backs)
        answerer.answer(andTheOil).words()
        val conversation = model.asked.last().conversation
        assertEquals(andTheOil, conversation[conversation.lastIndex - 1])
        val told = (conversation.last() as ModelMessage.AppRan).text
        assertTrue("under the dash, left of the steering column" in told, told)
        assertTrue("by the way" in told, told)
        assertTrue("Where's the port?" in told, told)
    }

    @Test
    fun aResultLandingWhileTheLineIsQuietIsAnsweredOnceWithNoTools() = runTest {
        val model = model(listOf(findPort), onIt, listOf(ModelEvent.Text("The port is under the dash.")))
        val answerer = answerer(model, portTools(takesMs = 5_000))
        answerer.answer(whereIsThePort).words()
        assertFalse(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
        delay(5_000)
        assertTrue(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
        assertEquals(listOf("The port is under the dash."), answerer.answer(ModelMessage.AppNoticed.ToolsBack).words())
        val asked = model.asked.last()
        assertFalse(asked.toolsAllowed)
        assertEquals(ModelMessage.AppNoticed.ToolsBack, asked.conversation[asked.conversation.lastIndex - 1])
        assertTrue("under the dash, left of the steering column" in asked.appRan())
        assertFalse(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
        assertEquals(emptyList(), answerer.answer(ModelMessage.AppNoticed.ToolsBack).words())
        assertEquals(3, model.asked.size)
    }

    @Test
    fun aResultAlreadyToldOnAUserTurnIsNotToldAgainUnprompted() = runTest {
        val model = model(listOf(findPort), onIt, oilAnswer)
        val answerer = answerer(model, portTools(takesMs = 5_000))
        answerer.answer(whereIsThePort).words()
        delay(5_000)
        answerer.answer(andTheOil).words()
        assertFalse(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
        assertEquals(emptyList(), answerer.answer(ModelMessage.AppNoticed.ToolsBack).words())
        assertEquals(3, model.asked.size)
    }

    @Test
    fun aLookupThatFailsInTheBackgroundIsToldAsAFailure() = runTest {
        val model = model(listOf(findPort), onIt, oilAnswer)
        val answerer = answerer(model, portTools(takesMs = 5_000, results = emptyMap()))
        answerer.answer(whereIsThePort).words()
        delay(5_000)
        answerer.answer(andTheOil).words()
        assertTrue(ToolsBackNotice.FAILED in model.asked.last().appRan())
        assertEquals(listOf("background tool failed tool=find_obd_port error=VendorFailure"), log)
    }

    @Test
    fun aSaveStillWaitsForItsResultInTheTurn() = runTest {
        val model = model(listOf(saveOdometer), listOf(ModelEvent.Text("Got it.")))
        val tools = FakeCarTools(mapOf("save_car_details" to "saved"), snapshot = civicWithTwoCodes, takesMs = 3_000)
        answerer(model, tools).answer(ModelMessage.UserSaid("It has 41,200 miles.")).words()
        assertEquals(listOf("saved"), model.asked.last().toolResults())
        assertTrue(testScheduler.currentTime >= 3_000, "the turn took ${testScheduler.currentTime} ms")
    }

    @Test
    fun aQuickLookupIsAnsweredInTheTurnWithNothingLeftToTell() = runTest {
        val model = model(listOf(findPort), listOf(ModelEvent.Text("It's under the dash.")))
        val answerer = answerer(model, portTools(takesMs = 500))
        assertEquals(listOf(FIRST_CHECK_IN, "\n", "It's under the dash."), answerer.answer(whereIsThePort).words())
        assertEquals(listOf("under the dash, left of the steering column"), model.asked.last().toolResults())
        delay(10_000)
        assertEquals(0, backs)
        assertFalse(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
    }

    @Test
    fun aBargeInAfterTheHandOffLetsTheLookupFinish() = runTest {
        val model = slowSecondRound(listOf(findPort), onIt, oilAnswer)
        val answerer = answerer(model, portTools(takesMs = 5_000))
        val answering = launch { answerer.answer(whereIsThePort).collect {} }
        delay(2_000)
        answering.cancelAndJoin()
        answerer.interrupted()
        delay(5_000)
        assertEquals(1, backs)
        answerer.answer(andTheOil).words()
        assertTrue("under the dash, left of the steering column" in model.asked.last().appRan())
    }

    @Test
    fun aCutOffBeforeTheHandOffStopsTheLookup() = runTest {
        val model = model(listOf(findPort), onIt)
        val answerer = answerer(model, portTools(takesMs = 5_000))
        val answering = launch { answerer.answer(whereIsThePort).collect {} }
        delay(800)
        answering.cancelAndJoin()
        delay(10_000)
        assertEquals(0, backs)
        assertFalse(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
    }

    @Test
    fun aRepeatOfARunningLookupWaitsOnTheSameRun() = runTest {
        val model = model(listOf(findPort), onIt, listOf(findPort), listOf(ModelEvent.Text("It's under the dash.")))
        val tools = portTools(takesMs = 5_000)
        val answerer = answerer(model, tools)
        answerer.answer(ModelMessage.UserSaid("I'm ready to plug it in.")).words()
        delay(3_000)
        answerer.answer(ModelMessage.UserSaid("Found it yet?")).words()
        assertEquals(listOf(findPort), tools.ran)
        assertEquals("under the dash, left of the steering column", model.asked.last().toolResults().last())
        delay(10_000)
        assertFalse(answerer.answers(ModelMessage.AppNoticed.ToolsBack))
        assertEquals(emptyList(), answerer.answer(ModelMessage.AppNoticed.ToolsBack).words())
        assertEquals(4, model.asked.size)
    }

    @Test
    fun aResultAboutACarTheCallLeftSaysWhichCarItWasAbout() = runTest {
        val model = model(listOf(findPort), onIt, oilAnswer)
        val tools = portTools(takesMs = 5_000)
        val answerer = answerer(model, tools)
        answerer.answer(whereIsThePort).words()
        tools.snapshot = gtiWithACatalystCode
        delay(5_000)
        answerer.answer(andTheOil).words()
        assertTrue("It was about the Civic" in model.asked.last().appRan(), model.asked.last().appRan())
    }

    @Test
    fun aDeeperLookHandedOffSurvivesABargeInAndKeepsTheCallsSlot() = runTest {
        val consultant = FakeConsultant(takesMs = 10_600)
        val readings = mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live")
        val tools = FakeCarTools(readings, snapshot = civicWithTwoCodes, adapter = obdLinkConnected)
        val model = slowSecondRound(listOf(consult), onIt, oilAnswer)
        val answerer = answerer(model, tools, consultant)
        val answering = launch { answerer.answer(ModelMessage.UserSaid("Can you take a deeper look?")).collect {} }
        delay(2_000)
        answering.cancelAndJoin()
        answerer.interrupted()
        delay(12_000)
        assertEquals(0, consultant.cancelled)
        assertEquals(1, backs)
        answerer.answer(andTheOil).words()
        assertTrue("It is most likely the cylinder 1 injector." in model.asked.last().appRan())
    }
}
