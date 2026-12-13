package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ConsultGateTest {
    private data class Turn(
        val turn: String,
        val userSaid: String?,
        val expected: ConsultGate,
        val offeredLastTurn: ConsultWhy? = null,
        val car: CarSnapshot = civicWithTwoCodes,
        val adapter: AdapterSeen = obdLinkConnected,
        val consultsBefore: Int = 0,
        val consultedThisTurn: Boolean = false,
        val ottoSpokeThisTurn: Boolean = false,
    )

    private fun route(why: ConsultWhy) = ConsultGate.Eligible(why)

    private fun offer(ground: ConsultWhy) = ConsultGate.OfferInstead(ground)

    private fun doNotRoute(reason: ConsultRefusal) = ConsultGate.Refused(reason)

    private val clean = gtiClearAfterARepair
    private val noAdapter = AdapterSeen.Never

    private val turns = listOf(
        Turn("user asks for a deeper look on two codes", "Can you take a deeper look?", route(ConsultWhy.UserAsked)),
        Turn("user asks for a deeper look and is not sure what is wrong", "Can you take a deeper look? I'm not sure what's wrong.", route(ConsultWhy.UserAsked), car = clean, adapter = noAdapter),
        Turn("user asks whether they need a second opinion", "Do I need a second opinion?", route(ConsultWhy.UserAsked), car = clean, adapter = noAdapter),
        Turn("user pushes back and asks for a deeper look", "Are you sure? Take a deeper look.", route(ConsultWhy.UserAsked), car = clean, adapter = noAdapter),
        Turn("user answers an offer by asking for a deeper look", "Yes, take a deeper look.", route(ConsultWhy.UserAsked), offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user says yes after an offer on two codes", "Go ahead.", route(ConsultWhy.OfferAfterCodes), offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user says yes after an offer after pushback", "Sure.", route(ConsultWhy.OfferAfterPushback), offeredLastTurn = ConsultWhy.OfferAfterPushback, car = clean, adapter = noAdapter),
        Turn("user puts an offer off", "Okay, maybe later.", doNotRoute(ConsultRefusal.OfferNotAccepted), offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user says sure, later", "Sure, later.", doNotRoute(ConsultRefusal.OfferNotAccepted), offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user answers an offer with a question", "OK, but what does P0300 mean?", doNotRoute(ConsultRefusal.OfferNotAccepted), offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user says please and asks something else", "please tell me what P0171 means", doNotRoute(ConsultRefusal.OfferNotAccepted), offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user says no thanks after an offer", "No thanks.", doNotRoute(ConsultRefusal.OfferNotAccepted), offeredLastTurn = ConsultWhy.OfferAfterCodes),
        Turn("user says yes with no offer spoken", "Yes please.", doNotRoute(ConsultRefusal.NoExplicitAsk), car = clean, adapter = noAdapter),
        Turn("user says yes with no offer spoken, on two codes", "Yes please.", offer(ConsultWhy.OfferAfterCodes)),
        Turn("model consults on two codes when the user asked a small question", "What does P0301 mean?", offer(ConsultWhy.OfferAfterCodes)),
        Turn("user pushes back", "Are you sure?", offer(ConsultWhy.OfferAfterPushback), car = clean, adapter = noAdapter),
        Turn("model spoke before it consulted on two codes", "What is wrong with it?", doNotRoute(ConsultRefusal.SpokeBeforeOffer), ottoSpokeThisTurn = true),
        Turn("model spoke before it consulted on an ask", "Can you take a deeper look?", route(ConsultWhy.UserAsked), car = clean, adapter = noAdapter, ottoSpokeThisTurn = true),
        Turn("model spoke before it consulted on a yes to an offer", "Yes.", route(ConsultWhy.OfferAfterCodes), offeredLastTurn = ConsultWhy.OfferAfterCodes, ottoSpokeThisTurn = true),
        Turn("model consults when the user did not push back", "Hmm, okay.", doNotRoute(ConsultRefusal.NoExplicitAsk), car = clean, adapter = noAdapter),
        Turn("user asks for a rescan", "I cleared the codes, can you check again?", doNotRoute(ConsultRefusal.NoExplicitAsk), car = clean),
        Turn("model consults on two codes with the adapter not connected now", "What is wrong with it?", doNotRoute(ConsultRefusal.NoExplicitAsk), adapter = AdapterSeen.Before),
        Turn("model consults on one code", "Is it bad?", doNotRoute(ConsultRefusal.NoExplicitAsk), car = gtiWithACatalystCode),
        Turn("model consults on one code repeated twice", "Is it bad?", doNotRoute(ConsultRefusal.NoExplicitAsk), car = gtiWithTheSameCodeTwice),
        Turn("model consults before any scan", "Is it bad?", doNotRoute(ConsultRefusal.NoExplicitAsk), car = gtiNotSetUp),
        Turn("model consults on a photo turn with no words", null, doNotRoute(ConsultRefusal.NoExplicitAsk), car = clean),
        Turn("user asks for a deeper look with no car in the app", "Take a deeper look.", doNotRoute(ConsultRefusal.NoCar), car = CarSnapshot.NoCar, adapter = noAdapter),
        Turn("model consults again in the turn that ran one", "Yes.", doNotRoute(ConsultRefusal.TurnCapReached), offeredLastTurn = ConsultWhy.OfferAfterCodes, consultsBefore = 1, consultedThisTurn = true),
        Turn("user says yes to a second offer in the call", "Yes.", route(ConsultWhy.OfferAfterCodes), offeredLastTurn = ConsultWhy.OfferAfterCodes, consultsBefore = 1),
        Turn("user says yes to an offer after two consults", "Yes.", doNotRoute(ConsultRefusal.CallCapReached), offeredLastTurn = ConsultWhy.OfferAfterCodes, consultsBefore = 2),
        Turn("user asks for a third deeper look in the call", "Dig deeper.", doNotRoute(ConsultRefusal.CallCapReached), consultsBefore = 2),
        Turn("user asks for a deeper look in the turn that ran one", "Dig deeper.", doNotRoute(ConsultRefusal.TurnCapReached), consultsBefore = 1, consultedThisTurn = true),
    )

    @Test
    fun eachExampleTurnRoutesOnlyWhenTheGateAllowsIt() {
        val wrong = turns.mapNotNull { turn ->
            val context = ConsultContext(turn.userSaid, turn.car, turn.adapter, turn.consultsBefore, turn.consultedThisTurn, turn.ottoSpokeThisTurn, turn.offeredLastTurn)
            val gate = ConsultGate.of(context)
            "${turn.turn}: expected ${turn.expected}, got $gate".takeIf { gate != turn.expected }
        }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun withNoOfferOnTheTurnBeforeAnAskRunsAtOnceAndNothingElseRuns() {
        val asks = listOf("Can you take a deeper look?", "Do I need a second opinion?", "Are you sure? Take a deeper look.", "Second opinion. Yes. Go ahead.", "Dig deeper.")
        val others = listOf("Yes.", "Yes please.", "Go ahead.", "Are you sure?", "What is wrong with it?", "I cleared the codes, can you check again?", "Is it bad?", null)
        val cars = listOf(civicWithTwoCodes, gtiClearAfterARepair, gtiNotSetUp)
        fun gates(said: List<String?>) = said.flatMap { words -> cars.map { car -> ConsultGate.of(ConsultContext(words, car, obdLinkConnected, 0, false, false, null)) } }
        assertEquals(List(asks.size * cars.size) { route(ConsultWhy.UserAsked) }, gates(asks))
        assertEquals(emptyList(), gates(others).filterIsInstance<ConsultGate.Eligible>())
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
