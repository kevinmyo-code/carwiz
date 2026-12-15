package app.otto.voice

import kotlin.time.TimeMark

internal class NoticeQueue(private val now: () -> TimeMark) {
    private var bluetooth = false
    private val alerts = mutableMapOf<AlertSlot, Waiting>()

    val isEmpty: Boolean get() = !bluetooth && alerts.isEmpty()

    fun add(turn: ModelMessage.AppNoticed) {
        when (turn) {
            ModelMessage.AppNoticed.BluetoothAllowed -> bluetooth = true
            is ModelMessage.AppNoticed.Drive -> turn.alerts.forEach { alert -> alerts[alert.slot] = Waiting(joined(alerts[alert.slot]?.alert, alert), now()) }
        }
    }

    fun keepOnlyDue(answers: (ModelMessage.AppNoticed) -> Boolean) {
        alerts.entries.removeAll { (slot, waiting) -> slot.kind.staleAfter?.let { waiting.at.elapsedNow() > it } ?: false }
        if (bluetooth && !answers(ModelMessage.AppNoticed.BluetoothAllowed)) bluetooth = false
    }

    fun take(): ModelMessage.AppNoticed? {
        if (alerts.isNotEmpty()) return ModelMessage.AppNoticed.Drive(alerts.entries.sortedBy { it.key }.map { it.value.alert }).also { alerts.clear() }
        if (!bluetooth) return null
        bluetooth = false
        return ModelMessage.AppNoticed.BluetoothAllowed
    }

    private fun joined(older: CarAlert?, newer: CarAlert): CarAlert {
        if (older !is CarAlert.NewCodes || newer !is CarAlert.NewCodes) return newer
        val renewed = newer.codes.map { it.code.code }.toSet()
        return CarAlert.NewCodes(older.codes.filterNot { it.code.code in renewed } + newer.codes)
    }

    private class Waiting(val alert: CarAlert, val at: TimeMark)
}
