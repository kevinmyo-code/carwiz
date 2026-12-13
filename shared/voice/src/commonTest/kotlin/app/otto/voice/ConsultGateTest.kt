package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ConsultGateTest {
    private data class Turn(
        val turn: String,
        val arguments: Map<String, String>,
        val expected: ConsultGate,
        val car: CarSnapshot = civicWithTwoCodes,
        val adapter: AdapterSeen = obdLinkConnected,
        val consultsBefore: Int = 0,
    )

    private fun route(why: ConsultWhy) = ConsultGate.Eligible(why)

    private fun doNotRoute(reason: ConsultRefusal) = ConsultGate.Refused(reason)

    private fun sent(ask: String?, pushback: Boolean = false): Map<String, String> = buildMap {
        ask?.let { put("ask", it) }
        put("pushback", pushback.toString())
        put("question", "What is wrong with my car?")
    }

    private val askedDeeper = sent("asked_for_deeper_look")
    private val saidYes = sent("accepted_offer")
    private val saidYesAfterPushback = sent("accepted_offer", pushback = true)

    private val turns = listOf(
        Turn("user asks for a deeper look on two codes", askedDeeper, route(ConsultWhy.UserAsked)),
        Turn("user asks for a deeper look with no codes", askedDeeper, route(ConsultWhy.UserAsked), car = gtiClearAfterARepair, adapter = AdapterSeen.Never),
        Turn("user says yes to the offer on two codes, connected", saidYes, route(ConsultWhy.OfferAfterCodes)),
        Turn("user says yes to the offer after pushing back", saidYesAfterPushback, route(ConsultWhy.OfferAfterPushback), car = gtiClearAfterARepair, adapter = AdapterSeen.Never),
        Turn("user says yes to the offer on two codes and pushed back", saidYesAfterPushback, route(ConsultWhy.OfferAfterCodes)),
        Turn("user says yes to the offer on two codes, adapter not connected now", saidYes, doNotRoute(ConsultRefusal.OfferNotAllowed), adapter = AdapterSeen.Before),
        Turn("user says yes to the offer on one code", saidYes, doNotRoute(ConsultRefusal.OfferNotAllowed), car = gtiWithACatalystCode),
        Turn("user says yes to the offer on one code repeated twice", saidYes, doNotRoute(ConsultRefusal.OfferNotAllowed), car = gtiWithTheSameCodeTwice),
        Turn("user says yes to the offer before any scan", saidYes, doNotRoute(ConsultRefusal.OfferNotAllowed), car = gtiNotSetUp),
        Turn("model consults for a small question, nobody asked", sent(null), doNotRoute(ConsultRefusal.NoExplicitAsk)),
        Turn("model sends an ask it made up", sent("seems_hard"), doNotRoute(ConsultRefusal.NoExplicitAsk)),
        Turn("model claims pushback but nobody asked", sent(null, pushback = true), doNotRoute(ConsultRefusal.NoExplicitAsk)),
        Turn("user asks for a deeper look with no car in the app", askedDeeper, doNotRoute(ConsultRefusal.NoCar), car = CarSnapshot.NoCar, adapter = AdapterSeen.Never),
        Turn("user asks for a second deeper look in the call", askedDeeper, route(ConsultWhy.UserAsked), consultsBefore = 1),
        Turn("user asks for a third deeper look in the call", askedDeeper, doNotRoute(ConsultRefusal.CallCapReached), consultsBefore = 2),
        Turn("user says yes to a third offer in the call", saidYesAfterPushback, doNotRoute(ConsultRefusal.CallCapReached), consultsBefore = 2),
    )

    @Test
    fun eachExampleTurnRoutesOnlyWhenTheGateAllowsIt() {
        val wrong = turns.mapNotNull { turn ->
            val gate = ConsultGate.of(ConsultContext(ConsultAsked.of(turn.arguments), turn.car, turn.adapter, turn.consultsBefore))
            "${turn.turn}: expected ${turn.expected}, got $gate".takeIf { gate != turn.expected }
        }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun anOfferIsOpenOnlyWithTwoDifferentCodesWhileConnected() {
        assertEquals(true, ConsultGate.offerOpen(civicWithTwoCodes, obdLinkConnected))
        assertEquals(false, ConsultGate.offerOpen(civicWithTwoCodes, AdapterSeen.Before))
        assertEquals(false, ConsultGate.offerOpen(gtiWithACatalystCode, obdLinkConnected))
        assertEquals(false, ConsultGate.offerOpen(gtiWithTheSameCodeTwice, obdLinkConnected))
        assertEquals(false, ConsultGate.offerOpen(gtiNotSetUp, obdLinkConnected))
    }
}
