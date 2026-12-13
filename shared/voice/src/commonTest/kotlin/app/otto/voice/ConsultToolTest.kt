package app.otto.voice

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
    private val yes = ModelEvent.ToolCall("consult", mapOf("accepted_offer" to "true", "pushback" to "false", "question" to " Why does it shake at idle? "))
    private val unasked = ModelEvent.ToolCall("consult", mapOf("accepted_offer" to "false", "pushback" to "false", "question" to "Is it bad?"))
    private val askedDeeper = "Can you take a deeper look?"

    private fun tool(consultant: Consultant, car: CarSnapshot = civicWithTwoCodes, adapter: AdapterSeen = obdLinkConnected) =
        ConsultTool(consultant, FakeCarTools(readings, snapshot = car, adapter = adapter), log::add)

    @Test
    fun aConsultSendsTheCarCodesQuestionAndEveryReadingToThePort() = runTest {
        val consultant = FakeConsultant()
        val tool = tool(consultant)
        assertEquals(ConsultGate.OfferInstead(ConsultWhy.OfferAfterCodes), tool.admit(unasked, turn = 1, userSaid = "Why does it shake?"))
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), tool.admit(yes, turn = 2, userSaid = "Yes please."))
        tool.run(yes, ConsultWhy.OfferAfterCodes)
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
        val said = tool(FakeConsultant(ConsultReply.Answered("Test the rear oxygen sensor first.", reused = false))).run(yes, ConsultWhy.UserAsked)
        assertTrue("Test the rear oxygen sensor first." in said, said)
        assertTrue("first person" in said, said)
    }

    @Test
    fun aFailedConsultIsToldAsAFailureAndNeverAsAnEmptyDiagnosis() = runTest {
        val said = tool(FakeConsultant(ConsultReply.Failed("finish_reason=MAX_TOKENS with no answer"))).run(yes, ConsultWhy.UserAsked)
        assertTrue(said.startsWith("Failed:"), said)
        assertTrue("could not finish the deeper look" in said, said)
    }

    @Test
    fun theDailyCapIsToldSoOttoCanSayWhenTheNextOneIsPossible() = runTest {
        val said = tool(FakeConsultant(ConsultReply.DailyCapReached)).run(yes, ConsultWhy.UserAsked)
        assertTrue(said.startsWith("Not done:"), said)
        assertTrue("tomorrow" in said, said)
    }

    @Test
    fun eachConsultLogsWhyItRanAndHowItEndedWithNoCarName() = runTest {
        val tool = tool(FakeConsultant(ConsultReply.Answered("Likely a vacuum leak.", reused = true)), car = gtiClearAfterARepair, adapter = AdapterSeen.Never)
        tool.admit(unasked, turn = 1, userSaid = "Is it bad?")
        tool.admit(unasked, turn = 2, userSaid = "Are you sure?")
        tool.admit(yes, turn = 3, userSaid = "Yes.")
        tool.run(yes, ConsultWhy.OfferAfterPushback)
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
        val tool = tool(FakeConsultant())
        tool.admit(unasked, turn = 1, userSaid = "What does that mean?")
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoOfferMade), tool.admit(yes, turn = 1, userSaid = "What does that mean?"))
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoOfferMade), tool.admit(yes, turn = 3, userSaid = "Yes."))
    }

    @Test
    fun aYesWithNoOfferRecordedIsRefusedEvenWhenTheModelSaysTheUserAgreed() = runTest {
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoOfferMade), tool(FakeConsultant()).admit(yes, turn = 1, userSaid = "Yes please."))
    }

    @Test
    fun anAcceptedOfferIsSpentOnce() = runTest {
        val tool = tool(FakeConsultant())
        tool.admit(unasked, turn = 1, userSaid = "Why?")
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), tool.admit(yes, turn = 2, userSaid = "Yes."))
        assertEquals(ConsultGate.Refused(ConsultRefusal.NoOfferMade), tool.admit(yes, turn = 3, userSaid = "Yes."))
    }

    @Test
    fun aThirdAdmittedConsultInOneCallIsRefused() = runTest {
        val tool = tool(FakeConsultant())
        val gates = (1..3).map { tool.admit(unasked, turn = it, userSaid = "Check again.") }
        assertEquals(listOf(ConsultGate.Eligible(ConsultWhy.UserAsked), ConsultGate.Eligible(ConsultWhy.UserAsked), ConsultGate.Refused(ConsultRefusal.CallCapReached)), gates)
    }

    @Test
    fun aRefusedConsultDoesNotUseUpTheCallsConsults() = runTest {
        val tool = tool(FakeConsultant(), car = gtiWithACatalystCode)
        repeat(3) { tool.admit(unasked, turn = it + 1, userSaid = "Is it bad?") }
        assertEquals(ConsultGate.Eligible(ConsultWhy.UserAsked), tool.admit(unasked, turn = 4, userSaid = askedDeeper))
    }

    @Test
    fun aCarNotScannedSaysSoInsteadOfListingNoCodes() = runTest {
        val consultant = FakeConsultant()
        tool(consultant, car = gtiNotSetUp, adapter = AdapterSeen.Never).run(yes, ConsultWhy.UserAsked)
        val request = consultant.asked.single()
        assertEquals(emptyList(), request.codes)
        assertTrue("not been scanned" in request.facts, request.facts)
        assertTrue("none" !in request.facts, request.facts)
    }
}
