package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class LogUploader(
    private val pending: PendingLog,
    private val server: LogUploads,
    private val allowed: StateFlow<Boolean>,
    private val appShown: Flow<Boolean>,
    private val log: DebugLog,
    private val crashes: CrashKeeper,
    private val newId: () -> String = ::randomBatchId,
    private val cadence: LogCadence = LogCadence(),
) {
    private enum class Step { Sent, Retry }

    private val sending = Mutex()
    private var unsent: LogBatch? = null
    private var crashId: String? = null

    fun start(scope: CoroutineScope): Job {
        pending.collect(allowed.value)
        return scope.launch { run() }
    }

    private suspend fun run() {
        allowed.collectLatest { on ->
            pending.collect(on)
            if (on) sendCrashThenKeepSending() else sending.withLock { forgetUnsent() }
        }
    }

    suspend fun crashed(crash: Throwable) = crashes.keep(newId(), crash)

    suspend fun deleteAll(): LogDelete = sending.withLock {
        forgetUnsent()
        server.deleteAll()
    }

    suspend fun <T> droppingUnsent(work: suspend () -> T): T = sending.withLock {
        forgetUnsent()
        try {
            work()
        } finally {
            pending.clear()
        }
    }

    private suspend fun forgetUnsent() {
        unsent = null
        crashId = null
        pending.clear()
        forgetCrash()
    }

    private suspend fun forgetCrash() {
        attempt("saved crash not cleared") { crashes.forget() }
    }

    private suspend fun <T> attempt(failure: String, work: suspend () -> T): T? = try {
        work()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "$failure: ${e::class.simpleName}")
        null
    }

    private suspend fun sendCrashThenKeepSending() {
        val crash = sending.withLock { attempt("saved crash not read") { crashes.saved() }?.takeIf { unsent == null }?.also { unsent = it; crashId = it.id } }
        if (crash != null) sendUntilAnswered()
        keepSending()
    }

    private suspend fun keepSending() {
        while (true) {
            delay(cadence.soonest)
            withTimeoutOrNull(cadence.latest - cadence.soonest) { appShown.first { !it } }
            sendUntilAnswered()
        }
    }

    private suspend fun sendUntilAnswered() {
        var wait = cadence.firstRetry
        while (sending.withLock { sendNext(wait) } == Step.Retry) {
            delay(wait)
            wait = (wait * 2).coerceAtMost(cadence.longestRetry)
        }
    }

    private suspend fun sendNext(wait: Duration): Step {
        val batch = unsent ?: pending.take(newId())?.also { unsent = it } ?: return Step.Sent
        when (val sent = server.upload(batch)) {
            LogSent.Stored -> answered(batch)
            is LogSent.Refused -> {
                answered(batch)
                log.write(LogTopic.Garage, "diagnostic log upload refused, not sent again: ${sent.why}")
            }
            is LogSent.Failed -> {
                log.write(LogTopic.Garage, "diagnostic log upload failed, retry in $wait: ${sent.why}")
                return Step.Retry
            }
        }
        return Step.Sent
    }

    private suspend fun answered(batch: LogBatch) {
        unsent = null
        if (batch.id == crashId) {
            crashId = null
            forgetCrash()
        }
    }
}

data class LogCadence(
    val soonest: Duration = 10.minutes,
    val latest: Duration = 30.minutes,
    val firstRetry: Duration = 15.seconds,
    val longestRetry: Duration = 30.minutes,
)

@OptIn(ExperimentalUuidApi::class)
private fun randomBatchId(): String = Uuid.random().toString()
