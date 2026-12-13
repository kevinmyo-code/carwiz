package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlinx.coroutines.Job

class OttoTalk(
    private val job: Job,
    val count: TalkCount,
    private val onCut: (reason: CutReason, shownChars: Int, spokenChars: Int) -> Unit,
    val resumable: Boolean = false,
    private val silence: () -> Unit = {},
) {
    private var pausedAt: TimeMark? = null
    val active: Boolean get() = job.isActive
    val paused: Boolean get() = pausedAt != null
    val pausedFor: Duration get() = pausedAt?.elapsedNow() ?: Duration.ZERO

    fun cancel(reason: CutReason) {
        if (job.isActive || paused) onCut(reason, count.shownChars, count.spokenChars)
        pausedAt = null
        job.cancel()
    }

    fun pause(at: TimeMark) {
        count.freeze()
        silence()
        pausedAt = at
    }

    fun handOver() {
        pausedAt = null
    }

    fun cutAt(reason: CutReason, spokenChars: Int) = onCut(reason, count.shownChars, spokenChars)

    fun stop() = job.cancel()

    suspend fun join() = job.join()
}
