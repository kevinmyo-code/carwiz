package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem

class RecordingMaintenance(private val logs: Logged = Logged.Saved, logged: List<ServiceEntry> = emptyList()) : MaintenanceBook {
    val entries = logged.toMutableList()
    val notKnown = mutableListOf<ServiceItem>()
    val links = mutableListOf<Triple<NumberedEntry, String, RepairKind>>()
    var offers = 0
        private set

    override suspend fun log(entry: ServiceEntry): Logged {
        if (logs == Logged.Saved) entries += entry
        return logs
    }

    override suspend fun edit(target: NumberedEntry, changed: ServiceEntry): LogChange = changing(target) { entries[target.at] = changed }

    override suspend fun delete(target: NumberedEntry): LogChange = changing(target) { entries.removeAt(target.at) }

    override suspend fun notKnown(item: ServiceItem): Logged {
        if (logs == Logged.Saved) notKnown += item
        return logs
    }

    override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged = logs

    override suspend fun quickCheckOffered(): Logged {
        if (logs == Logged.Saved) offers++
        return logs
    }

    override suspend fun linkFix(target: NumberedEntry, code: String, kind: RepairKind): FixLink = when (changing(target) { links += Triple(target, code, kind) }) {
        LogChange.Saved -> FixLink.Saved
        LogChange.NoCar -> FixLink.NoCar
        LogChange.Moved -> FixLink.Moved
    }

    private fun changing(target: NumberedEntry, change: () -> Unit): LogChange = when {
        logs == Logged.NoCar -> LogChange.NoCar
        entries.getOrNull(target.at) != target.entry -> LogChange.Moved
        else -> LogChange.Saved.also { change() }
    }
}

object NoMaintenance : MaintenanceBook {
    override suspend fun log(entry: ServiceEntry) = error("this test logs no service")

    override suspend fun edit(target: NumberedEntry, changed: ServiceEntry) = error("this test changes no service")

    override suspend fun delete(target: NumberedEntry) = error("this test deletes no service")

    override suspend fun notKnown(item: ServiceItem) = error("this test logs no service")

    override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval) = error("this test sets no service interval")

    override suspend fun quickCheckOffered() = error("this test makes no quick check offer")

    override suspend fun linkFix(target: NumberedEntry, code: String, kind: RepairKind) = error("this test links no fix")
}
