package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StoredCallMemory(
    private val book: MemoryBook,
    private val job: DistillJob,
    private val cars: KnownCars,
    private val remembers: StateFlow<Boolean>,
    scope: CoroutineScope,
    log: VoiceLog,
) : CallMemory {
    private val work = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))
    private val distils = CoroutineScope(work.coroutineContext + SupervisorJob(work.coroutineContext.job))
    private val switching = Mutex()
    private val stored = MemoryRecall(book, log)

    override val recall: Memory = Memory { if (remembers.value) stored.recall() else Recall.Off }

    override val shelf: Flow<MemoryShelf> = book.shown

    override fun start() {
        work.launch {
            book.load()
            remembers.collect { on -> if (on) distil() else stopRemembering() }
        }
    }

    override suspend fun kept(call: PastCall) {
        val tracked = switching.withLock { remembers.value && book.track(call) }
        if (tracked) distil()
    }

    override suspend fun deleted(call: Instant): Boolean = book.forgetCall(call)

    override suspend fun deletedAll(): Boolean = book.forgetAllCalls()

    override suspend fun forgetCar(car: CarId): Boolean = book.forgetCar(car)

    override suspend fun learn(text: String, car: CarId?): HandMemory = book.learn(text, car, cars::has)

    override suspend fun answer(answer: ProfileAnswer): HandMemory = book.answer(answer)

    override suspend fun forget(item: MemoryItem): Forgetting = book.forget(item)

    override suspend fun restore(item: Forgotten): Boolean = book.restore(item, cars::has)

    override suspend fun forgetEverything(): Boolean = book.forgetEverything()

    override suspend fun wipe(): Boolean {
        stopDistils()
        return book.wipe()
    }

    private fun distil() {
        distils.launch { job.run() }
    }

    private suspend fun stopRemembering() {
        switching.withLock {
            stopDistils()
            book.skippedPending(MemoryStore.SWITCHED_OFF)
        }
    }

    private suspend fun stopDistils() {
        distils.coroutineContext.job.children.toList().forEach { it.cancelAndJoin() }
    }

    companion object {
        const val ON_FOR_A_NEW_INSTALL = true
    }
}
