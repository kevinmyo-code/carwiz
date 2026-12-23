package app.otto.anthropic

import app.otto.voice.BodyPacking
import app.otto.voice.LanguageModel
import app.otto.voice.LoggedModelCall
import app.otto.voice.ModelAway
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelLink
import app.otto.voice.ModelRequest
import app.otto.voice.PromptStart
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject

class AnthropicLanguageModel(
    private val link: ModelLink,
    private val tokens: AnthropicTokens,
    clock: TimeSource,
    log: VoiceLog,
) : LanguageModel {
    private val replies = LoggedModelCall("anthropic_call", MessagesRequest.MODEL, clock, log)
    private val primes = LoggedModelCall("anthropic_prime", MessagesRequest.MODEL, clock, log)

    override suspend fun warmUp() {
        token()
        withTimeoutOrNull(ModelAway.PATIENCE) { reachHost() } ?: throw ModelAway.slow()
    }

    override suspend fun prime(start: PromptStart) = events(primes) { MessagesRequest.primer(start) }.collect()

    override fun stream(request: ModelRequest): Flow<ModelEvent> = events(replies) { MessagesRequest.body(request) }

    private suspend fun reachHost() {
        try {
            link.preconnect(AnthropicRoute.HOST)
        } catch (stopped: CancellationException) {
            throw stopped
        } catch (failed: Exception) {
            currentCoroutineContext().ensureActive()
            throw AnthropicAway.because(failed)
        }
    }

    private suspend fun token(): String = tokens.current() ?: throw AnthropicAway.noToken()

    private fun events(call: LoggedModelCall, body: () -> JsonObject): Flow<ModelEvent> = flow {
        val token = token()
        var began = false
        try {
            call.events(MessagesReply()) { wholeEvents(token, body()) }.collect { event ->
                if (!began && event == REFUSED) throw AnthropicFailed("the model refused with no words said", why = "refusal")
                began = true
                emit(event)
            }
        } catch (stopped: CancellationException) {
            throw stopped
        } catch (failed: Exception) {
            throw if (began) failed else AnthropicAway.because(failed)
        }
    }

    private fun wholeEvents(token: String, body: JsonObject): Flow<ByteArray> = flow {
        val events = ServerSentEvents()
        link.chunks(AnthropicRoute.MESSAGES_URL, AnthropicRoute.headers(token), body.toString(), BodyPacking.Gzip).collect { bytes ->
            events.feed(bytes).forEach { event -> emit(event) }
        }
    }

    private companion object {
        val REFUSED = ModelEvent.Finished(ModelFinish.Blocked)
    }
}
