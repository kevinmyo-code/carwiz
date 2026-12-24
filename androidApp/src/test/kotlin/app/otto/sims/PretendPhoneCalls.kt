package app.otto.sims

import app.otto.backend.BackendRefused
import app.otto.backend.Http
import app.otto.backend.HttpAnswer
import app.otto.backend.HttpRequest

class PretendPhoneCalls(private val backend: Http) : Http {
    @Volatile
    var refusal: BackendRefused? = null
        private set

    override suspend fun send(request: HttpRequest): HttpAnswer = when (val asked = request.url.substringAfterLast('/')) {
        "voice_tokens" -> keys(request)
        "consults" -> backend.send(request)
        else -> error("a pretend phone never calls /$asked")
    }

    fun refuse(why: String): BackendRefused = BackendRefused(why).also { refusal = it }

    private suspend fun keys(request: HttpRequest): HttpAnswer {
        refusal?.let { throw it }
        val answer = backend.send(request)
        if (answer.status in MINTED) return answer
        val why = WHY.find(answer.body)?.groupValues?.get(1) ?: "it gave no reason"
        throw refuse("the backend refused voice keys: $why (${answer.status})")
    }

    private companion object {
        val MINTED = setOf(200, 201)
        val WHY = Regex(""""why"\s*:\s*"([a-z_]{1,40})"""")
    }
}
