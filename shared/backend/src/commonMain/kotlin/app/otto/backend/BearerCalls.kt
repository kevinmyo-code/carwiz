package app.otto.backend

import kotlin.coroutines.cancellation.CancellationException

class BearerCalls(private val http: Http, private val token: InstallToken) : Http {
    override suspend fun send(request: HttpRequest): HttpAnswer {
        val sent = tokenStep { token.value() }
        val answer = http.send(request.copy(headers = request.headers + BearerHeader.header(sent)))
        if (answer.status == BearerHeader.REFUSED && answer.body.isBlank()) tokenStep { token.forgetRefused(sent) }
        return answer
    }

    private suspend fun <T> tokenStep(step: suspend () -> T): T = try {
        step()
    } catch (e: CancellationException) {
        throw e
    } catch (e: TransportException) {
        throw e
    } catch (e: Exception) {
        throw BackendRefused("the install token could not be read or saved", e)
    }
}
