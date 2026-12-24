package app.otto.sims

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.Consultant

class MeteredConsultant(private val consultant: Consultant, private val budget: TalkBudget) : Consultant {
    override suspend fun consult(request: ConsultRequest): ConsultReply = try {
        budget.spending(LOOK) { bill -> consultant.consult(request).also { bill.cost = cost(it) } }
    } catch (refused: SpendCapReached) {
        ConsultReply.Failed(refused.message.orEmpty())
    }

    private fun cost(reply: ConsultReply): NanoUsd? = when (reply) {
        is ConsultReply.Answered -> if (reply.reused) NanoUsd.NONE else CHARGED_FOR_A_LOOK
        ConsultReply.DailyCapReached, ConsultReply.StillRunning -> NanoUsd.NONE
        is ConsultReply.Failed -> null
    }

    companion object {
        val HELD_FOR_A_LOOK = NanoUsd.ofUsd(0.12)
        val CHARGED_FOR_A_LOOK = NanoUsd.ofUsd(0.11)
        private val LOOK = PricedRequest("deeper look", HELD_FOR_A_LOOK)
    }
}
