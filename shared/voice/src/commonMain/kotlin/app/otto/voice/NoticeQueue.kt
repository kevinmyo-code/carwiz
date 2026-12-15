package app.otto.voice

import kotlin.time.TimeMark

internal class NoticeQueue(private val now: () -> TimeMark) {
    private var bluetooth = false
    private val alerts = mutableMapOf<AlertSlot, Waiting>()
    private var taken: Taken? = null

    val isEmpty: Boolean get() = !bluetooth && alerts.isEmpty()

    fun allowed() {
        bluetooth = true
    }

    fun alerted(raised: RaisedAlert, promised: Boolean) {
        put(Waiting(raised.alert, listOfNotNull(raised.takeIf { promised }), now(), failures = 0), isNewer = true)
    }

    fun unsaid(turn: ModelMessage.AppNoticed.Drive, failed: Boolean) {
        val back = taken?.takeIf { it.turn == turn } ?: return
        taken = null
        back.waiting.forEach { waiting ->
            val again = if (failed) waiting.copy(failures = waiting.failures + 1) else waiting
            if (again.failures >= TRIES) again.report(AlertUnsaid.Failed) else put(again, isNewer = false)
        }
    }

    fun keepOnlyDue(answers: (ModelMessage.AppNoticed) -> Boolean) {
        val stale = alerts.filter { (slot, waiting) -> slot.kind.staleAfter?.let { waiting.at.elapsedNow() > it } ?: false }
        stale.forEach { (slot, waiting) ->
            alerts.remove(slot)
            waiting.report(AlertUnsaid.Stale)
        }
        if (bluetooth && !answers(ModelMessage.AppNoticed.BluetoothAllowed)) bluetooth = false
    }

    fun take(): ModelMessage.AppNoticed? {
        if (alerts.isNotEmpty()) {
            val waiting = alerts.entries.sortedBy { it.key }.map { it.value }
            alerts.clear()
            return ModelMessage.AppNoticed.Drive(waiting.map { it.alert }).also { taken = Taken(it, waiting) }
        }
        if (!bluetooth) return null
        bluetooth = false
        return ModelMessage.AppNoticed.BluetoothAllowed
    }

    fun ended() {
        alerts.values.forEach { it.report(AlertUnsaid.CallEnded) }
        alerts.clear()
        bluetooth = false
    }

    private fun put(incoming: Waiting, isNewer: Boolean) {
        val slot = incoming.alert.slot
        val there = alerts[slot]
        alerts[slot] = when {
            there == null -> incoming
            isNewer -> joined(older = there, newer = incoming)
            else -> joined(older = incoming, newer = there)
        }
    }

    private fun joined(older: Waiting, newer: Waiting): Waiting {
        if (older.alert !is CarAlert.NewCodes || newer.alert !is CarAlert.NewCodes) return newer
        val renewed = newer.alert.codes.map { it.code.code }.toSet()
        val codes = CarAlert.NewCodes(older.alert.codes.filterNot { it.code.code in renewed } + newer.alert.codes)
        return newer.copy(alert = codes, owed = older.owed + newer.owed)
    }

    private data class Waiting(val alert: CarAlert, val owed: List<RaisedAlert>, val at: TimeMark, val failures: Int) {
        fun report(why: AlertUnsaid) = owed.forEach { it.unsaid(why) }
    }

    private class Taken(val turn: ModelMessage.AppNoticed.Drive, val waiting: List<Waiting>)

    private companion object {
        const val TRIES = 2
    }
}
