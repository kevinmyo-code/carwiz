package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ConsultToolTest {
    private val readings = mapOf(
        "read_freeze_frame" to "Freeze frame for P0301: idle, cold engine.",
        "read_monitor_tests" to "Misfire counts: cylinder 1, 42.",
        "summarize_live_data" to "Live values over the last 60 s: short term fuel trim 18 %.",
    )
    private val log = mutableListOf<String>()
    private val call = ModelEvent.ToolCall("consult", mapOf("question" to " Why does it shake at idle? "))
    private val askedDeeper = "Can you take a deeper look?"

    private fun tool(consultant: Consultant, car: CarSnapshot = civicWithTwoCodes, adapter: AdapterSeen = obdLinkConnected) =
        ConsultTool(consultant, FakeCarTools(readings, snapshot = car, adapter = adapter), log::add)

    @Test
    fun theModelCanSendOnlyTheQuestionSoNoArgumentCarriesADecision() {
        assertEquals(listOf("question"), Units.entries.flatMap { units -> OttoTool.Consult.parameters(units).map { it.name } }.distinct())
    }

    @Test
    fun aConsultSendsTheCarCodesQuestionAndEveryReadingToThePort() = runTest {
        val consultant = FakeConsultant()
        val tool = tool(consultant)
        assertEquals(ConsultGate.OfferInstead(ConsultWhy.OfferAfterCodes), tool.admit(turn = 1, userSaid = "Why does it shake?"))
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), tool.admit(turn = 2, userSaid = "Yes please."))
        tool.run(call, ConsultWhy.OfferAfterCodes)
        val request = consultant.asked.single()
        assertEquals(ConsultWhy.OfferAfterCodes, request.why)
        assertEquals("Why does it shake at idle?", request.question)
        assertEquals("Civic", request.car)
        assertEquals(listOf("P0301", "P0171"), request.codes)
        val expected = listOf("Car: Civic.", "2019 VOLKSWAGEN Golf GTI", "41200 miles", "P0301 (Cylinder 1 misfire detected); P0171 (System too lean, bank 1)", "connected now") + readings.values
        assertEquals(emptyList(), expected.filter { it !in request.facts }, request.facts)
    }

    @Test
    fun anAnswerGoesBackToTheModelToSayInTheFirstPerson() = runTest {
        val outcome = tool(FakeConsultant(ConsultReply.Answered("Test the rear oxygen sensor first.", reused = false))).run(call, ConsultWhy.UserAsked)
        val told = (outcome as ToolOutcome.Told).result
        assertTrue("Test the rear oxygen sensor first." in told, told)
        assertTrue("first person" in told, told)
    }

    @Test
    fun aFailedConsultIsAFixedLineOttoSaysNeverTextForTheModelOrAnEmptyDiagnosis() = runTest {
        val outcome = tool(FakeConsultant(ConsultReply.Failed("the backend answered 502"))).run(call, ConsultWhy.UserAsked)
        assertEquals(ToolOutcome.Spoken(OttoBrief.DEEPER_LOOK_FAILED), outcome)
    }

    @Test
    fun theDailyCapIsToldSoOttoCanSayWhenTheNextOneIsPossible() = runTest {
        val told = (tool(FakeConsultant(ConsultReply.DailyCapReached)).run(call, ConsultWhy.UserAsked) as ToolOutcome.Told).result
        assertTrue(told.startsWith("Not done:"), told)
        assertTrue("tomorrow" in told, told)
    }

    @Test
    fun aConsultStillRunningFromEarlierIsToldSoOttoCanSayToAskAgainSoon() = runTest {
        val told = (tool(FakeConsultant(ConsultReply.StillRunning)).run(call, ConsultWhy.UserAsked) as ToolOutcome.Told).result
        assertTrue(told.startsWith("Not done:"), told)
        assertTrue("still running" in told, told)
        assertEquals("consult ran why=user_asked outcome=still_running", log.single())
    }

    @Test
    fun eachConsultLogsWhyItRanAndHowItEndedWithNoCarName() = runTest {
        val tool = tool(FakeConsultant(ConsultReply.Answered("Likely a vacuum leak.", reused = true)), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        tool.admit(turn = 1, userSaid = "Is it bad?")
        tool.admit(turn = 2, userSaid = "Are you sure?")
        tool.admit(turn = 3, userSaid = "Yes.")
        tool.run(call, ConsultWhy.OfferAfterPushback)
        assertEquals(
            listOf(
                "consult refused reason=no_explicit_ask",
                "consult offered ground=offer_after_pushback",
                "consult ran why=offer_after_pushback outcome=answered reused=true",
            ),
            log,
        )
        assertTrue(log.none { "GTI" in it || "P0420" in it }, "$log")
    }

    @Test
    fun aYesCountsOnlyOnTheUserTurnRightAfterTheOffer() = runTest {
        val tool = tool(FakeConsultant(), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        assertEquals(ConsultGate.OfferInstead(ConsultWhy.OfferAfterPushback), tool.admit(turn = 1, userSaid = "Are you sure?"))
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(turn = 3, userSaid = "Yes."))
    }

    @Test
    fun anOkayThatIsNoPushbackThenNoThanksAcrossTwoTurnsNeverRunAConsult() = runTest {
        val tool = tool(FakeConsultant(), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(turn = 1, userSaid = "Hmm, okay."))
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(turn = 2, userSaid = "No thanks."))
    }

    @Test
    fun anotherQuestionAfterARealOfferIsNoYes() = runTest {
        val tool = tool(FakeConsultant())
        assertEquals(ConsultGate.OfferInstead(ConsultWhy.OfferAfterCodes), tool.admit(turn = 1, userSaid = "Why does it shake?"))
        assertEquals(ConsultGate.Refused(ConsultRefusal.OfferNotAccepted), tool.admit(turn = 2, userSaid = "What does it cost?"))
    }

    @Test
    fun noThanksAfterARealOfferIsRefused() = runTest {
        val tool = tool(FakeConsultant())
        tool.admit(turn = 1, userSaid = "Why does it shake?")
        assertEquals(ConsultGate.Refused(ConsultRefusal.OfferNotAccepted), tool.admit(turn = 2, userSaid = "No thanks."))
        assertEquals("consult refused reason=offer_not_accepted", log.last())
    }

    @Test
    fun anAcceptedOfferIsSpentOnce() = runTest {
        val tool = tool(FakeConsultant(), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        tool.admit(turn = 1, userSaid = "Are you sure?")
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterPushback), tool.admit(turn = 2, userSaid = "Yes."))
        tool.ended()
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(turn = 3, userSaid = "Yes."))
    }

    @Test
    fun aSecondConsultWhileOneRunsIsRefusedUntilItEnds() = runTest {
        val tool = tool(FakeConsultant())
        assertEquals(ConsultGate.Eligible(ConsultWhy.UserAsked), tool.admit(turn = 1, userSaid = askedDeeper))
        assertEquals(ConsultGate.Refused(ConsultRefusal.AlreadyRunning), tool.admit(turn = 1, userSaid = askedDeeper))
        assertEquals(ConsultGate.Refused(ConsultRefusal.AlreadyRunning), tool.admit(turn = 2, userSaid = askedDeeper))
        tool.ended()
        assertEquals(ConsultGate.Eligible(ConsultWhy.UserAsked), tool.admit(turn = 3, userSaid = askedDeeper))
    }

    @Test
    fun aThirdAdmittedConsultInOneCallIsRefused() = runTest {
        val tool = tool(FakeConsultant())
        val gates = (1..3).map { turn -> tool.admit(turn = turn, userSaid = "Dig deeper.").also { if (it is ConsultGate.Eligible) tool.ended() } }
        assertEquals(listOf(ConsultGate.Eligible(ConsultWhy.UserAsked), ConsultGate.Eligible(ConsultWhy.UserAsked), ConsultGate.Refused(ConsultRefusal.CallCapReached)), gates)
    }

    @Test
    fun aRefusedConsultDoesNotUseUpTheCallsConsults() = runTest {
        val tool = tool(FakeConsultant(), car = gtiWithACatalystCode)
        repeat(3) { tool.admit(turn = it + 1, userSaid = "Is it bad?") }
        assertEquals(ConsultGate.Eligible(ConsultWhy.UserAsked), tool.admit(turn = 4, userSaid = askedDeeper))
    }

    @Test
    fun aCarNotScannedSaysSoInsteadOfListingNoCodes() = runTest {
        val consultant = FakeConsultant()
        tool(consultant, car = gtiNotSetUp, adapter = AdapterSeen.Never).run(call, ConsultWhy.UserAsked)
        val request = consultant.asked.single()
        assertEquals(emptyList(), request.codes)
        assertTrue("not been scanned" in request.facts, request.facts)
        assertTrue("none" !in request.facts, request.facts)
    }
}
