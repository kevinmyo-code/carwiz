package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.time.TimeMark
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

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

    fun carMoved() = changing { queue.carMoved() }

    fun toolsBack() = changing { queue.toolsBack() }

    fun alerted(raised: RaisedAlert, promised: Boolean) = changing { queue.alerted(raised, promised) }

    fun unsaid(taken: TakenAlerts, failed: Boolean) = changing { queue.unsaid(taken, failed) }

    fun ended(unhandled: List<TurnEvent.Queued>) {
        unhandled.forEach { event ->
            when (event) {
                is TurnEvent.Alerted -> alerted(event.raised, event.promised)
                is TurnEvent.Unsaid -> unsaid(event.taken, event.failed)
                else -> Unit
            }
        }
        changing { queue.ended() }
    }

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
            speechOut.finishSaying(talk)
            quiet()
        }
    }
}
