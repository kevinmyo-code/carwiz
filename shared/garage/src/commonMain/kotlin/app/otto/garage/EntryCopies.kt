package app.otto.garage

import app.otto.model.ServiceEntry

internal fun MaintenanceLog.loggedPieces(): List<CarPiece.Logged> =
    entries.groupBy(::entryText).values.map { equal -> CarPiece.Logged(equal.first(), equal.size.coerceAtMost(CarPiece.Logged.MOST_COPIES)) }

internal fun MaintenanceLog.holding(copies: Map<ServiceEntry, Int>): MaintenanceLog {
    if (copies.isEmpty()) return this
    val missing = copies.entries.associateTo(mutableMapOf()) { (entry, count) -> entryText(entry) to count }
    val kept = entries.filter { entry ->
        val text = entryText(entry)
        val stillMissing = missing[text] ?: return@filter true
        if (stillMissing > 0) missing[text] = stillMissing - 1
        stillMissing > 0
    }
    return copy(entries = kept + copies.keys.flatMap { entry -> List(missing.getValue(entryText(entry))) { entry } })
}
