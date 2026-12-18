package app.otto.bedrock

import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import app.otto.voice.SseEvents
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class BedrockLanguageModel(
    private val chat: ChatStream,
    private val keys: BedrockKeys,
    private val clock: TimeSource,
    private val log: VoiceLog,
) : LanguageModel {
    override suspend fun warmUp() {
        chat.preconnect(BedrockRoute.host(keys.current().region))
    }

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        val key = keys.current()
        val reply = ChatReply()
        val sent = clock.markNow()
        var firstMs: Long? = null
        var status = "ok"
        try {
            chat.lines(BedrockRoute.chatUrl(key.region), BedrockRoute.headers(key), ChatRequest.body(request).toString()).collect { line ->
                val chunk = SseEvents.event(line) ?: return@collect
                if (firstMs == null) firstMs = sent.elapsedNow().inWholeMilliseconds
                reply.take(chunk).forEach { emit(it) }
            }
            reply.end().forEach { emit(it) }
        } catch (stopped: CancellationException) {
            status = "cut"
            throw stopped
        } catch (failed: Exception) {
            status = (failed as? ChatRefused)?.status?.toString() ?: "failed"
            throw failed
        } finally {
            log.write("bedrock_call model=${ChatRequest.MODEL} status=$status first_chunk_ms=${firstMs ?: "none"} total_ms=${sent.elapsedNow().inWholeMilliseconds} ${ChatUsage.fields(reply.usage)}")
        }
    }
}
