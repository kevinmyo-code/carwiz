package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlinx.coroutines.Job

class OttoTalk(
    private val job: Job,
    val count: TalkCount,
    val asker: TurnAsker,
    private val onCut: (reason: CutReason, shownChars: Int, spokenChars: Int) -> Unit,
    private val canResume: Boolean = false,
    private val silence: () -> Unit = {},
    private val floor: Int = 0,
    val tellHeard: (chars: Int) -> Unit = {},
) {
    private var pausedAt: TimeMark? = null
    var cut = false
        private set
    val resumable: Boolean get() = canResume && !cut
    val active: Boolean get() = job.isActive
    val paused: Boolean get() = pausedAt != null
    val pausedFor: Duration get() = pausedAt?.elapsedNow() ?: Duration.ZERO
    val spokenChars: Int get() = maxOf(floor, count.spokenChars)

    fun cancel(reason: CutReason) {
        if (job.isActive || paused) onCut(reason, count.shownChars, spokenChars)
        pausedAt = null
        cut = true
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

    fun onEnd(ended: (cause: Throwable?) -> Unit) {
        job.invokeOnCompletion(ended)
    }
}
