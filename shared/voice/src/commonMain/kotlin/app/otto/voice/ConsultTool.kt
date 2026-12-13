package app.otto.voice

class ConsultTool(private val consultant: Consultant, private val tools: CarTools, private val log: VoiceLog) {
    private var consultsThisCall = 0
    private var offer: Offer? = null
    private var running = 0

    fun admit(turn: Int, userSaid: String?): ConsultGate {
        val offeredLastTurn = offer?.takeIf { it.turn == turn - 1 }?.ground
        val gate = ConsultGate.of(ConsultContext(userSaid, tools.car(), tools.adapter(), consultsThisCall, running > 0, offeredLastTurn))
        when (gate) {
            is ConsultGate.Eligible -> {
                consultsThisCall++
                running++
                offer = null
            }
            is ConsultGate.OfferInstead -> {
                offer = Offer(turn, gate.ground)
                log.write("consult offered ground=${gate.ground.wire}")
            }
            is ConsultGate.Refused -> log.write("consult refused reason=${gate.reason.wire}")
        }
        return gate
    }

    suspend fun run(call: ModelEvent.ToolCall, why: ConsultWhy): ToolOutcome {
        val car = tools.car()
        val name = checkNotNull(car.name) { "the car left the app between the consult gate and the consult" }
        val facts = ConsultFacts.of(car, tools.adapter(), tools)
        val reply = consultant.consult(ConsultRequest(why, ConsultAsked.of(call.arguments).question, name, ConsultFacts.codes(car), facts))
        log.write("consult ran why=${why.wire} outcome=${ConsultReport.outcome(reply)}")
        return ConsultReport.of(reply)
    }

    fun ended() {
        check(running > 0) { "a consult ended that was never admitted" }
        running--
    }

    private data class Offer(val turn: Int, val ground: ConsultWhy)
}
