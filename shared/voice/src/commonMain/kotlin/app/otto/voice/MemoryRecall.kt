package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull

class MemoryRecall(private val book: MemoryBook, private val log: VoiceLog, private val wait: Duration = WAIT) : Memory {
    override suspend fun recall(): Recall = withTimeoutOrNull(wait) { book.recall() } ?: Recall.Unreadable.also {
        log.write("memory not read within $wait")
    }

    companion object {
        val WAIT = 1.seconds
    }
}
