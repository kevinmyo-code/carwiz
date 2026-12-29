package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ReportFlowTest {
    private val log = mutableListOf<String>()
    private val cards = CallCards()
    private val ask = ModelMessage.UserSaid(CallAsk.reportIssue().words)
    private val problem = ModelMessage.UserSaid("The map freezes when I rotate the phone.")
    private val yes = ModelMessage.UserSaid("Yeah, that's it.")
    private val okay = listOf(ModelEvent.Text("Okay."))
    private val readBack = "Got it: the map freezes when you rotate your phone. Is that the issue? Say yes and I'll send it to the team."

    private fun send(summary: String = "the map freezes when you rotate your phone") =
        listOf(ModelEvent.ToolCall(OttoTool.SendFeedback.toolName, mapOf("type" to "problem", "summary" to summary)))

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: LanguageModel, box: FeedbackBox) = ModelAndTools(
        model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecentTurnMarks()), unusedConsultant, log::add,
        SaveConfirmations(Random(1)), FeedbackTool(box, RecentTurnMarks(), log::add), { TimeZone.UTC }, cards = cards,
    )

    private fun card(state: ReportState) = CallCard.Report(FeedbackType.Problem, "The map freezes when you rotate your phone", state)

    @Test
    fun theReportRunsFromTheAskToTheCardToTheYesToSent() = runTest {
        val states = mutableListOf<CallCard?>()
        val box = FakeFeedbackBox({ FeedbackSent.Sent.also { states += cards.deck.value.shown } })
        val model = model(send())
        val answerer = answerer(model, box)

        assertEquals(listOf(OttoBrief.REPORT_ASK), answerer.answer(ask).words())
        assertEquals(0, model.asked.size)

        assertEquals(listOf(readBack), answerer.answer(problem).words())
        assertEquals(listOf<OttoTool?>(OttoTool.SendFeedback), model.asked.map { it.mustCall })
        assertEquals(card(ReportState.Asking), cards.deck.value.shown)
        assertEquals(emptyList(), box.sent)

        assertEquals(listOf(OttoBrief.FEEDBACK_SENT), answerer.answer(yes).words())
        assertEquals(listOf<CallCard?>(card(ReportState.Sending)), states)
        assertEquals(card(ReportState.Sent), cards.deck.value.shown)
        assertEquals(problem.text, box.sent.single().userSaid)
        assertEquals(1, model.asked.size)
    }

    @Test
    fun aCorrectionIsSummedUpAgainAndTheReportHoldsEverythingTheUserSaid() = runTest {
        val box = FakeFeedbackBox()
        val model = model(send(), send("the leak map freezes when you rotate your phone"))
        val answerer = answerer(model, box)
        val correction = ModelMessage.UserSaid("No, it's the leak map.")
        listOf(ask, problem, correction).forEach { answerer.answer(it).words() }

        assertEquals(listOf<OttoTool?>(OttoTool.SendFeedback, OttoTool.SendFeedback), model.asked.map { it.mustCall })
        assertEquals("The leak map freezes when you rotate your phone", (cards.deck.value.shown as CallCard.Report).summary)
        assertEquals(1, cards.deck.value.cards.size)

        answerer.answer(yes).words()
        assertEquals("the leak map freezes when you rotate your phone", box.sent.single().summary)
        assertEquals("${problem.text}\n${correction.text}", box.sent.single().userSaid)
    }

    @Test
    fun aCarQuestionAfterTheReadBackIsAnsweredAndTheCardStays() = runTest {
        val box = FakeFeedbackBox()
        val model = model(send(), okay)
        val answerer = answerer(model, box)
        listOf(ask, problem).forEach { answerer.answer(it).words() }
        assertEquals(listOf("Okay."), answerer.answer(ModelMessage.UserSaid("Wait, what's that noise?")).words())
        assertEquals(null, model.asked.last().mustCall)
        assertEquals(card(ReportState.Asking), cards.deck.value.shown)
        assertEquals(listOf(OttoBrief.FEEDBACK_SENT), answerer.answer(ModelMessage.UserSaid(CallCard.Report.SEND_WORDS)).words())
        assertEquals(1, box.sent.size)
    }

    @Test
    fun aQuestionAboutAnAlertThatSpokeBeforeTheProblemWasToldIsAnswered() = runTest {
        val model = model(okay, okay)
        val answerer = answerer(model, FakeFeedbackBox())
        answerer.answer(ask).words()
        answerer.answer(ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 117, limit = 115, unit = TemperatureUnit.Celsius)))).words()
        answerer.answer(ModelMessage.UserSaid("How far can I still drive like this?")).words()
        assertEquals(null, model.asked.last().mustCall)
    }

    @Test
    fun theProblemIsStillExpectedAfterOttoAsksWhetherTheUserIsThere() = runTest {
        val model = model(send())
        val answerer = answerer(model, FakeFeedbackBox())
        answerer.answer(ask).words()
        answerer.said("Still there?")
        assertEquals(listOf(readBack), answerer.answer(problem).words())
        assertEquals(OttoTool.SendFeedback, model.asked.single().mustCall)
    }

    @Test
    fun aNoTakesTheCardAway() = runTest {
        val answerer = answerer(model(send()), FakeFeedbackBox())
        listOf(ask, problem).forEach { answerer.answer(it).words() }
        assertEquals(listOf(OttoBrief.REPORT_DROPPED), answerer.answer(ModelMessage.UserSaid("No, forget it.")).words())
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aUserWhoNeedsAMomentIsStillAskedForTheProblem() = runTest {
        val model = model(okay, send())
        val answerer = answerer(model, FakeFeedbackBox())
        listOf(ask, ModelMessage.UserSaid("Um, hold on.")).forEach { answerer.answer(it).words() }
        assertEquals(listOf(readBack), answerer.answer(problem).words())
        assertEquals(listOf(null, OttoTool.SendFeedback), model.asked.map { it.mustCall })
    }

    @Test
    fun aReportSavedForLaterIsNeverCalledSent() = runTest {
        val answerer = answerer(model(send()), FakeFeedbackBox({ FeedbackSent.Saved }))
        listOf(ask, problem).forEach { answerer.answer(it).words() }
        assertEquals(listOf(OttoBrief.FEEDBACK_SAVED), answerer.answer(yes).words())
        assertEquals(card(ReportState.Saved), cards.deck.value.shown)
    }

    @Test
    fun aReportNobodyConfirmedIsNotSentWhenTheCallEnds() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(send()), box)
        listOf(ask, problem).forEach { answerer.answer(it).words() }
        cards.ended()
        assertEquals(card(ReportState.NotSent), cards.deck.value.shown)
        assertEquals(emptyList(), box.sent)
    }

    @Test
    fun aYesAfterAnAlertIsNotAYesToTheReport() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(send(), okay), box)
        listOf(ask, problem).forEach { answerer.answer(it).words() }
        answerer.said("Your engine is running hot.")
        answerer.answer(yes).words()
        assertEquals(emptyList(), box.sent)
    }

    @Test
    fun outsideTheFlowAReportHoldsTheLastThreeThingsTheUserSaid() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(okay, okay, okay, send()), box)
        val said = listOf("Hi.", "The map freezes.", "Only when I rotate it.", "Tell the team about that.").map { ModelMessage.UserSaid(it) }
        said.forEach { answerer.answer(it).words() }
        answerer.answer(yes).words()
        assertEquals("The map freezes.\nOnly when I rotate it.\nTell the team about that.", box.sent.single().userSaid)
    }
}
