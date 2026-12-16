package app.otto.backend

class FakeHttp : Http {
    val sent = mutableListOf<HttpRequest>()
    var unreachable = false
    private val answers = ArrayDeque<HttpAnswer>()

    fun answer(status: Int, body: String = "") = answers.addLast(HttpAnswer(status, body))

    fun answerWithUnreadBody(status: Int) = answers.addLast(HttpAnswer.bodyUnread(status, TransportException("the body was cut off", null)))

    override suspend fun send(request: HttpRequest): HttpAnswer {
        sent += request
        if (unreachable) throw TransportException("the connection dropped", null)
        return answers.removeFirst()
    }
}
