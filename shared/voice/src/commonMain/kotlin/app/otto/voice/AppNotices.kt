package app.otto.voice

import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class AppNotices(
    private val answerer: Answerer,
    private val speechOut: SpeechOut,
    private val resend: (TurnEvent.Noticed) -> Unit,
) {
    @Volatile private var pending: TurnEvent.Noticed? = null
    private var waiting: Job? = null

    fun quiet() {
        pending?.let(resend)
    }

    fun due(scope: CoroutineScope, event: TurnEvent.Noticed, userBusy: Boolean, talk: OttoTalk?): Boolean {
        if (!answerer.answers(event.turn)) {
            pending = null
            return false
        }
        pending = event
        if (userBusy) return false
        if (talk?.active == true || speechOut.playing) {
            waitFor(scope, talk)
            return false
        }
        pending = null
        return true
    }

    private fun waitFor(scope: CoroutineScope, talk: OttoTalk?) {
        if (waiting?.isActive == true) return
        waiting = scope.launch {
            talk?.join()
            speechOut.finishPlaying()
            quiet()
        }
    }
}
