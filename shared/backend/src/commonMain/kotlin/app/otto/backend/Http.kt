package app.otto.backend

fun interface Http {
    suspend fun send(request: HttpRequest): HttpAnswer
}
