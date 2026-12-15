package app.otto.voice

import kotlin.time.TimeMark

internal data class WaitingAlert(val alert: CarAlert, val owed: List<RaisedAlert>, val at: TimeMark, val failures: Int) {
    fun report(why: AlertUnsaid) = owed.forEach { it.unsaid(why) }
}
