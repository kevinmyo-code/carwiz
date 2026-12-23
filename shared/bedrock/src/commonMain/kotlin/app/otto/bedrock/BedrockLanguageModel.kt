package app.otto.bedrock

import app.otto.voice.LanguageModel
import app.otto.voice.LoggedModelCall
import app.otto.voice.ModelEvent
import app.otto.voice.ModelLink
import app.otto.voice.ModelRequest
import app.otto.voice.PromptStart
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject

class BedrockLanguageModel(
    private val link: ModelLink,
    private val keys: BedrockKeys,
    clock: TimeSource,
    log: VoiceLog,
) : LanguageModel {
    private val replies = LoggedModelCall("bedrock_call", ConverseRequest.MODEL, clock, log)
    private val primes = LoggedModelCall("bedrock_prime", ConverseRequest.MODEL, clock, log)

    override suspend fun warmUp() {
        link.preconnect(BedrockRoute.host(keys.region()))
    }

    override suspend fun prime(start: PromptStart) = events(primes) { ConverseRequest.primer(start) }.collect()

    override fun stream(request: ModelRequest): Flow<ModelEvent> = events(replies) { ConverseRequest.body(request) }

    private fun events(call: LoggedModelCall, body: () -> JsonObject): Flow<ModelEvent> = flow {
        val key = keys.current()
        try {
            emitAll(call.events(ConverseReply()) { frames(key, body()) })
        } catch (stopped: CancellationException) {
            throw stopped
        } catch (failed: Exception) {
            throw BedrockAccount.checked(failed)
        }
    }

    private fun frames(key: BedrockKey, body: JsonObject): Flow<ByteArray> = flow {
        val decoder = EventStreamDecoder()
        link.chunks(BedrockRoute.converseStreamUrl(key.region), BedrockRoute.headers(key), body.toString()).collect { bytes ->
            decoder.feed(bytes).forEach { frame -> emit(frame) }
        }
        decoder.end()
    }
}
