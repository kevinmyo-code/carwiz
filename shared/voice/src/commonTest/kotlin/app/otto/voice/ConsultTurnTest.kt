package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ConsultTurnTest {
    private val log = mutableListOf<String>()
    private val readings = mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live")
    private val claimed = ModelEvent.ToolCall("consult", mapOf("accepted_offer" to "true", "pushback" to "true", "question" to "Why the misfire?"))
    private val unasked = ModelEvent.ToolCall("consult", mapOf("question" to "Is it bad?"))
    private val askedDeeper = ModelMessage.UserSaid("Can you take a deeper look?")

    private fun TestScope.answerer(model: FakeLanguageModel, consultant: Consultant) =
        ModelAndTools(model, FakeCarTools(readings, snapshot = civicWithTwoCodes, adapter = obdLinkConnected), TurnTimer(testScheduler.timeSource, RecordedMarks()), consultant, log::add)

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun anAdmittedConsultSaysOneWaitingLineAtOnceThenTheAnswer() = runTest {
        val model = model(listOf(unasked), listOf(ModelEvent.Text("I think it is the cylinder 1 injector.")))
        val said = answerer(model, FakeConsultant(takesMs = 10_600)).answer(askedDeeper).toList()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", "I think it is the cylinder 1 injector."), said)
        val answered = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().single()
        assertEquals("consult", answered.tool)
        assertTrue("It is most likely the cylinder 1 injector." in answered.result, answered.result)
        assertTrue(model.asked.last().conversation.none { it == ModelMessage.OttoSaid(OttoBrief.LOOKING_INTO_IT) })
    }

    @Test
    fun aConsultTheUserDidNotAskForBecomesAnOfferAndAYesOnTheNextTurnRunsIt() = runTest {
        val consultant = FakeConsultant(takesMs = 10_600)
        val model = model(
            listOf(unasked),
            listOf(ModelEvent.Text("Would you like me to take a deeper look?")),
            listOf(unasked),
            listOf(ModelEvent.Text("I think it is the injector.")),
        )
        val answerer = answerer(model, consultant)
        assertEquals(listOf("Would you like me to take a deeper look?"), answerer.answer(ModelMessage.UserSaid("What is wrong with it?")).toList())
        assertEquals(emptyList(), consultant.asked)
        assertEquals(ConsultReport.OFFER_IT, model.asked[1].conversation.filterIsInstance<ModelMessage.ToolAnswered>().single().result)
        val said = answerer.answer(ModelMessage.UserSaid("Yes please.")).toList()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", "I think it is the injector."), said)
        assertEquals(ConsultWhy.OfferAfterCodes, consultant.asked.single().why)
    }

    @Test
    fun aYesAndAPushbackTheModelClaimsOnlyLetOttoOfferAndNeverReachThePort() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(claimed), listOf(ModelEvent.Text("It is a lean code.")))
        val said = answerer(model, consultant).answer(ModelMessage.UserSaid("Is it bad?")).toList()
        assertEquals(listOf("It is a lean code."), said)
        assertEquals(emptyList(), consultant.asked)
        val answered = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().single()
        assertEquals(ConsultReport.OFFER_IT, answered.result)
    }

    @Test
    fun twoConsultCallsInOneRoundRunOneConsult() = runTest {
        val consultant = FakeConsultant(takesMs = 10_600)
        val model = model(listOf(unasked, unasked), listOf(ModelEvent.Text("I think it is the injector.")))
        val said = answerer(model, consultant).answer(askedDeeper).toList()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", "I think it is the injector."), said)
        assertEquals(1, consultant.asked.size)
        val answers = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }
        assertEquals(ConsultRefusal.AlreadyRunning.told, answers.last())
    }

    @Test
    fun aConsultCutOffByTheUserNoLongerCountsAsRunning() = runTest {
        val consultant = FakeConsultant(takesMs = 10_600)
        val model = model(listOf(unasked), listOf(unasked), listOf(ModelEvent.Text("I think it is the injector.")))
        val answerer = answerer(model, consultant)
        val first = launch { answerer.answer(askedDeeper).toList() }
        delay(2_000)
        first.cancelAndJoin()
        val said = answerer.answer(askedDeeper).toList()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", "I think it is the injector."), said)
        assertEquals(2, consultant.asked.size)
    }

    @Test
    fun aFailedConsultEndsTheTurnWithAFixedLineAndNoMoreModelRounds() = runTest {
        val model = model(listOf(unasked), listOf(ModelEvent.Text("I guess it is the injector.")))
        val answerer = answerer(model, FakeConsultant(ConsultReply.Failed("the backend answered 504"), takesMs = 3_000))
        val said = answerer.answer(askedDeeper).toList()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", OttoBrief.DEEPER_LOOK_FAILED), said)
        assertEquals(1, model.asked.size)
        answerer.answer(ModelMessage.UserSaid("OK.")).toList()
        assertTrue(ModelMessage.OttoSaid(OttoBrief.DEEPER_LOOK_FAILED) in model.asked.last().conversation)
    }

    @Test
    fun hangingUpDuringAConsultCancelsItAndNothingIsSpokenAfterwards() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val consultant = FakeConsultant(takesMs = 10_600)
        val model = model(listOf(unasked), listOf(ModelEvent.Text("I think it is the injector.")))
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val speechOut = FakeSpeechOut(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(3_200)),
            ScriptedTurns(1_000L to TurnEvent.UserStarted, 2_000L to TurnEvent.UserFinished(TurnEndReason.Early)),
            FakeSpeechToText(clock, heard = listOf("Can you take a deeper look?")),
            ModelAndTools(model, FakeCarTools(readings, snapshot = civicWithTwoCodes, adapter = obdLinkConnected), timer, consultant, log::add),
            speechOut,
            FakeMemory(),
            timer,
        )
        val calling = launch { coordinator.call() }
        delay(6_000)
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n"), speechOut.spoken)
        calling.cancelAndJoin()
        delay(60_000)
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n"), speechOut.spoken)
        assertEquals(1, consultant.cancelled)
        assertEquals(1, model.asked.size)
        assertEquals(emptyList(), speechOut.apologisedAtMs)
        assertEquals(CallState.Ended, coordinator.state.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aConsultLongerThanTheToolWaitStillAnswers() = runTest {
        val model = model(listOf(unasked), listOf(ModelEvent.Text("Done.")))
        answerer(model, FakeConsultant(takesMs = 25_000)).answer(askedDeeper).toList()
        assertTrue(testScheduler.currentTime > TOOL_TIMEOUT_MS)
        assertEquals(listOf("consult ran why=user_asked outcome=answered reused=false"), log)
    }

    @Test
    fun aConsultThatNeverAnswersTimesOutAsAConsult() = runTest {
        val model = model(listOf(unasked), listOf(ModelEvent.Text("Done.")))
        val trouble = assertFailsWith<VendorTimeout> { answerer(model, FakeConsultant(takesMs = 120_000)).answer(askedDeeper).toList() }
        assertEquals(VendorWait.Consult, trouble.wait)
    }
}
