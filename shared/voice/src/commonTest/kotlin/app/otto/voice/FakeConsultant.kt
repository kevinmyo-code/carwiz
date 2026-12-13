package app.otto.voice

import kotlinx.coroutines.delay

class FakeConsultant(private val reply: ConsultReply = ConsultReply.Answered("It is most likely the cylinder 1 injector.", reused = false), private val takesMs: Long = 10_600) : Consultant {
    val asked = mutableListOf<ConsultRequest>()

    override suspend fun consult(request: ConsultRequest): ConsultReply {
        asked += request
        delay(takesMs)
        return reply
    }
}

val unusedConsultant = Consultant { error("this test runs no consult") }
