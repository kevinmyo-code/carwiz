package app.otto.voice

import kotlin.time.TimeMark

internal class NoticeQueue(private val now: () -> TimeMark) {
    private var bluetooth = false
    private var carMoved = false
    private var toolsBack = false
    private val alerts = mutableMapOf<AlertSlot, WaitingAlert>()

    val isEmpty: Boolean get() = !bluetooth && !carMoved && !toolsBack && alerts.isEmpty()

    fun allowed() {
        bluetooth = true
    }

    fun carMoved() {
        carMoved = true
    }

    fun toolsBack() {
        toolsBack = true
    }

    fun alerted(raised: RaisedAlert, promised: Boolean) {
        put(WaitingAlert(raised.alert, raised.notice.takeIf { promised }, now(), failures = 0), isNewer = true)
    }

    fun unsaid(taken: TakenAlerts, failed: Boolean) {
        taken.giveBack().forEach { waiting ->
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
        if (carMoved && !answers(ModelMessage.AppNoticed.CarMoved)) carMoved = false
        if (toolsBack && !answers(ModelMessage.AppNoticed.ToolsBack)) toolsBack = false
    }

    fun take(): DueNotice? {
        if (alerts.isNotEmpty()) {
            val waiting = alerts.entries.sortedBy { it.key }.map { it.value }
            alerts.clear()
            return TakenAlerts(waiting)
        }
        if (bluetooth) {
            bluetooth = false
            return DueNotice.Bluetooth
        }
        if (carMoved) {
            carMoved = false
            return DueNotice.CarMoved
        }
        if (!toolsBack) return null
        toolsBack = false
        return DueNotice.ToolsBack
    }

    fun ended() {
        alerts.values.forEach { it.report(AlertUnsaid.CallEnded) }
        alerts.clear()
        bluetooth = false
        carMoved = false
        toolsBack = false
    }

    private fun put(incoming: WaitingAlert, isNewer: Boolean) {
        val slot = incoming.alert.slot
        val there = alerts[slot]
        alerts[slot] = when {
            there == null -> incoming
            isNewer -> joined(older = there, newer = incoming)
            else -> joined(older = incoming, newer = there)
        }
    }

    private fun joined(older: WaitingAlert, newer: WaitingAlert): WaitingAlert {
        if (older.alert !is CarAlert.NewCodes || newer.alert !is CarAlert.NewCodes) return newer
        val renewed = newer.alert.codes.map { it.code.code }.toSet()
        val codes = CarAlert.NewCodes(older.alert.codes.filterNot { it.code.code in renewed } + newer.alert.codes)
        return newer.copy(alert = codes, owed = joined(older.owed, newer.owed))
    }

    private fun joined(older: AlertNotice?, newer: AlertNotice?): AlertNotice? = when {
        older == null -> newer
        newer == null -> older
        else -> older.joined(newer)
    }

    private companion object {
        const val TRIES = 2
    }
}
