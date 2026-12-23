package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class TodayFactTest {
    private var now = Instant.parse("2026-12-24T05:30:00Z")

    private fun TestScope.model() = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(ModelEvent.Text("Okay."))))

    private fun TestScope.answerer(model: LanguageModel) = ModelAndTools(
        model, FakeCarTools(snapshot = gtiWithACatalystCode), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecentTurnMarks()),
        unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.of("America/Los_Angeles") },
        now = { now },
    )

    private fun FakeLanguageModel.todayTold() = asked.map { request -> request.facts.lines().single { it.startsWith("- Today is") } }

    @Test
    fun theCarFactsSayWhatDayItIsInThePhonesZone() = runTest {
        val model = model()
        answerer(model).answer(ModelMessage.UserSaid("I changed the oil last Tuesday.")).words()
        assertEquals(listOf("- Today is Wednesday, 2026-12-23."), model.todayTold())
    }

    @Test
    fun theFactsStayTheSameFromTurnToTurnUntilTheDayEnds() = runTest {
        val model = model()
        val answerer = answerer(model)
        answerer.answer(ModelMessage.UserSaid("I changed the oil last Tuesday.")).words()
        now += 2.hours
        answerer.answer(ModelMessage.UserSaid("And the tires.")).words()
        assertEquals(1, model.asked.map { it.facts }.distinct().size)
        now += 1.hours
        answerer.answer(ModelMessage.UserSaid("And the wipers.")).words()
        assertEquals("- Today is Thursday, 2026-12-24.", model.todayTold().last())
    }

    @Test
    fun theFixedPartOfThePromptHoldsNoDate() = runTest {
        val model = model()
        answerer(model).answer(ModelMessage.UserSaid("Hi.")).words()
        assertFalse("Today is" in model.asked.single().brief.text)
    }
}
