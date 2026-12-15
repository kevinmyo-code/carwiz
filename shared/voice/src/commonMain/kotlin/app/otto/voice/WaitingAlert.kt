package app.otto.voice

import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark

internal data class WaitingAlert(val alert: CarAlert, val owed: AlertNotice?, val at: TimeMark, val failures: Int) {
    fun report(why: AlertUnsaid) {
        owed?.repost(why)
    }

    fun told(): CarAlert = if (alert is CarAlert.HotEngine && at.elapsedNow() > READING_CURRENT_FOR) alert.copy(earlier = true) else alert

    private companion object {
        val READING_CURRENT_FOR = 1.minutes
    }
}
