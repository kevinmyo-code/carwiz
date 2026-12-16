package app.otto.voice

import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class KnownIssuesWarmUpTest {
    private val lookUp = ModelEvent.ToolCall("look_up_known_issues", emptyMap())
    private val saveM3 = ModelEvent.ToolCall("save_car_details", mapOf("make" to "BMW", "model" to "M3", "year" to "2011"))

    private fun TestScope.looking(knowledge: VehicleKnowledge): KnownIssues = KnownIssues(knowledge).also { issues ->
        backgroundScope.launch { issues.keepLooking() }
    }

    private suspend fun answer(issues: KnownIssues, car: CarSnapshot = m3Car): String =
        OttoTool.answer(lookUp, toolPorts(car = car, issues = issues), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    @Test
    fun aCarIsLookedUpOnceHoweverOftenItIsWantedOrAskedAbout() = runTest {
        val knowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack))
        val issues = looking(knowledge)
        repeat(3) { issues.want(m3Car) }
        runCurrent()
        repeat(2) { answer(issues) }
        assertEquals(listOf(m3), knowledge.asked)
    }

    @Test
    fun wantingACarAgainDoesNotRetryALookupThatCouldNotLoad() = runTest {
        val knowledge = FakeVehicleKnowledge(KnowledgeLookup.Unavailable("NHTSA did not answer and the backend has no copy"))
        val issues = looking(knowledge)
        repeat(3) {
            issues.want(m3Car)
            runCurrent()
        }
        assertEquals(listOf(m3), knowledge.asked)
    }

    @Test
    fun aLookupThatCouldNotLoadIsTriedAgainWhenOttoAsks() = runTest {
        val knowledge = FakeVehicleKnowledge(KnowledgeLookup.Unavailable("NHTSA did not answer and the backend has no copy"), askedAgain = KnowledgeLookup.Found(m3Pack))
        val issues = looking(knowledge)
        issues.want(m3Car)
        runCurrent()
        assertTrue(answer(issues).startsWith("Records for the 2011 BMW M3"))
        assertEquals(listOf(m3, m3), knowledge.asked)
    }

    @Test
    fun aCarWithoutItsMakeModelAndYearIsNeverLookedUp() = runTest {
        val knowledge = FakeVehicleKnowledge()
        looking(knowledge).want(gtiNotSetUp)
        runCurrent()
        assertEquals(emptyList(), knowledge.asked)
    }

    @Test
    fun aCorrectedYearIsLookedUpAsANewCar() = runTest {
        val knowledge = FakeVehicleKnowledge()
        val issues = looking(knowledge)
        issues.want(m3Car)
        runCurrent()
        issues.want(m3Car.copy(setup = m3Car.setup.copy(details = m3Car.setup.details.copy(year = 2012))))
        runCurrent()
        assertEquals(listOf(m3, m3.copy(year = 2012)), knowledge.asked)
    }

    @Test
    fun detailsSavedDuringTheCallAreLookedUpOnceWhileTheCallGoesOn() = runTest {
        val knowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack))
        val issues = looking(knowledge)
        issues.want(gtiNotSetUp)
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(saveM3), listOf(saveM3), listOf(ModelEvent.Text("Saved."))))
        val tools = FakeCarTools(mapOf("save_car_details" to "Saved make BMW, model M3, year 2011."), snapshot = gtiNotSetUp, carAfter = mapOf("save_car_details" to m3Car))
        ModelAndTools(model, tools, issues, FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }).answer(ModelMessage.UserSaid("A 2011 BMW M3.")).words()
        runCurrent()
        assertEquals(listOf(m3), knowledge.asked)
    }

    @Test
    fun theToolWaitsForALookupThatIsStillOnItsWay() = runTest {
        val issues = looking(FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack), takesMs = 2_000))
        issues.want(m3Car)
        assertTrue(answer(issues).startsWith("Records for the 2011 BMW M3"))
    }

    @Test
    fun aLookupSlowerThanTheWaitSaysItIsStillLoadingNotThatThereAreNoRecalls() = runTest {
        val issues = looking(FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack), takesMs = KnownIssues.WAIT_FOR_LOOKUP.inWholeMilliseconds + 1_000))
        issues.want(m3Car)
        assertEquals(
            "Still loading: the records for the 2011 BMW M3 are not here yet. This does not mean the car has no recalls. For now, " +
                "say you are still checking them, and call this again in a moment.",
            answer(issues),
        )
    }
}
