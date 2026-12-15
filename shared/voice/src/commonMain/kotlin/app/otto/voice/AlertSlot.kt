package app.otto.voice

data class AlertSlot(val kind: AlertKind, val bank: Int?) : Comparable<AlertSlot> {
    override fun compareTo(other: AlertSlot): Int = compareValuesBy(this, other, { it.kind }, { it.bank ?: 0 })
}
