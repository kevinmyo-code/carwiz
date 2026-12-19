package app.otto.voice

import app.otto.model.Miles
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class SetServiceIntervalTest {
    private val log = mutableListOf<String>()
    private val askToChange = ModelMessage.UserSaid("Make my oil change every 7,500 miles.")
    private val yes = ModelMessage.UserSaid("Yes, change it.")
    private val okay = listOf(ModelEvent.Text("Okay."))
    private val every7500 = ServiceInterval.of(Miles(7_500), 6)!!
    private val askAbout7500 =
        "Not saved yet. Read it back and ask \"Change it?\": oil change every 7,500 miles or 6 months, now every 5,000 miles or 6 months. " +
            "Call set_service_interval again with the same values only if the user says yes on their next turn."

    private fun set(vararg arguments: Pair<String, String>) = listOf(ModelEvent.ToolCall(OttoTool.SetServiceInterval.toolName, mapOf(*arguments)))

    private val oilEvery7500 = set("item" to "oil_change", "every_miles" to "7500")

    private class IntervalCarTools(snapshot: CarSnapshot, units: Units, private val logged: Logged) : CarTools by FakeCarTools(snapshot = snapshot, units = units) {
        val saved = mutableListOf<Pair<ServiceItem, ServiceInterval>>()

        override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged = logged.also { saved += item to interval }
    }

    private fun tools(snapshot: CarSnapshot = gtiWithACatalystCode, units: Units = Units.UsCustomary, logged: Logged = Logged.Saved) =
        IntervalCarTools(snapshot, units, logged)

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: LanguageModel, tools: CarTools) = ModelAndTools(
        model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecentTurnMarks()), unusedConsultant, log::add,
        SaveConfirmations(Random(1)), FeedbackTool(FakeFeedbackBox(), RecentTurnMarks(), log::add),
        { TimeZone.UTC },
    )

    private fun FakeLanguageModel.toolResults() = asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }

    @Test
    fun theFirstCallSavesNothingAndGivesTheChangeToReadBack() = runTest {
        val tools = tools()
        val model = model(oilEvery7500, okay)
        answerer(model, tools).answer(askToChange).words()
        assertEquals(emptyList(), tools.saved)
        assertEquals(listOf(askAbout7500), model.toolResults())
        assertEquals(listOf("set_service_interval asked"), log)
    }

    @Test
    fun aPlainYesOnTheNextTurnSavesTheIntervalAndKeepsTheBoundTheUserDidNotMention() = runTest {
        val tools = tools()
        val model = model(oilEvery7500, okay, oilEvery7500, okay)
        val answerer = answerer(model, tools)
        answerer.answer(askToChange).words()
        answerer.answer(yes).words()
        assertEquals(listOf(ServiceItem.OilChange to every7500), tools.saved)
        assertEquals("Saved: oil change is now due every 7,500 miles or 6 months.", model.toolResults().last())
        assertEquals(listOf("set_service_interval asked", "set_service_interval outcome=Saved"), log)
    }

    @Test
    fun aYesAfterAnotherTurnSavesNothing() = runTest {
        val tools = tools()
        val answerer = answerer(model(oilEvery7500, okay, okay, oilEvery7500, okay), tools)
        answerer.answer(askToChange).words()
        answerer.answer(ModelMessage.UserSaid("What is it now?")).words()
        answerer.answer(yes).words()
        assertEquals(emptyList(), tools.saved)
    }

    @Test
    fun aYesToOneIntervalDoesNotSaveAnother() = runTest {
        val tools = tools()
        val model = model(oilEvery7500, okay, set("item" to "oil_change", "every_miles" to "8000"), okay)
        val answerer = answerer(model, tools)
        answerer.answer(askToChange).words()
        answerer.answer(yes).words()
        assertEquals(emptyList(), tools.saved)
        assertEquals(listOf("set_service_interval asked", "set_service_interval asked"), log)
    }

    @Test
    fun aYesThatHoldsBackSavesNothing() = runTest {
        val tools = tools()
        val answerer = answerer(model(oilEvery7500, okay, oilEvery7500, okay), tools)
        answerer.answer(askToChange).words()
        answerer.answer(ModelMessage.UserSaid("Yes, but not yet.")).words()
        assertEquals(emptyList(), tools.saved)
    }

    @Test
    fun aBargeInDuringTheReadBackVoidsTheAsk() = runTest {
        val tools = tools()
        val answerer = answerer(model(oilEvery7500, okay, oilEvery7500, okay), tools)
        answerer.answer(askToChange).words()
        answerer.interrupted()
        answerer.answer(yes).words()
        assertEquals(emptyList(), tools.saved)
        assertEquals(listOf("set_service_interval asked", "set_service_interval voided", "set_service_interval asked"), log)
    }

    @Test
    fun onlyMonthsKeepsTheDistanceAndABoundTheCarDoesNotUseIsNotRead() = runTest {
        val milesOnly = ServiceInterval.of(Miles(7_500), null)!!
        val car = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(intervals = mapOf(ServiceItem.OilChange to milesOnly)))
        val model = model(set("item" to "oil_change", "every_months" to "12"), okay)
        answerer(model, tools(car)).answer(askToChange).words()
        assertEquals(
            "Not saved yet. Read it back and ask \"Change it?\": oil change every 7,500 miles or 12 months, now every 7,500 miles. " +
                "Call set_service_interval again with the same values only if the user says yes on their next turn.",
            model.toolResults().single(),
        )
    }

    @Test
    fun aPhoneInKilometresSetsTheDistanceInKilometres() = runTest {
        val tools = tools(units = Units.Metric)
        val askInKilometres = set("item" to "oil_change", "every_kilometres" to "12000")
        val model = model(askInKilometres, okay, askInKilometres, okay)
        val answerer = answerer(model, tools)
        answerer.answer(ModelMessage.UserSaid("Make my oil change every 12,000 kilometres.")).words()
        answerer.answer(yes).words()
        assertEquals(
            "Not saved yet. Read it back and ask \"Change it?\": oil change every 12,000 kilometres or 6 months, now every 8,047 kilometres or 6 months. " +
                "Call set_service_interval again with the same values only if the user says yes on their next turn.",
            model.toolResults().first(),
        )
        assertEquals(listOf(ServiceItem.OilChange to ServiceInterval.of(Miles(7_456), 6)!!), tools.saved)
    }

    @Test
    fun anIntervalOutOfRangeIsRefusedInThePhonesUnit() = runTest {
        val model = model(set("item" to "oil_change", "every_miles" to "50"), okay)
        answerer(model, tools()).answer(askToChange).words()
        val metric = model(set("item" to "tire_rotation", "every_months" to "200"), okay)
        answerer(metric, tools(units = Units.Metric)).answer(askToChange).words()
        assertEquals(
            listOf(
                "Nothing was changed: a service can be due every 100 miles to 100,000 miles, or every 1 to 120 months. Tell the user.",
                "Nothing was changed: a service can be due every 161 kilometres to 160,934 kilometres, or every 1 to 120 months. Tell the user.",
            ),
            model.toolResults() + metric.toolResults(),
        )
        assertEquals(emptyList(), log)
    }

    @Test
    fun theIntervalTheCarAlreadyHasIsToldAndNotAsked() = runTest {
        val model = model(set("item" to "oil_change", "every_miles" to "5000"), okay)
        answerer(model, tools()).answer(askToChange).words()
        assertEquals(listOf("Nothing to change: oil change is already due every 5,000 miles or 6 months."), model.toolResults())
        assertEquals(emptyList(), log)
    }

    @Test
    fun anItemOrBoundsTheToolDoesNotTakeAreNotUnderstood() = runTest {
        val model = model(set("item" to "other", "every_miles" to "7500"), set("item" to "oil_change"), okay)
        answerer(model, tools()).answer(askToChange).words()
        assertEquals(
            listOf(
                "Nothing was changed. Not understood: item \"other\" (send one of oil_change, tire_rotation, brake_pads).",
                "Nothing was changed. Not understood: nothing to change (send every_miles, every_months, or both).",
            ),
            model.toolResults(),
        )
    }

    @Test
    fun aGuestCarSavesNothing() = runTest {
        val garage = tools()
        val guest = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar.NoDetails))
        val model = model(oilEvery7500, okay)
        answerer(model, guest).answer(askToChange).words()
        assertEquals(listOf("Not saved: service intervals belong to a car in the user's garage, and this call is not about one."), model.toolResults())
        assertEquals(Logged.NoCar, guest.setInterval(ServiceItem.OilChange, every7500))
        assertEquals(emptyList(), garage.saved)
    }
}
