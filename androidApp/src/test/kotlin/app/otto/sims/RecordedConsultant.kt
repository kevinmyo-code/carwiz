package app.otto.sims

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.Consultant
import kotlin.time.TimeSource

class RecordedConsultant(private val consultant: Consultant) : Consultant {
    private val consults = mutableListOf<SimConsulted>()

    val running: Boolean get() = consults().any { it.reply == null }

    fun consults(): List<SimConsulted> = synchronized(this) { consults.toList() }

    override suspend fun consult(request: ConsultRequest): ConsultReply {
        val at = synchronized(this) { consults.size.also { consults += SimConsulted(request, null) } }
        val started = TimeSource.Monotonic.markNow()
        var reply: ConsultReply = ConsultReply.Failed("the look was cut off before an answer came back")
        try {
            reply = consultant.consult(request)
            return reply
        } finally {
            synchronized(this) { consults[at] = SimConsulted(request, reply, started.elapsedNow().inWholeMilliseconds) }
        }
    }
}
