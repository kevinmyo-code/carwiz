package app.otto.voice

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class QuickCheckOfferTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(2, now), null, EntrySource.Call)
    private val reply = listOf(ModelEvent.Text("Sure."))
    private val logOil = ModelEvent.ToolCall("log_service", mapOf("item" to "oil_change", "months_ago" to "2"))
    private val offerLine = "- Maintenance quick check still to ask:"

    private inner class LogTools(var setup: CarSetup, private val saveFails: Boolean = false) : CarTools {
        var stamps = 0
        var modelRequestsWhenSaved: Int? = null
        var model: FakeLanguageModel? = null
        override val fluidLeaks: FluidLeakBook = NoFluidLeaks

        override fun car() = CarSnapshot.NotScanned("GTI", setup, id = CarId("GTI"))

        override fun adapter() = AdapterSeen.Before

        override fun units() = Units.UsCustomary

        override fun live() = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())

        override suspend fun quickCheckOffered() {
            if (saveFails) error("the garage file could not be written")
            modelRequestsWhenSaved = model?.asked?.size
            stamps++
            setup = setup.copy(quickCheckOfferDue = false)
        }

        override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
            setup = setup.copy(log = setup.log + oil, quickCheck = setup.quickCheck - ServiceItem.OilChange)
            return ToolAnswer.Saved("Saved to the maintenance log: oil change about 2 months ago.", CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.OilChange), oil.done, null, LocalDate.parse("2026-12-13")))
        }
    }

    private val unstarted = gtiWithACatalystCode.setup.copy(quickCheck = ServiceItem.entries)

    private fun TestScope.call(
        tools: CarTools,
        rounds: List<List<ModelEvent>>,
        marks: RecordedMarks = RecordedMarks(),
        failingRounds: Map<Int, Exception> = emptyMap(),
    ): Pair<ModelAndTools, FakeLanguageModel> {
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds, failingRounds = failingRounds)
        (tools as? LogTools)?.model = model
        return ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }) to model
    }

    private fun facts(request: ModelRequest) = request.facts

    private suspend fun ModelAndTools.say(words: String) = answer(ModelMessage.UserSaid(words)).words()

    @Test
    fun theFirstCallOffersTheCheckAndSavesThatItWasOffered() = runTest {
        val tools = LogTools(unstarted)
        val (otto, model) = call(tools, listOf(reply))
        otto.say("Hi.")
        assertTrue(offerLine in facts(model.asked.single()), facts(model.asked.single()))
        assertEquals(1, tools.stamps)
    }

    @Test
    fun theOfferStaysForTheRestOfTheCallThatMadeIt() = runTest {
        val tools = LogTools(unstarted)
        val (otto, model) = call(tools, listOf(reply))
        otto.say("Hi.")
        otto.say("Nah, not now.")
        assertTrue(offerLine in facts(model.asked.last()), facts(model.asked.last()))
        assertEquals(1, tools.stamps)
    }

    @Test
    fun aLaterCallWithinThirtyDaysMakesNoOffer() = runTest {
        val tools = LogTools(unstarted)
        call(tools, listOf(reply)).first.say("Hi.")
        val (later, model) = call(tools, listOf(reply))
        later.say("Is it OK to use regular gas?")
        assertTrue("quick check" !in facts(model.asked.single()), facts(model.asked.single()))
        assertEquals(1, tools.stamps)
    }

    @Test
    fun anItemAnsweredInThisCallTellsOttoToAskTheNext() = runTest {
        val tools = LogTools(unstarted)
        val (otto, model) = call(tools, listOf(listOf(logOil), reply, reply))
        otto.say("About two months ago.")
        otto.say("No idea.")
        val facts = facts(model.asked.last())
        assertTrue(
            "- Maintenance items not in the log yet: tire rotation, brake pad replacement. An item was answered in this call. If the user agreed to the quick check, ask the next of these, one at a time. If you have not offered it yet, offer it once, for these items only." in facts,
            facts,
        )
    }

    @Test
    fun aCheckStartedInAnEarlierCallComesUpOnlyWhenTheUserAsks() = runTest {
        val tools = LogTools(unstarted.copy(log = listOf(oil), quickCheck = listOf(ServiceItem.TireRotation), quickCheckOfferDue = false))
        val (otto, model) = call(tools, listOf(reply))
        otto.say("Is it OK to use regular gas?")
        val facts = facts(model.asked.single())
        assertTrue(
            "- Maintenance items not in the log yet: tire rotation. Do not bring the quick check up unless the user asks to finish it. If they ask, ask the next of these, one at a time." in facts,
            facts,
        )
        assertEquals(0, tools.stamps)
    }

    @Test
    fun theOfferIsSavedOnlyAfterOttoHasSpoken() = runTest {
        val tools = LogTools(unstarted)
        val marks = RecordedMarks()
        val (otto, _) = call(tools, listOf(reply), marks)
        otto.say("Hi.")
        assertEquals(1, tools.modelRequestsWhenSaved)
        assertEquals(1, marks.all<TurnMark.QuickCheckOffered>().size)
    }

    @Test
    fun anOfferIsNotSavedWhenOttoNeverSpoke() = runTest {
        val tools = LogTools(unstarted)
        val (otto, _) = call(tools, listOf(reply), failingRounds = mapOf(0 to IllegalStateException("the model is down")))
        runCatching { otto.say("Hi.") }
        assertEquals(0, tools.stamps)
    }

    @Test
    fun anOfferThatCannotBeSavedIsLoggedAndTheReplyStillArrives() = runTest {
        val tools = LogTools(unstarted, saveFails = true)
        val marks = RecordedMarks()
        val (otto, _) = call(tools, listOf(reply), marks)
        assertEquals(listOf("Sure."), otto.say("Hi."))
        assertEquals(1, marks.all<TurnMark.QuickCheckOfferNotSaved>().size)
    }

    @Test
    fun noOfferIsMadeOrSavedWhileTheVinDecodeIsPending() = runTest {
        val tools = LogTools(unstarted.copy(vinDecodePending = true))
        val (otto, model) = call(tools, listOf(reply))
        otto.say("Hi.")
        assertTrue("quick check" !in facts(model.asked.single()), facts(model.asked.single()))
        assertEquals(0, tools.stamps)
    }
}
