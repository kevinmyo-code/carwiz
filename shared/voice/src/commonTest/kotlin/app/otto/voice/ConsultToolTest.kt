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
    private val yes = ModelEvent.ToolCall("consult", mapOf("ask" to "accepted_offer", "pushback" to "false", "question" to " Why does it shake at idle? "))
    private val unasked = ModelEvent.ToolCall("consult", mapOf("pushback" to "false", "question" to "Is it bad?"))

    private fun tool(consultant: Consultant, car: CarSnapshot = civicWithTwoCodes, adapter: AdapterSeen = obdLinkConnected) =
        ConsultTool(consultant, FakeCarTools(readings, snapshot = car, adapter = adapter), log::add)

    @Test
    fun aConsultSendsTheCarCodesQuestionAndEveryReadingToThePort() = runTest {
        val consultant = FakeConsultant()
        val tool = tool(consultant)
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), tool.admit(yes))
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
        val tool = tool(FakeConsultant(ConsultReply.Answered("Likely a vacuum leak.", reused = true)))
        tool.admit(unasked)
        tool.run(yes, ConsultWhy.OfferAfterCodes)
        assertEquals(listOf("consult refused reason=no_explicit_ask", "consult ran why=offer_after_codes outcome=answered reused=true"), log)
        assertTrue(log.none { "Civic" in it || "P0301" in it }, "$log")
    }

    @Test
    fun aThirdAdmittedConsultInOneCallIsRefused() = runTest {
        val tool = tool(FakeConsultant())
        val gates = List(3) { tool.admit(yes) }
        assertEquals(listOf(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), ConsultGate.Refused(ConsultRefusal.CallCapReached)), gates)
    }

    @Test
    fun aRefusedConsultDoesNotUseUpTheCallsConsults() = runTest {
        val tool = tool(FakeConsultant())
        repeat(3) { tool.admit(unasked) }
        assertEquals(ConsultGate.Eligible(ConsultWhy.OfferAfterCodes), tool.admit(yes))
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
