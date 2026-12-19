package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal class AppNotices(
    private val answerer: Answerer,
    private val speechOut: SpeechOut,
    now: () -> TimeMark,
    private val resend: () -> Unit,
) {
    private val queue = NoticeQueue(now)
    @Volatile private var queued = false
    private var waiting: Job? = null

    fun quiet() {
        if (queued) resend()
    }

    fun allowed() = changing { queue.allowed() }

    fun toolsBack() = changing { queue.toolsBack() }

    fun alerted(raised: RaisedAlert, promised: Boolean) = changing { queue.alerted(raised, promised) }

    fun unsaid(taken: TakenAlerts, failed: Boolean) = changing { queue.unsaid(taken, failed) }

    fun ended() = changing { queue.ended() }

    fun due(scope: CoroutineScope, userBusy: Boolean, talk: OttoTalk?): DueNotice? {
        changing { queue.keepOnlyDue(answerer::answers) }
        if (!queued || userBusy) return null
        if (talk?.active == true || speechOut.playing) {
            waitFor(scope, talk)
            return null
        }
        return queue.take().also { queued = !queue.isEmpty }
    }

    private fun changing(change: () -> Unit) {
        change()
        queued = !queue.isEmpty
    }

    private fun waitFor(scope: CoroutineScope, talk: OttoTalk?) {
        if (waiting?.isActive == true) return
        waiting = scope.launch {
            talk?.join()
            speechOut.finishPlaying()
            withTimeoutOrNull(PLAYING_AT_MOST) { while (speechOut.playing) delay(PLAYING_CHECK_EVERY) }
            quiet()
        }
    }

    private companion object {
        val PLAYING_CHECK_EVERY = 50.milliseconds
        val PLAYING_AT_MOST = 2.seconds
    }
}
