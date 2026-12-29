package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DecodeWarning
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ConsultToolTest {
    private val readings = mapOf(
        "read_freeze_frame" to "Freeze frame for P0301: idle, cold engine.",
        "read_monitor_tests" to "Misfire counts: cylinder 1, 42.",
        "summarize_live_data" to "Live values over the last 60 s: short term fuel trim 18 %.",
    )
    private val log = mutableListOf<String>()
    private val call = ModelEvent.ToolCall("consult", mapOf("question" to " Why does it shake at idle? "))

    private fun tool(consultant: Consultant, car: CarSnapshot = civicWithTwoCodes, adapter: AdapterSeen = obdLinkConnected) =
        ConsultTool(consultant, FakeCarTools(readings, snapshot = car, adapter = adapter), KnownIssues(FakeVehicleKnowledge()), log::add, { TimeZone.UTC })

    @Test
    fun theModelCanSendOnlyTheQuestionSoNoArgumentCarriesADecision() {
        assertEquals(listOf("question"), Units.entries.flatMap { units -> OttoTool.Consult.parameters(units).map { it.name } }.distinct())
    }

    @Test
    fun aConsultSendsTheCarCodesQuestionAndEveryReadingToThePort() = runTest {
        val consultant = FakeConsultant()
        val tool = tool(consultant)
        assertEquals(ConsultGate.OfferInstead(ConsultWhy.OfferAfterCodes), tool.admit(ottoSpoke = false, turn = 1, userSaid = "Why does it shake?"))
        tool.offered(turn = 1, ground = ConsultWhy.OfferAfterCodes)
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), tool.admit(ottoSpoke = false, turn = 2, userSaid = "Yes please."))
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
    fun aVinInTheQuestionStaysOnThePhone() = runTest {
        val consultant = FakeConsultant()
        tool(consultant).run(ModelEvent.ToolCall("consult", mapOf("question" to "What is wrong with my car, VIN 1HGCM82633A004352?")), ConsultWhy.UserAsked)
        assertEquals("What is wrong with my car, VIN [VIN]?", consultant.asked.single().question)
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
        assertEquals(ToolOutcome.Apology(OttoBrief.DEEPER_LOOK_FAILED), outcome)
    }

    @Test
    fun theDailyCapIsToldSoOttoCanSayWhenTheNextOneIsPossible() = runTest {
        val told = (tool(FakeConsultant(ConsultReply.DailyCapReached)).run(call, ConsultWhy.UserAsked) as ToolOutcome.Told).result
        assertTrue(told.startsWith("Not done:"), told)
        assertTrue("tomorrow" in told, told)
    }

    @Test
    fun aConsultStillRunningFromEarlierIsToldAndGivesTheCallsSlotBack() = runTest {
        val consultant = FakeConsultant(ConsultReply.StillRunning)
        val tool = tool(consultant)
        val gates = (1..3).map { n ->
            tool.offered(turn = 2 * n - 1, ground = ConsultWhy.OfferAfterCodes)
            tool.admit(ottoSpoke = false, turn = 2 * n, userSaid = "Yes.").also { if (n == 1) assertTrue("still running" in (tool.run(call, ConsultWhy.OfferAfterCodes) as ToolOutcome.Told).result) }
        }
        assertEquals(List(3) { ConsultGate.Eligible(ConsultWhy.OfferAfterCodes) }, gates)
        assertEquals("consult ran why=offer_after_codes outcome=still_running", log.first { it.startsWith("consult ran") })
    }

    @Test
    fun eachConsultLogsWhyItRanAndHowItEndedWithNoCarName() = runTest {
        val tool = tool(FakeConsultant(ConsultReply.Answered("Likely a vacuum leak.", reused = true)), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        tool.admit(ottoSpoke = false, turn = 1, userSaid = "Is it bad?")
        tool.admit(ottoSpoke = false, turn = 2, userSaid = "Are you sure?")
        tool.offered(turn = 2, ground = ConsultWhy.OfferAfterPushback)
        tool.admit(ottoSpoke = false, turn = 3, userSaid = "Yes.")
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

    private suspend fun factsWithTheAdapterIn(place: AdapterReads): String {
        val consultant = FakeConsultant()
        tool(consultant, adapter = AdapterSeen.ConnectedNow("OBDLink CX", place)).run(call, ConsultWhy.UserAsked)
        return consultant.asked.single().facts
    }

    @Test
    fun aConsultHearsThatTheAdapterIsInAnotherCar() = runTest {
        val expected = mapOf(
            AdapterReads.GarageCar("Accord") to "connected now, but the adapter is plugged into another car from the garage, the Accord, so it does not read this car.",
            AdapterReads.UnknownCar() to "connected now, but the adapter is plugged into another car, which is not in the garage, so it does not read this car.",
            AdapterReads.NotReadYet to "connected now, but the app has not read yet which car the adapter is plugged into.",
        )
        expected.forEach { (place, line) -> assertContains(factsWithTheAdapterIn(place), "OBD adapter: $line") }
    }

    @Test
    fun anOfferTheGateAllowedIsNotRecordedUntilItIsSpoken() = runTest {
        val tool = tool(FakeConsultant(), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        assertEquals(ConsultGate.OfferInstead(ConsultWhy.OfferAfterPushback), tool.admit(ottoSpoke = false, turn = 1, userSaid = "Are you sure?"))
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(ottoSpoke = false, turn = 2, userSaid = "Yes."))
    }

    @Test
    fun anOfferCutOffByTheUserIsVoided() = runTest {
        val tool = tool(FakeConsultant(), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        tool.offered(turn = 1, ground = ConsultWhy.OfferAfterPushback)
        tool.interrupted()
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(ottoSpoke = false, turn = 2, userSaid = "Yes."))
        assertEquals("consult offer voided", log.last { it != "consult refused reason=no_explicit_ask" })
    }

    @Test
    fun anOfferAfterOttoSpokeOnTheTurnIsRefusedAndToldToComeFirst() = runTest {
        val gate = tool(FakeConsultant()).admit(ottoSpoke = true, turn = 1, userSaid = "What is wrong with it?")
        assertEquals(ConsultGate.Refused(ConsultRefusal.SpokeBeforeOffer), gate)
        assertTrue("without speaking first" in ConsultRefusal.SpokeBeforeOffer.told)
    }

    @Test
    fun aYesCountsOnlyOnTheUserTurnRightAfterTheOffer() = runTest {
        val tool = tool(FakeConsultant(), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        tool.offered(turn = 1, ground = ConsultWhy.OfferAfterPushback)
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(ottoSpoke = false, turn = 3, userSaid = "Yes."))
    }

    @Test
    fun anythingButAPlainYesAfterAnOfferIsRefused() = runTest {
        val tool = tool(FakeConsultant())
        tool.offered(turn = 1, ground = ConsultWhy.OfferAfterCodes)
        assertEquals(ConsultGate.Refused(ConsultRefusal.OfferNotAccepted), tool.admit(ottoSpoke = false, turn = 2, userSaid = "Okay, maybe later."))
        assertEquals("consult refused reason=offer_not_accepted", log.last())
    }

    @Test
    fun anAcceptedOfferIsSpentOnce() = runTest {
        val tool = tool(FakeConsultant(), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        tool.offered(turn = 1, ground = ConsultWhy.OfferAfterPushback)
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterPushback), tool.admit(ottoSpoke = false, turn = 2, userSaid = "Yes."))
        assertEquals(ConsultGate.Refused(ConsultRefusal.TurnCapReached), tool.admit(ottoSpoke = false, turn = 2, userSaid = "Yes."))
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoExplicitAsk), tool.admit(ottoSpoke = false, turn = 3, userSaid = "Yes."))
    }

    @Test
    fun aThirdAdmittedConsultInOneCallIsRefused() = runTest {
        val tool = tool(FakeConsultant())
        val gates = (1..3).map { n ->
            tool.offered(turn = 2 * n - 1, ground = ConsultWhy.OfferAfterCodes)
            tool.admit(ottoSpoke = false, turn = 2 * n, userSaid = "Yes.")
        }
        assertEquals(listOf(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), ConsultGate.Refused(ConsultRefusal.CallCapReached)), gates)
    }

    @Test
    fun aRefusedConsultDoesNotUseUpTheCallsConsults() = runTest {
        val tool = tool(FakeConsultant(), car = gtiWithACatalystCode)
        repeat(3) { tool.admit(ottoSpoke = false, turn = it + 1, userSaid = "Is it bad?") }
        tool.offered(turn = 4, ground = ConsultWhy.OfferAfterPushback)
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterPushback), tool.admit(ottoSpoke = false, turn = 5, userSaid = "Yes."))
    }

    @Test
    fun aDirectAskIsAdmittedAtOnceWithNoOfferAndLogsThatTheUserAsked() = runTest {
        val consultant = FakeConsultant()
        val tool = tool(consultant)
        val gate = tool.admit(ottoSpoke = false, turn = 1, userSaid = "Can you take a deeper look?")
        assertEquals(ConsultGate.Eligible(ConsultWhy.UserAsked), gate)
        tool.run(call, ConsultWhy.UserAsked)
        assertEquals(ConsultWhy.UserAsked, consultant.asked.single().why)
        assertEquals(listOf("consult ran why=user_asked outcome=answered reused=false"), log)
    }

    @Test
    fun anAskOverAnOpenOfferRunsAsAnAskAndSpendsTheOffer() = runTest {
        val tool = tool(FakeConsultant())
        tool.offered(turn = 1, ground = ConsultWhy.OfferAfterCodes)
        assertEquals(ConsultGate.Eligible(ConsultWhy.UserAsked), tool.admit(ottoSpoke = false, turn = 2, userSaid = "Yes, take a deeper look."))
        assertEquals(ConsultGate.OfferInstead(ConsultWhy.OfferAfterCodes), tool.admit(ottoSpoke = false, turn = 3, userSaid = "Yes."))
    }

    @Test
    fun aDirectAskBeyondTheCallCapIsRefusedAndOttoIsToldToSaySo() = runTest {
        val tool = tool(FakeConsultant())
        val gates = (1..3).map { turn -> tool.admit(ottoSpoke = false, turn = turn, userSaid = "Dig deeper.") }
        assertEquals(listOf(ConsultGate.Eligible(ConsultWhy.UserAsked), ConsultGate.Eligible(ConsultWhy.UserAsked), ConsultGate.Refused(ConsultRefusal.CallCapReached)), gates)
        assertEquals("consult refused reason=call_cap", log.last())
        assertTrue("tell them you cannot take another" in ConsultRefusal.CallCapReached.told, ConsultRefusal.CallCapReached.told)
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

    @Test
    fun aDoubtfulDecodeReachesTheConsultWithItsCaveatAndNoSettledEngine() = runTest {
        val prius = CarDetails("TOYOTA", "Prius", 2012, Engine.Combustion(1.8, 4, code = "2ZR-FXE", induction = null), Fuel.Hybrid)
        val car = CarSnapshot.NotScanned("Prius", CarSetup(prius, null, emptyList(), decodeWarnings = setOf(DecodeWarning.CheckDigitWrong)), id = CarId("Prius"))
        val consultant = FakeConsultant()
        tool(consultant, car = car).run(call, ConsultWhy.UserAsked)
        val facts = consultant.asked.single().facts
        assertTrue("The VIN decode may be wrong: the VIN's check digit does not match the rest of it." in facts, facts)
        assertTrue("the exact engine is not certain" in facts, facts)
        assertTrue("The exact engine is known" !in facts, facts)
    }
}
