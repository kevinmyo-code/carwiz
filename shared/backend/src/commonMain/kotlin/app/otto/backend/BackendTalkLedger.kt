package app.otto.backend

import app.otto.voice.TalkLedger
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendTalkLedger(private val http: Http, backend: String, private val scope: CoroutineScope, private val log: VoiceLog) : TalkLedger {
    private val url = "${backend.trimEnd('/')}/voice_talk"

    override fun talked(call: String, talk: Duration) {
        val body = buildJsonObject {
            put("call_id", call)
            put("seconds", talk.inWholeSeconds)
        }
        scope.launch { send(body.toString(), talk) }
    }

    private suspend fun send(body: String, talk: Duration) {
        val status = try {
            http.send(HttpRequest(HttpMethod.Post, url, json = body, answer = AnswerUse.StatusOnly)).status
        } catch (stopped: CancellationException) {
            throw stopped
        } catch (unreachable: TransportException) {
            log.write("voice_talk report failed seconds=${talk.inWholeSeconds} why=${unreachable.message}")
            return
        }
        if (status != OK) log.write("voice_talk report refused seconds=${talk.inWholeSeconds} status=$status")
    }

    private companion object {
        const val OK = 200
    }
}
