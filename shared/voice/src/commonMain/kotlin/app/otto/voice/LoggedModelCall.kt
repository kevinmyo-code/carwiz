package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class LoggedModelCall(private val name: String, private val model: String, private val clock: TimeSource, private val log: VoiceLog) {
    fun events(reply: ModelReplyReader, chunks: () -> Flow<ByteArray>): Flow<ModelEvent> = flow {
        val sent = clock.markNow()
        var firstMs: Long? = null
        var firstTextMs: Long? = null
        var status = "ok"
        try {
            chunks().collect { chunk ->
                if (firstMs == null) firstMs = sent.elapsedNow().inWholeMilliseconds
                reply.take(chunk).forEach { event ->
                    if (firstTextMs == null && event is ModelEvent.Text) firstTextMs = sent.elapsedNow().inWholeMilliseconds
                    emit(event)
                }
            }
            reply.end()
        } catch (stopped: CancellationException) {
            status = "cut"
            throw stopped
        } catch (failed: Exception) {
            status = (failed as? ModelLinkRefused)?.status?.toString() ?: "failed"
            throw failed
        } finally {
            val times = "first_chunk_ms=${firstMs ?: NONE} first_text_ms=${firstTextMs ?: NONE} total_ms=${sent.elapsedNow().inWholeMilliseconds} server_ms=${reply.serverMs ?: NONE}"
            log.write("$name model=$model status=$status $times ${ModelUsage.fields(reply.usage)}")
        }
    }

    private companion object {
        const val NONE = "none"
    }
}
