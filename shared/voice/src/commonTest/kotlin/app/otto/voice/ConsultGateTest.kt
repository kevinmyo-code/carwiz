package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ConsultGateTest {
    private data class Turn(
        val turn: String,
        val userSaid: String?,
        val expected: ConsultGate,
        val acceptedOffer: Boolean = false,
        val pushbackReported: Boolean = false,
        val offeredLastTurn: ConsultWhy? = null,
        val car: CarSnapshot = civicWithTwoCodes,
        val adapter: AdapterSeen = obdLinkConnected,
        val consultsBefore: Int = 0,
    )

    private fun route(why: ConsultWhy) = ConsultGate.Eligible(why)

    private fun offer(ground: ConsultWhy) = ConsultGate.OfferInstead(ground)

    private fun doNotRoute(reason: ConsultRefusal) = ConsultGate.Refused(reason)

    private val clean = gtiClearAfterARepair
    private val noAdapter = AdapterSeen.Never

    private val turns = listOf(
        Turn("user asks for a deeper look on two codes", "Can you take a deeper look?", route(ConsultWhy.UserAsked)),
        Turn("user asks for a second opinion with no codes and no adapter", "I'd like a second opinion.", route(ConsultWhy.UserAsked), car = clean, adapter = noAdapter),
        Turn("user asks for a deeper look while the model says it is a yes", "Yes, take a deeper look.", route(ConsultWhy.UserAsked), acceptedOffer = true),
        Turn("user says yes on the turn after an offer on two codes", "Yes please.", route(ConsultWhy.OfferAfterCodes), acceptedOffer = true, offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user says yes on the turn after an offer after pushback", "Sure.", route(ConsultWhy.OfferAfterPushback), acceptedOffer = true, offeredLastTurn = ConsultWhy.OfferAfterPushback, car = clean, adapter = noAdapter),
        Turn("model sends a yes with no offer recorded", "Yes please.", doNotRoute(ConsultRefusal.NoOfferMade), acceptedOffer = true),
        Turn("model sends a yes with no offer, even on two codes", "OK.", doNotRoute(ConsultRefusal.NoOfferMade), acceptedOffer = true, pushbackReported = true),
        Turn("model consults on two codes when the user asked a small question", "What does P0301 mean?", offer(ConsultWhy.OfferAfterCodes)),
        Turn("model consults after the user pushes back in words", "Are you sure?", offer(ConsultWhy.OfferAfterPushback), car = clean, adapter = noAdapter),
        Turn("model reports a pushback the code did not hear", "Hmm, okay.", offer(ConsultWhy.OfferAfterPushback), pushbackReported = true, car = clean, adapter = noAdapter),
        Turn("model consults on two codes with the adapter not connected now", "What is wrong with it?", doNotRoute(ConsultRefusal.NoExplicitAsk), adapter = AdapterSeen.Before),
        Turn("model consults on one code", "Is it bad?", doNotRoute(ConsultRefusal.NoExplicitAsk), car = gtiWithACatalystCode),
        Turn("model consults on one code repeated twice", "Is it bad?", doNotRoute(ConsultRefusal.NoExplicitAsk), car = gtiWithTheSameCodeTwice),
        Turn("model consults before any scan", "Is it bad?", doNotRoute(ConsultRefusal.NoExplicitAsk), car = gtiNotSetUp),
        Turn("model consults on a photo turn with no words", null, doNotRoute(ConsultRefusal.NoExplicitAsk), car = clean),
        Turn("user turns a deeper look down", "I don't need a deeper look.", doNotRoute(ConsultRefusal.NoExplicitAsk), car = clean),
        Turn("user asks for a deeper look with no car in the app", "Take a deeper look.", doNotRoute(ConsultRefusal.NoCar), car = CarSnapshot.NoCar, adapter = noAdapter),
        Turn("user asks for a second deeper look in the call", "Check again.", route(ConsultWhy.UserAsked), consultsBefore = 1),
        Turn("user asks for a third deeper look in the call", "Check again.", doNotRoute(ConsultRefusal.CallCapReached), consultsBefore = 2),
        Turn("user says yes to an offer after two consults", "Yes.", doNotRoute(ConsultRefusal.CallCapReached), acceptedOffer = true, offeredLastTurn = ConsultWhy.OfferAfterCodes, consultsBefore = 2),
    )

    @Test
    fun eachExampleTurnRoutesOnlyWhenTheGateAllowsIt() {
        val wrong = turns.mapNotNull { turn ->
            val arguments = mapOf("accepted_offer" to turn.acceptedOffer.toString(), "pushback" to turn.pushbackReported.toString(), "question" to "What is wrong?")
            val context = ConsultContext(ConsultAsked.of(arguments), turn.userSaid, turn.car, turn.adapter, turn.consultsBefore, turn.offeredLastTurn)
            val gate = ConsultGate.of(context)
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
