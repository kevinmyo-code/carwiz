package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class FeedbackTurnTest {
    private val log = mutableListOf<String>()
    private val readBack = ModelEvent.Text("Got it: you'd like the app to show your fuel economy. Want me to send that?")
    private val suggested = ModelMessage.UserSaid("I have a suggestion: the app should show my fuel economy.")
    private val reported = ModelMessage.UserSaid("I want to report a problem, the app keeps disconnecting from my adapter.")
    private val yes = ModelMessage.UserSaid("Yes, send it.")
    private val no = ModelMessage.UserSaid("No, never mind.")
    private val sentLine = ModelEvent.Text("Sent. Thanks for telling us.")

    private fun send(type: String, summary: String = "Show fuel economy in the app.") =
        ModelEvent.ToolCall(OttoTool.SendFeedback.toolName, mapOf("type" to type, "summary" to summary))

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: FakeLanguageModel, box: FeedbackBox, marks: RecentTurnMarks = RecentTurnMarks()) =
        ModelAndTools(
            model, FakeCarTools(), KnownIssues(FakeVehicleKnowledge()), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, log::add,
            SaveConfirmations(Random(1)), FeedbackTool(box, marks, log::add),
        )

    private fun FakeLanguageModel.toolResults() = asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }

    @Test
    fun aYesAfterTheReadBackSendsTheSuggestionWithTheUsersWords() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(readBack), listOf(send("suggestion")), listOf(sentLine))
        val answerer = answerer(model, box)
        assertEquals(listOf(readBack.delta), answerer.answer(suggested).toList())
        assertEquals(emptyList(), box.sent)
        assertEquals(listOf(sentLine.delta), answerer.answer(yes).toList())
        assertEquals(listOf<Feedback>(Feedback.Suggestion("Show fuel economy in the app.", listOf(suggested.text, yes.text))), box.sent)
        assertTrue(model.toolResults().single().startsWith("Sent"))
        assertEquals(listOf("feedback sent type=suggestion"), log)
    }

    @Test
    fun aNoAfterTheReadBackSendsNothing() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(readBack), listOf(ModelEvent.Text("Okay, I won't send it.")))
        val answerer = answerer(model, box)
        answerer.answer(suggested).toList()
        assertEquals(listOf("Okay, I won't send it."), answerer.answer(no).toList())
        assertEquals(emptyList(), box.sent)
    }

    @Test
    fun aCallAfterTheUserSaysNoSendsNothingAndTellsTheModelSo() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(readBack), listOf(send("suggestion")), listOf(ModelEvent.Text("Okay, nothing was sent.")))
        val answerer = answerer(model, box)
        answerer.answer(suggested).toList()
        assertEquals(listOf("Okay, nothing was sent."), answerer.answer(no).toList())
        assertEquals(emptyList(), box.sent)
        assertEquals(listOf(FeedbackRefusal.Declined.told), model.toolResults())
        assertEquals(listOf("feedback refused reason=declined"), log)
    }

    @Test
    fun aCallBeforeAnyReadBackSendsNothingAndAsksTheModelToReadBack() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(send("suggestion")), listOf(readBack))
        assertEquals(listOf(readBack.delta), answerer(model, box).answer(suggested).toList())
        assertEquals(emptyList(), box.sent)
        assertEquals(listOf(FeedbackRefusal.NotReadBack.told), model.toolResults())
    }

    @Test
    fun theOpeningQuestionIsNotAReadBack() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(send("suggestion")), listOf(readBack))
        val answerer = answerer(model, box)
        answerer.asked("What can I help you with today?")
        answerer.answer(suggested).toList()
        assertEquals(emptyList(), box.sent)
        assertEquals(listOf(FeedbackRefusal.NotReadBack.told), model.toolResults())
    }

    @Test
    fun aCallWithAnUnknownTypeOrNoSummarySendsNothing() = runTest {
        listOf(send("praise"), send("suggestion", summary = " ")).forEach { call ->
            val box = FakeFeedbackBox()
            val model = model(listOf(readBack), listOf(call), listOf(ModelEvent.Text("Let me try that again.")))
            val answerer = answerer(model, box)
            answerer.answer(suggested).toList()
            answerer.answer(yes).toList()
            assertEquals(emptyList(), box.sent)
            assertEquals(listOf(FeedbackRefusal.NotValid.told), model.toolResults())
        }
    }

    @Test
    fun aSendTheBackendRefusesSpeaksThatItCouldNotSendAndTellsTheModelPlainly() =
        assertNotSent(FakeFeedbackBox({ FeedbackSent.Failed("the backend answered 503") }), "feedback not_sent type=suggestion cause=the backend answered 503")

    @Test
    fun aSendThatThrowsSpeaksThatItCouldNotSend() =
        assertNotSent(FakeFeedbackBox({ throw IllegalStateException("socket closed") }), "feedback not_sent type=suggestion cause=IllegalStateException")

    @Test
    fun aSendThatHangsSpeaksThatItCouldNotSend() =
        assertNotSent(FakeFeedbackBox({ awaitCancellation() }), "feedback not_sent type=suggestion cause=timed_out", listOf(OttoBrief.SENDING_IT, "\n"))

    private fun assertNotSent(box: FakeFeedbackBox, logged: String, checkIn: List<String> = emptyList()) = runTest {
        val model = model(listOf(readBack), listOf(send("suggestion")), listOf(ModelEvent.Text("Okay.")))
        val answerer = answerer(model, box)
        answerer.answer(suggested).toList()
        assertEquals(checkIn + OttoBrief.FEEDBACK_NOT_SENT, answerer.answer(yes).toList())
        answerer.answer(ModelMessage.UserSaid("Okay.")).toList()
        assertEquals(listOf(FeedbackOutcome.NOT_SENT), model.toolResults())
        assertEquals(listOf(logged), log)
    }

    @Test
    fun aProblemCarriesTheTurnMarksOfTheLastFiveTurns() = runTest {
        val box = FakeFeedbackBox()
        val marks = RecentTurnMarks()
        val model = model(listOf(readBack), listOf(send("problem", "The app keeps disconnecting from the adapter.")), listOf(sentLine))
        val answerer = answerer(model, box, marks)
        repeat(6) { marks.mark(TurnMark.TurnStart(CallState.Listening)) }
        answerer.answer(reported).toList()
        marks.mark(TurnMark.TurnStart(CallState.Listening))
        answerer.answer(yes).toList()
        val problem = box.sent.single() as Feedback.Problem
        assertEquals("The app keeps disconnecting from the adapter.", problem.summary)
        assertEquals(listOf(reported.text, yes.text), problem.userWords)
        assertEquals(RecentTurnMarks.TURNS, problem.turnMarks.size)
        assertTrue(problem.turnMarks.last().any { it.startsWith("tool_args name=${OttoTool.SendFeedback.toolName}") })
        assertEquals(listOf("feedback sent type=problem"), log)
    }

    @Test
    fun theUsersWordsAreTheirLastFourTurnsAndLeaveOutPhotos() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(ModelEvent.Text("Okay.")), listOf(ModelEvent.Text("Okay.")), listOf(ModelEvent.Text("Okay.")), listOf(readBack), listOf(send("suggestion")), listOf(sentLine))
        val answerer = answerer(model, box)
        val turns = listOf("One.", "Two.", OttoBrief.PHOTO_SHOWN_EARLIER, "Three.").map(ModelMessage::UserSaid)
        turns.forEach { answerer.answer(it).toList() }
        answerer.answer(yes).toList()
        assertEquals(listOf("One.", "Two.", "Three.", yes.text), box.sent.single().userWords)
    }
}
