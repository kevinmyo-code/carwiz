package app.otto.sims

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.Consultant
import kotlinx.coroutines.delay

class SimConsultant(private val consult: SimConsult?) : Consultant {
    override suspend fun consult(request: ConsultRequest): ConsultReply {
        val scripted = consult ?: return ConsultReply.Failed("the scenario scripts no consultant")
        delay(scripted.takesMillis)
        return ConsultReply.Answered(scripted.answer, reused = false)
    }
}
