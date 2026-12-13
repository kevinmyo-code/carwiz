package app.otto.voice

class ConsultTool(private val consultant: Consultant, private val tools: CarTools, private val log: VoiceLog) {
    private var consultsThisCall = 0

    fun admit(call: ModelEvent.ToolCall): ConsultGate {
        val gate = ConsultGate.of(ConsultContext(ConsultAsked.of(call.arguments), tools.car(), tools.adapter(), consultsThisCall))
        when (gate) {
            is ConsultGate.Eligible -> consultsThisCall++
            is ConsultGate.Refused -> log.write("consult refused reason=${gate.reason.wire}")
        }
        return gate
    }

    suspend fun run(call: ModelEvent.ToolCall, why: ConsultWhy): String {
        val car = tools.car()
        val name = checkNotNull(car.name) { "the car left the app between the consult gate and the consult" }
        val facts = ConsultFacts.of(car, tools.adapter(), tools)
        val reply = consultant.consult(ConsultRequest(why, ConsultAsked.of(call.arguments).question, name, ConsultFacts.codes(car), facts))
        log.write("consult ran why=${why.wire} outcome=${ConsultReport.outcome(reply)}")
        return ConsultReport.of(reply)
    }
}
