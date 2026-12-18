package app.otto.bedrock

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class BedrockLanguageModel(
    private val converse: ConverseStream,
    private val keys: BedrockKeys,
    private val clock: TimeSource,
    private val log: VoiceLog,
) : LanguageModel {
    override suspend fun warmUp() {
        converse.preconnect(BedrockRoute.host(keys.current().region))
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        val key = keys.current()
        val frames = EventStreamDecoder()
        val reply = ConverseReply()
        val sent = clock.markNow()
        var firstMs: Long? = null
        var status = "ok"
        try {
            converse.chunks(BedrockRoute.converseStreamUrl(key.region), BedrockRoute.headers(key), ConverseRequest.body(request).toString()).collect { chunk ->
                frames.feed(chunk).forEach { message ->
                    if (firstMs == null) firstMs = sent.elapsedNow().inWholeMilliseconds
                    reply.take(message).forEach { emit(it) }
                }
            }
            frames.end()
            reply.end()
        } catch (stopped: CancellationException) {
            status = "cut"
            throw stopped
        } catch (failed: Exception) {
            status = (failed as? ConverseRefused)?.status?.toString() ?: "failed"
            throw BedrockAccount.checked(failed)
        } finally {
            log.write("bedrock_call model=${ConverseRequest.MODEL} status=$status first_chunk_ms=${firstMs ?: "none"} total_ms=${sent.elapsedNow().inWholeMilliseconds} ${ConverseUsage.fields(reply.usage)}")
        }
    }
}
