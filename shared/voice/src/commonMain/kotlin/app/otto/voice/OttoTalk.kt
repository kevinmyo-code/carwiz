package app.otto.voice

import kotlinx.coroutines.Job

class OttoTalk(
    private val job: Job,
    private val count: TalkCount,
    private val onCut: (reason: CutReason, shownChars: Int, spokenChars: Int) -> Unit,
) {
    val active: Boolean get() = job.isActive

    fun cancel(reason: CutReason) {
        if (job.isActive) onCut(reason, count.shownChars, count.spokenChars)
        job.cancel()
    }
}
