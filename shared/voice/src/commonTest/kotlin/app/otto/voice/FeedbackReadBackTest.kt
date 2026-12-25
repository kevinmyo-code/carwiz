package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class FeedbackReadBackTest {
    private val log = mutableListOf<String>()
    private val suggested = ModelMessage.UserSaid("I have a suggestion: the app should show my fuel economy.")
    private val reported = ModelMessage.UserSaid("I want to report a problem, the app keeps disconnecting from my adapter.")
    private val yes = ModelMessage.UserSaid("Yes.")
    private val no = ModelMessage.UserSaid("No, never mind.")
    private val suggestionReadBack = "Got it: the app should show my fuel economy. Is that the idea? Say yes and I'll send it to the team."
    private val okay = listOf(ModelEvent.Text("Okay."))
    private val connected = SetupResult.Connected("OBDLink CX", emptyList())

    private fun send(type: String, summary: String = "the app should show my fuel economy.") =
        ModelEvent.ToolCall(OttoTool.SendFeedback.toolName, mapOf("type" to type, "summary" to summary))

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: LanguageModel, box: FeedbackBox, marks: RecentTurnMarks = RecentTurnMarks(), tools: CarTools = FakeCarTools()) =
        ModelAndTools(
            model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, log::add,
            SaveConfirmations(Random(1)), FeedbackTool(box, marks, log::add),
            { TimeZone.UTC },
        )

    private fun FakeLanguageModel.toolResults() = asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }

    @Test
    fun aSuggestionIsReadBackInTheFixedLineAndNothingIsSentYet() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(send("suggestion")), okay)
        val answerer = answerer(model, box)
        assertEquals(listOf(suggestionReadBack), answerer.answer(suggested).words())
        assertEquals(1, model.asked.size)
        assertEquals(emptyList(), box.sent)
        answerer.answer(ModelMessage.UserSaid("What's my oil life?")).words()
        assertEquals(listOf(FeedbackOutcome.NOT_SENT), model.toolResults())
    }

    @Test
    fun aProblemIsReadBackInItsOwnLineWithTheSummaryAsGiven() = runTest {
        val model = model(listOf(send("problem", "The app keeps disconnecting from my adapter")))
        val said = answerer(model, FakeFeedbackBox()).answer(reported).words()
        assertEquals(listOf("Got it: The app keeps disconnecting from my adapter. Is that the issue? Say yes and I'll send it to the team."), said)
    }

    @Test
    fun aPlainYesOnTheNextTurnSendsTheSuggestionWithTheRequestTurnAndNoModelRound() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(send("suggestion")))
        val answerer = answerer(model, box)
        answerer.answer(suggested).words()
        assertEquals(listOf(OttoBrief.FEEDBACK_SENT), answerer.answer(yes).words())
        assertEquals(1, model.asked.size)
        assertEquals(listOf<Feedback>(Feedback.Suggestion("the app should show my fuel economy", suggested.text)), box.sent)
        assertEquals(listOf("feedback read_back type=suggestion", "feedback sent type=suggestion"), log)
    }

    @Test
    fun yesSendItAlsoSends() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(listOf(send("suggestion"))), box)
        answerer.answer(suggested).words()
        answerer.answer(ModelMessage.UserSaid("Yes, send it.")).words()
        assertEquals(1, box.sent.size)
    }

    @Test
    fun aNoDropsItAndOttoSaysSoWithNoModelRound() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(send("suggestion")), okay)
        val answerer = answerer(model, box)
        answerer.answer(suggested).words()
        assertEquals(listOf(OttoBrief.REPORT_DROPPED), answerer.answer(no).words())
        assertEquals(1, model.asked.size)
        answerer.answer(ModelMessage.UserSaid("Send it.")).words()
        assertEquals(emptyList(), box.sent)
        assertEquals(listOf("feedback read_back type=suggestion", "feedback dropped"), log)
    }

    @Test
    fun aYesOnALaterTurnSendsNothing() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(listOf(send("suggestion")), okay, okay), box)
        answerer.answer(suggested).words()
        answerer.answer(ModelMessage.UserSaid("What's my oil life?")).words()
        assertEquals(listOf("Okay."), answerer.answer(yes).words())
        assertEquals(emptyList(), box.sent)
    }

    @Test
    fun anAllowBetweenTheReadBackAndTheYesIsNotATurnSoTheYesStillSends() = runTest {
        val box = FakeFeedbackBox()
        val retry = SetupRetry(FakeAdapterSetup(SetupResult.Stopped(SetupStop.PermissionMissing), connected))
        val answerer = answerer(model(listOf(send("suggestion")), listOf(ModelEvent.Text("You're connected."))), box, tools = OwingCarTools(retry))
        answerer.answer(suggested).words()
        retry.connect()
        retry.allowed()
        answerer.answer(ModelMessage.AppNoticed.BluetoothAllowed).words()
        assertEquals(listOf(OttoBrief.FEEDBACK_SENT), answerer.answer(yes).words())
        assertEquals(1, box.sent.size)
    }

    @Test
    fun aYesWithAConnectOwedSpeaksTheFeedbackLineAndLeavesTheConnectForLater() = runTest {
        val box = FakeFeedbackBox()
        val retry = SetupRetry(FakeAdapterSetup(SetupResult.Stopped(SetupStop.PermissionMissing), connected))
        val answerer = answerer(model(listOf(send("suggestion"))), box, tools = OwingCarTools(retry))
        answerer.answer(suggested).words()
        retry.connect()
        assertEquals(listOf(OttoBrief.FEEDBACK_SENT), answerer.answer(yes).words())
        assertEquals(1, box.sent.size)
        assertTrue(retry.due(SetupTrigger.UserTurn))
    }

    @Test
    fun aYesOverTheReadBackIsAskedAgainAndOnlyTheNextYesSends() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(send("suggestion")))
        val answerer = answerer(model, box)
        answerer.answer(suggested).words()
        answerer.interrupted()
        assertEquals(listOf(suggestionReadBack), answerer.answer(yes).words())
        assertEquals(emptyList(), box.sent)
        assertEquals(listOf(OttoBrief.FEEDBACK_SENT), answerer.answer(yes).words())
        assertEquals(1, box.sent.size)
        assertEquals(1, model.asked.size)
    }

    @Test
    fun aTapOnSendOverTheReadBackSends() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(listOf(send("suggestion"))), box)
        answerer.answer(suggested).words()
        answerer.interrupted()
        assertEquals(listOf(OttoBrief.FEEDBACK_SENT), answerer.answer(ModelMessage.UserSaid(CallCard.Report.SEND_WORDS)).words())
        assertEquals(1, box.sent.size)
    }

    @Test
    fun aTapOnSendALaterTurnStillSends() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(listOf(send("suggestion")), okay), box)
        answerer.answer(suggested).words()
        answerer.answer(ModelMessage.UserSaid("What's my oil life?")).words()
        answerer.answer(ModelMessage.UserSaid(CallCard.Report.SEND_WORDS)).words()
        assertEquals(listOf(suggested.text), box.sent.map { it.userSaid })
    }

    @Test
    fun aSecondCallInTheSameTurnIsRefusedAndOnlyTheFirstIsReadBack() = runTest {
        val box = FakeFeedbackBox()
        val model = model(listOf(send("suggestion"), send("problem", "the app crashes")), okay)
        val answerer = answerer(model, box)
        assertEquals(listOf(suggestionReadBack), answerer.answer(suggested).words())
        answerer.answer(yes).words()
        assertEquals(listOf(FeedbackType.Suggestion), box.sent.map { it.type })
    }

    @Test
    fun aSecondCallInTheSameTurnIsToldWhy() = runTest {
        val model = model(listOf(send("suggestion"), send("problem", "the app crashes")), okay)
        val answerer = answerer(model, FakeFeedbackBox())
        answerer.answer(suggested).words()
        answerer.answer(ModelMessage.UserSaid("Hmm.")).words()
        assertEquals(listOf(FeedbackOutcome.NOT_SENT, FeedbackRefusal.TurnCapReached.told), model.toolResults())
    }

    @Test
    fun aCallWithAnUnknownTypeOrNoSummaryIsRefusedAndNothingWaits() = runTest {
        listOf(send("praise"), send("suggestion", summary = " ")).forEach { call ->
            log.clear()
            val box = FakeFeedbackBox()
            val model = model(listOf(call), listOf(ModelEvent.Text("What would you like to tell the team?")), okay)
            val answerer = answerer(model, box)
            answerer.answer(suggested).words()
            answerer.answer(yes).words()
            assertEquals(emptyList(), box.sent)
            assertEquals(listOf(FeedbackRefusal.NotValid.told), model.toolResults())
        }
    }

    @Test
    fun aSendTheBackendRefusesSpeaksThatItCouldNotSend() =
        assertNotSent(FakeFeedbackBox({ FeedbackSent.Failed("http_429") }), "feedback not_sent type=suggestion cause=http_429")

    @Test
    fun aSendThatThrowsSpeaksThatItCouldNotSend() =
        assertNotSent(FakeFeedbackBox({ throw IllegalStateException("socket to api.example.com closed") }), "feedback not_sent type=suggestion cause=IllegalStateException")

    @Test
    fun aSendThatHangsSpeaksThatItCouldNotSend() =
        assertNotSent(FakeFeedbackBox({ awaitCancellation() }), "feedback not_sent type=suggestion cause=timed_out", listOf(OttoBrief.ON_IT, "\n"))

    private fun assertNotSent(box: FakeFeedbackBox, logged: String, checkIn: List<String> = emptyList()) = runTest {
        val model = model(listOf(send("suggestion")), okay)
        val answerer = answerer(model, box)
        answerer.answer(suggested).words()
        assertEquals(checkIn + OttoBrief.FEEDBACK_NOT_SENT, answerer.answer(yes).words())
        answerer.answer(ModelMessage.UserSaid("Okay.")).words()
        assertTrue(model.asked.last().conversation.contains(ModelMessage.OttoSaid(OttoBrief.FEEDBACK_NOT_SENT)))
        assertEquals(logged, log.last())
    }

    @Test
    fun aProblemCarriesTheMarksOfTheLastFiveTurnsUpToTheRequest() = runTest {
        val box = FakeFeedbackBox()
        val marks = RecentTurnMarks()
        val answerer = answerer(model(listOf(send("problem", "The app keeps disconnecting from the adapter."))), box, marks)
        repeat(6) { marks.mark(TurnMark.TurnStart(CallState.Listening)) }
        answerer.answer(reported).words()
        marks.mark(TurnMark.TurnStart(CallState.Listening))
        answerer.answer(yes).words()
        val problem = box.sent.single() as Feedback.Problem
        assertEquals(reported.text, problem.userSaid)
        assertEquals(RecentTurnMarks.TURNS, problem.turnMarks.size)
        assertTrue(problem.turnMarks.last().any { it.startsWith("tool_args name=${OttoTool.SendFeedback.toolName}") })
        assertEquals("feedback sent type=problem", log.last())
    }

    @Test
    fun theSummaryAndTheUsersWordsAreCapped() = runTest {
        val box = FakeFeedbackBox()
        val answerer = answerer(model(listOf(send("suggestion", "s".repeat(1_500)))), box)
        answerer.answer(ModelMessage.UserSaid("w".repeat(3_000))).words()
        answerer.answer(yes).words()
        val sent = box.sent.single()
        assertEquals(FeedbackAsked.SUMMARY_CHARS, sent.summary.length)
        assertEquals(FeedbackTool.USER_SAID_CHARS, sent.userSaid.length)
    }

    @Test
    fun aSaveBesideTheReadBackIsStillConfirmed() = runTest {
        val gti = CarDetails("VOLKSWAGEN", "Golf GTI", 2019, null, null)
        val needsOdometer = CarSnapshot.NotScanned("GTI", CarSetup(gti, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer))), id = CarId("GTI"))
        val saved = CarSnapshot.NotScanned("GTI", CarSetup(gti, odometer = null, gaps = emptyList()), id = CarId("GTI"))
        val tools = SavingCarTools(needsOdometer, saved, Instant.parse("2026-12-14T09:00:00Z"))
        val saveOdometer = ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "48000"))
        val model = model(listOf(saveOdometer, send("suggestion")), okay)
        val answerer = answerer(model, FakeFeedbackBox(), tools = tools)
        val reply = answerer.answer(ModelMessage.UserSaid("It's at 48,000 miles, and the app should show my fuel economy.")).words().joinToString("")
        assertTrue("48,000 miles" in reply, reply)
        assertTrue(reply.endsWith(suggestionReadBack), reply)
        answerer.answer(ModelMessage.UserSaid("Hmm.")).words()
        val told = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().associate { it.tool to it.told }
        assertTrue(told.getValue("save_car_details")?.contains("48,000 miles") == true, "$told")
        assertEquals(null, told.getValue(OttoTool.SendFeedback.toolName))
    }

    private fun FakeLanguageModel.feedbackResults() =
        asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().filter { it.tool == OttoTool.SendFeedback.toolName }.map { it.result }

    @Test
    fun anAnswerThatIsNotAPlainYesLeavesTheModelToldItWasNotSent() = runTest {
        listOf("Okay, but not now.", "Send it later.", "Hmm.", "What would it say?").forEach { said ->
            val box = FakeFeedbackBox()
            val model = model(listOf(send("suggestion")), okay)
            val answerer = answerer(model, box)
            answerer.answer(suggested).words()
            answerer.answer(ModelMessage.UserSaid(said)).words()
            assertEquals(emptyList(), box.sent, said)
            assertEquals(listOf(FeedbackOutcome.NOT_SENT), model.feedbackResults(), said)
        }
    }


    @Test
    fun aSentReadBackLeavesTheModelToldItWasSent() = runTest {
        val model = model(listOf(send("suggestion")), okay)
        val answerer = answerer(model, FakeFeedbackBox())
        answerer.answer(suggested).words()
        answerer.answer(yes).words()
        answerer.answer(ModelMessage.UserSaid("Thanks.")).words()
        assertEquals(listOf(FeedbackOutcome.SENT), model.feedbackResults())
    }

    @Test
    fun aFailedSendLeavesTheModelToldItWasNotSent() = runTest {
        val model = model(listOf(send("suggestion")), okay)
        val answerer = answerer(model, FakeFeedbackBox({ FeedbackSent.Failed("http_503") }))
        answerer.answer(suggested).words()
        answerer.answer(yes).words()
        answerer.answer(ModelMessage.UserSaid("Okay.")).words()
        assertEquals(listOf(FeedbackOutcome.FAILED), model.feedbackResults())
    }
}
