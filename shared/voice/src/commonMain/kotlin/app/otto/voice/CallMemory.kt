package app.otto.voice

import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

class CallMemory(private val book: MemoryBook, private val job: DistillJob, scope: CoroutineScope, log: VoiceLog) {
    private val work = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))

    val recall: Memory = MemoryRecall(book, log)

    fun start() {
        work.launch {
            book.load()
            job.run()
        }
    }

    suspend fun kept(call: PastCall) {
        if (book.track(call)) work.launch { job.run() }
    }

    suspend fun deleted(call: Instant): Boolean = book.skipped(call, DistillJob.CALL_DELETED)

    suspend fun deletedAll(): Boolean = book.skippedAll(DistillJob.CALL_DELETED)

    suspend fun wipe(): Boolean {
        work.coroutineContext.job.children.toList().forEach { it.cancelAndJoin() }
        return book.wipe()
    }
}
