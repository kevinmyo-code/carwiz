package app.otto.backend

import kotlin.time.Duration
import kotlinx.coroutines.delay

class FakeHttp : Http {
    val sent = mutableListOf<HttpRequest>()
    var unreachable = false
    var takes = Duration.ZERO
    private val answers = ArrayDeque<HttpAnswer>()

    fun answer(status: Int, body: String = "") = answers.addLast(HttpAnswer(status, body))

    override suspend fun send(request: HttpRequest): HttpAnswer {
        sent += request
        delay(takes)
        if (unreachable) throw TransportException("the connection dropped", null)
        return answers.removeFirst()
    }
}
