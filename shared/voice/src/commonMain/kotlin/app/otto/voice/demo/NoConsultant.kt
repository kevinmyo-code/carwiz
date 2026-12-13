package app.otto.voice.demo

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.Consultant

object NoConsultant : Consultant {
    override suspend fun consult(request: ConsultRequest): ConsultReply = ConsultReply.Failed("this build has no Otto backend, so it cannot take a deeper look")
}
