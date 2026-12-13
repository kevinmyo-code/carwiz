package app.otto.voice

fun interface Consultant {
    suspend fun consult(request: ConsultRequest): ConsultReply
}
