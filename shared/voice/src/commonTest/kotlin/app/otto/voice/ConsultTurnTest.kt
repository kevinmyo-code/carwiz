package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ConsultTurnTest {
    private val log = mutableListOf<String>()
    private val readings = mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live")
    private val claimed = ModelEvent.ToolCall("consult", mapOf("accepted_offer" to "true", "pushback" to "true", "question" to "Why the misfire?"))
    private val consult = ModelEvent.ToolCall("consult", mapOf("question" to "Is it bad?"))
    private val askedDeeper = ModelMessage.UserSaid("Can you take a deeper look?")
    private val whatIsWrong = ModelMessage.UserSaid("What is wrong with it?")
    private val yes = ModelMessage.UserSaid("Yes please.")
    private val offer = listOf(OttoBrief.DEEPER_LOOK_OFFER)

    private fun TestScope.answerer(model: FakeLanguageModel, consultant: Consultant) =
        ModelAndTools(model, FakeCarTools(readings, snapshot = civicWithTwoCodes, adapter = obdLinkConnected), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), consultant, log::add, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private suspend fun ModelAndTools.offered() = assertEquals(offer, answer(whatIsWrong).words())

    @Test
    fun anAskOnTwoCodesRunsTheConsultOnTheSameTurnWithNoOffer() = runTest {
        val consultant = FakeConsultant(takesMs = 10_600)
        val model = model(listOf(consult), listOf(ModelEvent.Text("I think it is the cylinder 1 injector.")))
        val answerer = answerer(model, consultant)
        val said = answerer.answer(askedDeeper).words()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", "I think it is the cylinder 1 injector."), said)
        assertEquals(ConsultWhy.UserAsked, consultant.asked.single().why)
        val conversation = model.asked.last().conversation
        assertTrue(conversation.none { it == ModelMessage.OttoSaid(OttoBrief.DEEPER_LOOK_OFFER) })
        assertTrue("It is most likely the cylinder 1 injector." in conversation.filterIsInstance<ModelMessage.ToolAnswered>().last().result)
        assertTrue(conversation.none { it == ModelMessage.OttoSaid(OttoBrief.LOOKING_INTO_IT) })
        assertEquals(listOf("consult ran why=user_asked outcome=answered reused=false"), log)
    }

    @Test
    fun aConsultOnTwoCodesTheUserDidNotAskForIsOfferedAndRunsOnlyOnAYes() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(consult), listOf(consult), listOf(ModelEvent.Text("I think it is the injector.")))
        val answerer = answerer(model, consultant)
        assertEquals(offer, answerer.answer(whatIsWrong).words())
        assertEquals(emptyList(), consultant.asked)
        answerer.answer(yes).words()
        assertEquals(ConsultWhy.OfferAfterCodes, consultant.asked.single().why)
        assertEquals(listOf("consult offered ground=offer_after_codes", "consult ran why=offer_after_codes outcome=answered reused=false"), log)
    }

    @Test
    fun aToneTagWithNoWordsBeforeAConsultStillGetsTheSpokenOffer() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(ModelEvent.Text("[tone:concerned]"), consult))
        assertEquals(offer, answerer(model, consultant).answer(whatIsWrong).words())
        assertEquals(emptyList(), consultant.asked)
    }

    @Test
    fun anAskBeyondTheCallCapIsToldToTheModelAndRunsNoConsult() = runTest {
        val consultant = FakeConsultant()
        val done = listOf(ModelEvent.Text("I think it is the injector."))
        val model = model(listOf(consult), done, listOf(consult), done, listOf(consult), listOf(ModelEvent.Text("I can't take another deeper look in this call.")))
        val answerer = answerer(model, consultant)
        repeat(2) { answerer.answer(askedDeeper).words() }
        assertEquals(listOf("I can't take another deeper look in this call."), answerer.answer(askedDeeper).words())
        assertEquals(2, consultant.asked.size)
        assertEquals(ConsultRefusal.CallCapReached.told, model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().last().result)
    }

    @Test
    fun argumentsTheModelClaimsOnlyGetTheSpokenOfferAndNeverReachThePort() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(claimed))
        assertEquals(offer, answerer(model, consultant).answer(ModelMessage.UserSaid("Is it bad?")).words())
        assertEquals(emptyList(), consultant.asked)
    }

    @Test
    fun anOfferCutOffBeforeItIsSpokenIsNotRecorded() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(consult), listOf(consult))
        val answerer = answerer(model, consultant)
        val first = launch { answerer.answer(whatIsWrong).collect { awaitCancellation() } }
        delay(1_000)
        first.cancelAndJoin()
        assertEquals(offer, answerer.answer(yes).words())
        assertEquals(emptyList(), consultant.asked)
    }

    @Test
    fun aConsultTheUserCutsOffGivesTheCallsSlotBack() = runTest {
        val consultant = FakeConsultant(takesMs = 10_600)
        val done = listOf(ModelEvent.Text("I think it is the injector."))
        val model = model(listOf(consult), listOf(consult), listOf(consult), listOf(consult), done, listOf(consult), listOf(consult), done)
        val answerer = answerer(model, consultant)
        answerer.offered()
        val cutOff = launch { answerer.answer(yes).words() }
        delay(2_000)
        cutOff.cancelAndJoin()
        repeat(2) {
            answerer.offered()
            answerer.answer(yes).words()
        }
        assertEquals(3, consultant.asked.size)
        assertEquals(1, consultant.cancelled)
    }

    @Test
    fun aSiblingToolThatFailsDuringTheWaitGivesTheConsultsSlotBack() = runTest {
        val consultant = FakeConsultant(takesMs = 30_000)
        val findPort = ModelEvent.ToolCall("find_obd_port", emptyMap())
        val done = listOf(ModelEvent.Text("I think it is the injector."))
        val model = model(listOf(consult), listOf(consult, findPort), listOf(consult), listOf(consult), done, listOf(consult), listOf(consult), done)
        val tools = FakeCarTools(readings + ("find_obd_port" to "under the dash"), snapshot = civicWithTwoCodes, adapter = obdLinkConnected, takesMsFor = mapOf("find_obd_port" to 120_000))
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), consultant, log::add, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        answerer.offered()
        assertFailsWith<VendorTimeout> { answerer.answer(yes).words() }
        repeat(2) {
            answerer.offered()
            answerer.answer(yes).words()
        }
        assertEquals(3, consultant.asked.size)
    }

    @Test
    fun aYesToAnOfferInOttosOwnWordsRunsTheConsultEvenWhenHeSpeaksFirst() = runTest {
        val consultant = FakeConsultant()
        val ownOffer = listOf(ModelEvent.Text("I'd check the coil. Want me to take a deeper look?"))
        val model = model(ownOffer, listOf(ModelEvent.Text("Sure thing. "), consult), listOf(ModelEvent.Text("I think it is the injector.")))
        val answerer = answerer(model, consultant)
        answerer.answer(whatIsWrong).words()
        assertEquals(emptyList(), consultant.asked)
        answerer.answer(ModelMessage.UserSaid("Yes, go ahead.")).words()
        assertEquals(ConsultWhy.OfferInOwnWords, consultant.asked.single().why)
    }

    @Test
    fun anythingButAPlainYesToAnOfferInOttosOwnWordsRunsNoConsult() = runTest {
        val consultant = FakeConsultant()
        val ownOffer = listOf(ModelEvent.Text("Want me to take a deeper look?"))
        val model = model(ownOffer, listOf(consult), listOf(ModelEvent.Text("Okay.")))
        val answerer = answerer(model, consultant)
        answerer.answer(whatIsWrong).words()
        answerer.answer(ModelMessage.UserSaid("What does it cost?")).words()
        assertEquals(emptyList(), consultant.asked)
        assertEquals("consult refused reason=offer_not_accepted", log.last())
    }

    @Test
    fun theModelSpeakingBeforeItConsultsGetsNoOffer() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(ModelEvent.Text("Has it been idling rough? "), consult), listOf(ModelEvent.Text("Tell me more.")))
        val said = answerer(model, consultant).answer(ModelMessage.UserSaid("What is wrong with it?")).words()
        assertEquals(listOf("Has it been idling rough? ", "\n", "Tell me more."), said)
        assertEquals(ConsultRefusal.SpokeBeforeOffer.told, model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().last().result)
    }

    @Test
    fun twoConsultCallsInOneRoundRunOneConsult() = runTest {
        val consultant = FakeConsultant(takesMs = 10_600)
        val model = model(listOf(consult), listOf(consult, consult), listOf(ModelEvent.Text("I think it is the injector.")))
        val answerer = answerer(model, consultant)
        answerer.offered()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", "I think it is the injector."), answerer.answer(yes).words())
        assertEquals(1, consultant.asked.size)
        val answers = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }
        assertEquals(ConsultRefusal.TurnCapReached.told, answers.last())
    }

    @Test
    fun noSecondConsultRunsInALaterRoundOfTheSameTurn() = runTest {
        val consultant = FakeConsultant()
        val model = model(listOf(consult), listOf(consult), listOf(consult), listOf(ModelEvent.Text("I think it is the injector.")))
        val answerer = answerer(model, consultant)
        answerer.offered()
        answerer.answer(yes).words()
        assertEquals(1, consultant.asked.size)
        assertEquals(ConsultRefusal.TurnCapReached.told, model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().last().result)
    }

    @Test
    fun aFailedConsultEndsTheTurnWithAFixedLineAndNoMoreModelRounds() = runTest {
        val model = model(listOf(consult), listOf(consult), listOf(ModelEvent.Text("I guess it is the injector.")))
        val answerer = answerer(model, FakeConsultant(ConsultReply.Failed("the backend answered 504"), takesMs = 3_000))
        answerer.offered()
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n", OttoBrief.DEEPER_LOOK_FAILED), answerer.answer(yes).words())
        assertEquals(2, model.asked.size)
        answerer.answer(ModelMessage.UserSaid("OK.")).words()
        assertTrue(ModelMessage.OttoSaid(OttoBrief.DEEPER_LOOK_FAILED) in model.asked.last().conversation)
    }

    @Test
    fun hangingUpDuringAConsultCancelsItAndNothingIsSpokenAfterwards() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val consultant = FakeConsultant(takesMs = 10_600)
        val model = model(listOf(consult), listOf(consult), listOf(ModelEvent.Text("I think it is the injector.")))
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val answerer = ModelAndTools(model, FakeCarTools(readings, snapshot = civicWithTwoCodes, adapter = obdLinkConnected), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, consultant, log::add, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        answerer.offered()
        val speechOut = FakeSpeechOut(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(3_200)),
            ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early)),
            FakeSpeechToText(clock, heard = listOf("Yes please.")),
            answerer,
            speechOut,
            timer,
        )
        val calling = launch { coordinator.call() }
        delay(6_000)
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n"), speechOut.spoken)
        calling.cancelAndJoin()
        delay(60_000)
        assertEquals(listOf(OttoBrief.LOOKING_INTO_IT, "\n"), speechOut.spoken)
        assertEquals(1, consultant.cancelled)
        assertEquals(2, model.asked.size)
        assertEquals(emptyList(), speechOut.apologisedAtMs)
        assertEquals(CallState.Ended, coordinator.state.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aConsultLongerThanTheToolWaitStillAnswers() = runTest {
        val model = model(listOf(consult), listOf(consult), listOf(ModelEvent.Text("Done.")))
        val answerer = answerer(model, FakeConsultant(takesMs = 25_000))
        answerer.offered()
        val offeredAt = testScheduler.currentTime
        answerer.answer(yes).words()
        assertTrue(testScheduler.currentTime - offeredAt > TOOL_TIMEOUT_MS)
        assertEquals("consult ran why=offer_after_codes outcome=answered reused=false", log.last())
    }

    @Test
    fun aConsultThatNeverAnswersTimesOutAsAConsult() = runTest {
        val model = model(listOf(consult), listOf(consult), listOf(ModelEvent.Text("Done.")))
        val answerer = answerer(model, FakeConsultant(takesMs = 120_000))
        answerer.offered()
        val trouble = assertFailsWith<VendorTimeout> { answerer.answer(yes).words() }
        assertEquals(VendorWait.Consult, trouble.wait)
    }
}
