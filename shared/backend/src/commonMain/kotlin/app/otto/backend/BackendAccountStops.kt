package app.otto.backend

import app.otto.voice.AccountStop
import app.otto.voice.AccountWatch
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendAccountStops(private val http: Http, backend: String, private val scope: CoroutineScope, private val log: VoiceLog) : AccountWatch {
    private val url = "${backend.trimEnd('/')}/account_stops"

    override fun stopped(stop: AccountStop) {
        if (stop == AccountStop.AppUnconfirmed) return
        scope.launch { send(stop) }
    }

    private suspend fun send(stop: AccountStop) {
        val body = buildJsonObject {
            put("service", stop.service)
            put("reason", stop.reason)
        }
        val status = try {
            http.send(HttpRequest(HttpMethod.Post, url, json = body.toString(), answer = AnswerUse.StatusOnly)).status
        } catch (stopped: CancellationException) {
            throw stopped
        } catch (unreachable: TransportException) {
            log.write("account_stop report failed account=${stop.service} reason=${stop.reason} why=${unreachable.message}")
            return
        }
        if (status != NO_CONTENT) log.write("account_stop report refused account=${stop.service} reason=${stop.reason} status=$status")
    }

    private companion object {
        const val NO_CONTENT = 204
    }
}
