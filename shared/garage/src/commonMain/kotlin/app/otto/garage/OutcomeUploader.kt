package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LivePid
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class OutcomeUploader(
    private val garage: SavedGarage,
    private val server: OutcomeUploads,
    private val readings: CaseReadings,
    private val allowed: StateFlow<Boolean>,
    private val log: DebugLog,
    private val newId: () -> String = ::randomOutcomeId,
    private val firstWait: Duration = FIRST_WAIT,
    private val longestWait: Duration = LONGEST_WAIT,
) {
    private enum class Step { Sent, Retry }

    private val sending = Mutex()

    suspend fun run() {
        garage.load()
        allowed.collectLatest { on -> keepSending(uploading = on) }
    }

    suspend fun <T> held(work: suspend () -> T): T = sending.withLock { work() }

    suspend fun withholdUnsent(): Boolean = try {
        garage.update { it.withholdOutcomes() }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "unsent diagnosis outcomes not withheld: ${e::class.simpleName}")
        false
    }

    private suspend fun keepSending(uploading: Boolean) {
        var wait = firstWait
        while (true) {
            garage.garage.first { it != null && (it.undecidedOutcomes() || (uploading && it.dueOutcomes().isNotEmpty())) }
            when (sending.withLock { sendNext(uploading, wait) }) {
                Step.Sent -> wait = firstWait
                Step.Retry -> {
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(longestWait)
                }
            }
        }
    }

    private suspend fun sendNext(uploading: Boolean, wait: Duration): Step {
        if (garage.garage.value?.undecidedOutcomes() == true) decide(uploading)
        if (!uploading) return Step.Sent
        val outcome = garage.garage.value?.dueOutcomes()?.firstOrNull() ?: return Step.Sent
        return when (val sent = server.upload(outcome)) {
            OutcomeSent.Stored -> marked(outcome, OutcomeCopy.Sent(outcome.id))
            is OutcomeSent.Refused -> {
                log.write(LogTopic.Garage, "diagnosis outcome upload refused, not sent again: ${sent.why}")
                marked(outcome, OutcomeCopy.Withheld)
            }
            is OutcomeSent.Failed -> {
                log.write(LogTopic.Garage, "diagnosis outcome upload failed, retry in $wait: ${sent.why}")
                Step.Retry
            }
        }
    }

    private suspend fun decide(uploading: Boolean) {
        val windows = if (uploading) garage.garage.value?.undecidedWindows().orEmpty() else emptySet()
        val found = windows.associateWith { newestReadings(it) }
        garage.update { it.decideOutcomes(send = uploading, found, newId) }
    }

    private suspend fun newestReadings(window: DriveWindow): Map<LivePid, ReadingSummary>? = try {
        readings.ofNewestDrive(window)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "drives not read for a diagnosis outcome, sent without them: ${e::class.simpleName}")
        null
    }

    private suspend fun marked(outcome: DiagnosisOutcome, copy: OutcomeCopy): Step {
        garage.update { it.outcomeCopied(outcome, copy) }
        return Step.Sent
    }

    companion object {
        val FIRST_WAIT = 15.seconds
        val LONGEST_WAIT = 30.minutes
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun randomOutcomeId(): String = Uuid.random().toString()
