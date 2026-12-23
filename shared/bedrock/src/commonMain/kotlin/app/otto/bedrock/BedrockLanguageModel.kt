package app.otto.bedrock

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelRequest
import app.otto.voice.PromptStart
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject

class BedrockLanguageModel(
    private val link: ModelLink,
    private val keys: BedrockKeys,
    private val clock: TimeSource,
    private val log: VoiceLog,
) : LanguageModel {
    override suspend fun warmUp() {
        link.preconnect(BedrockRoute.host(keys.region()))
    }

    override suspend fun prime(start: PromptStart) = events(PRIME) { ConverseRequest.primer(start) }.collect()

    override fun stream(request: ModelRequest): Flow<ModelEvent> = events(REPLY) { ConverseRequest.body(request) }

    private fun events(purpose: String, body: () -> JsonObject): Flow<ModelEvent> = flow {
        val key = keys.current()
        val frames = EventStreamDecoder()
        val reply = ConverseReply()
        val sent = clock.markNow()
        var firstMs: Long? = null
        var firstTextMs: Long? = null
        var status = "ok"
        try {
            link.chunks(BedrockRoute.converseStreamUrl(key.region), BedrockRoute.headers(key), body().toString()).collect { chunk ->
                frames.feed(chunk).forEach { message ->
                    if (firstMs == null) firstMs = sent.elapsedNow().inWholeMilliseconds
                    reply.take(message).forEach { event ->
                        if (firstTextMs == null && event is ModelEvent.Text) firstTextMs = sent.elapsedNow().inWholeMilliseconds
                        emit(event)
                    }
                }
            }
            frames.end()
            reply.end()
        } catch (stopped: CancellationException) {
            status = "cut"
            throw stopped
        } catch (failed: Exception) {
            status = (failed as? ModelLinkRefused)?.status?.toString() ?: "failed"
            throw BedrockAccount.checked(failed)
        } finally {
            val times = "first_chunk_ms=${firstMs ?: NONE} first_text_ms=${firstTextMs ?: NONE} total_ms=${sent.elapsedNow().inWholeMilliseconds} server_ms=${reply.serverMs ?: NONE}"
            log.write("$purpose model=${ConverseRequest.MODEL} status=$status $times ${ConverseUsage.fields(reply.usage)}")
        }
    }

    private companion object {
        const val REPLY = "bedrock_call"
        const val PRIME = "bedrock_prime"
        const val NONE = "none"
    }
}
