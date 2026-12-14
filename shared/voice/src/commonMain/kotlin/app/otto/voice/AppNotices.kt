package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal class AppNotices(
    private val answerer: Answerer,
    private val speechOut: SpeechOut,
    private val resend: (TurnEvent.Noticed) -> Unit,
) {
    @Volatile private var pending: TurnEvent.Noticed? = null
    private var waiting: Job? = null

    fun quiet() {
        pending?.let { resend(it.copy(again = true)) }
    }

    fun due(scope: CoroutineScope, event: TurnEvent.Noticed, userBusy: Boolean, talk: OttoTalk?): Boolean {
        if (event.again && pending == null) return false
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
            withTimeoutOrNull(PLAYING_AT_MOST) { while (speechOut.playing) delay(PLAYING_CHECK_EVERY) }
            quiet()
        }
    }

    private companion object {
        val PLAYING_CHECK_EVERY = 50.milliseconds
        val PLAYING_AT_MOST = 2.seconds
    }
}
