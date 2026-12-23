package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlinx.coroutines.Job

class OttoTalk(
    private val job: Job,
    val count: TalkCount,
    val asker: TurnAsker,
    private val onCut: (reason: CutReason, shownChars: Int, spokenChars: Int, heardChars: Int) -> Unit,
    private val canResume: Boolean = false,
    private val silence: () -> Unit = {},
    private val floor: Int = 0,
    val tellHeard: (spokenChars: Int, heardChars: Int) -> Unit = { _, _ -> },
    val answering: () -> ModelMessage.FromUser? = { null },
    private val silentHold: SilentHold? = null,
) {
    private var pausedAt: TimeMark? = null
    var cut = false
        private set
    val resumable: Boolean get() = canResume && !cut
    val active: Boolean get() = job.isActive
    val paused: Boolean get() = pausedAt != null
    val pausedFor: Duration get() = pausedAt?.elapsedNow() ?: Duration.ZERO
    val spokenChars: Int get() = maxOf(floor, count.spokenChars)
    val hasAsked: Boolean get() = '?' in count.takenIn

    fun cancel(reason: CutReason) {
        if (job.isActive || paused) onCut(reason, count.shownChars, spokenChars, count.heardChars)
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

    fun holdSilent(): Boolean = silentHold?.hold() == true

    fun letGo() {
        silentHold?.letGo()
    }

    fun cutAt(reason: CutReason, spokenChars: Int, heardChars: Int) = onCut(reason, count.shownChars, spokenChars, heardChars)

    fun stop() = job.cancel()

    suspend fun join() = job.join()

    fun onEnd(ended: (cause: Throwable?) -> Unit) {
        job.invokeOnCompletion(ended)
    }
}
