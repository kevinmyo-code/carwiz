package app.otto.sims

import java.util.PriorityQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.resume
import kotlin.time.AbstractLongTimeSource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(InternalCoroutinesApi::class)
class SimClock : CoroutineDispatcher(), Delay, AutoCloseable {
    private val skipped = AtomicLong()
    private val running = AtomicInteger()
    private val lock = Object()
    private val wakes = PriorityQueue<Wake>(compareBy { it.dueNanos })
    private var closed = false

    val time: TimeSource.WithComparableMarks = object : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
        override fun read(): Long = now()
    }

    init {
        thread(isDaemon = true, name = "sim-clock") { ring() }
    }

    suspend fun settle(within: Duration) {
        withTimeoutOrNull(within) { while (running.get() > 0) delay(SETTLE_POLL) } ?: error("the simulated car's coroutines kept running for $within")
    }

    fun skip(by: Duration) {
        skipped.addAndGet(by.inWholeNanoseconds)
        synchronized(lock) { lock.notifyAll() }
    }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        running.incrementAndGet()
        Dispatchers.Default.dispatch(context) {
            try {
                block.run()
            } finally {
                running.decrementAndGet()
            }
        }
    }

    override fun scheduleResumeAfterDelay(timeMillis: Long, continuation: CancellableContinuation<Unit>) {
        val wake = Wake(now() + timeMillis.milliseconds.inWholeNanoseconds, continuation)
        synchronized(lock) {
            wakes += wake
            lock.notifyAll()
        }
        continuation.invokeOnCancellation { synchronized(lock) { wakes -= wake } }
    }

    override fun close() = synchronized(lock) {
        closed = true
        lock.notifyAll()
    }

    private fun now(): Long = System.nanoTime() + skipped.get()

    private fun ring() {
        while (true) {
            val due = nextDue() ?: return
            due.continuation.resume(Unit)
        }
    }

    private fun nextDue(): Wake? = synchronized(lock) {
        while (!closed) {
            val next = wakes.peek()
            val waitNanos = next?.let { it.dueNanos - now() }
            if (waitNanos != null && waitNanos <= 0) return wakes.poll()
            val waitMillis = waitNanos?.let { maxOf(1, it / NANOS_PER_MILLI) } ?: 0
            lock.wait(waitMillis)
        }
        null
    }

    private class Wake(val dueNanos: Long, val continuation: CancellableContinuation<Unit>)

    private companion object {
        const val NANOS_PER_MILLI = 1_000_000L
        val SETTLE_POLL = 1.milliseconds
    }
}
