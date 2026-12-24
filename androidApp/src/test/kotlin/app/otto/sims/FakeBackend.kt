package app.otto.sims

import app.otto.backend.Http
import app.otto.backend.HttpAnswer
import app.otto.backend.HttpMethod
import app.otto.backend.HttpRequest
import java.util.concurrent.CopyOnWriteArrayList

class FakeBackend : Http {
    val sent = CopyOnWriteArrayList<HttpRequest>()
    val answers = mutableMapOf(
        "POST /voice_tokens" to HttpAnswer(201, KEYS),
        "POST /consults" to HttpAnswer(201, """{"answer":"The coil on cylinder 2.","reused":false}"""),
        "DELETE /install" to HttpAnswer(204, ""),
    )

    override suspend fun send(request: HttpRequest): HttpAnswer {
        sent += request
        val asked = named(request)
        if (asked == REGISTER && asked !in answers) return HttpAnswer(201, """{"install_id":1,"token":"install-token-${count(REGISTER)}"}""")
        return answers[asked] ?: HttpAnswer(404, "")
    }

    fun asked(): Set<String> = sent.map(::named).toSet()

    fun count(asked: String): Int = sent.count { named(it) == asked }

    fun tokensOf(asked: String): List<String?> = sent.filter { named(it) == asked }.map { it.headers["Authorization"]?.removePrefix("Bearer ") }

    private fun named(request: HttpRequest) = "${request.method.name.uppercase()} /${request.url.substringAfterLast('/')}"

    companion object {
        const val REGISTER = "POST /installs"
        const val ANTHROPIC_TOKEN = "anthropic-token-1"
        const val OFFER = """"app_check":{"challenge":"c","nonce":"n"}"""
        const val KEYS =
            """{"expires_in":600,"cartesia":{"token":"cartesia-token-1"},"bedrock":{"key":"bedrock-key-1","region":"us-east-1"},"anthropic":{"token":"$ANTHROPIC_TOKEN"},$OFFER}"""
        const val KEYS_WITHOUT_ANTHROPIC = """{"expires_in":600,"cartesia":{"token":"cartesia-token-1"}}"""
    }
}
