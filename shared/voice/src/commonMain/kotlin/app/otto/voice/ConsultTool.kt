package app.otto.voice

import kotlinx.datetime.TimeZone

class ConsultTool(
    private val consultant: Consultant,
    private val tools: CarTools,
    private val issues: KnownIssues,
    private val log: VoiceLog,
    private val zone: () -> TimeZone,
) {
    private var consultsThisCall = 0
    private var consultedOnTurn: Int? = null
    private var offer: Offer? = null

    fun admit(ottoSpoke: Boolean, turn: Int, userSaid: String?): ConsultGate {
        val offeredLastTurn = offer?.takeIf { it.turn == turn - 1 }?.ground
        val gate = ConsultGate.of(ConsultContext(userSaid, tools.car(), tools.adapter(), consultsThisCall, consultedOnTurn == turn, ottoSpoke, offeredLastTurn))
        when (gate) {
            is ConsultGate.Eligible -> {
                consultsThisCall++
                consultedOnTurn = turn
                offer = null
            }
            is ConsultGate.OfferInstead -> Unit
            is ConsultGate.Refused -> log.write("consult refused reason=${gate.reason.wire}")
        }
        return gate
    }

    fun offered(turn: Int, ground: ConsultWhy) {
        offer = Offer(turn, ground)
        log.write("consult offered ground=${ground.wire}")
    }

    fun interrupted() {
        if (offer == null) return
        offer = null
        log.write("consult offer voided")
    }

    fun cancelled() {
        consultsThisCall--
        log.write("consult cancelled")
    }

    suspend fun run(call: ModelEvent.ToolCall, why: ConsultWhy): ToolOutcome {
        val car = tools.car()
        val name = checkNotNull(car.name) { "the car left the app between the consult gate and the consult" }
        val facts = ConsultFacts.of(car, tools.adapter(), tools, issues, zone())
        val reply = consultant.consult(ConsultRequest(why, ConsultAsked.of(call.arguments).question, name, ConsultFacts.codes(car), facts))
        log.write("consult ran why=${why.wire} outcome=${ConsultReport.outcome(reply)}")
        if (reply == ConsultReply.StillRunning) consultsThisCall--
        return ConsultReport.of(reply)
    }

    private data class Offer(val turn: Int, val ground: ConsultWhy)
}
