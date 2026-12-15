package app.otto.voice

import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

class StoredCallMemory(private val book: MemoryBook, private val job: DistillJob, scope: CoroutineScope, log: VoiceLog) : CallMemory {
    private val work = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))

    override val recall: Memory = MemoryRecall(book, log)

    override fun start() {
        work.launch {
            book.load()
            job.run()
        }
    }

    override suspend fun kept(call: PastCall) {
        if (book.track(call)) work.launch { job.run() }
    }

    override suspend fun deleted(call: Instant): Boolean = book.skipped(call, DistillJob.CALL_DELETED)

    override suspend fun deletedAll(): Boolean = book.skippedAll(DistillJob.CALL_DELETED)

    override suspend fun wipe(): Boolean {
        work.coroutineContext.job.children.toList().forEach { it.cancelAndJoin() }
        return book.wipe()
    }
}
