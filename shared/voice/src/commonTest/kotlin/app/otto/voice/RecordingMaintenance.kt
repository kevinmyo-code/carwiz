package app.otto.voice

import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem

class RecordingMaintenance(private val logs: Logged = Logged.Saved) : MaintenanceBook {
    val entries = mutableListOf<ServiceEntry>()
    val notKnown = mutableListOf<ServiceItem>()

    override suspend fun log(entry: ServiceEntry): Logged {
        if (logs == Logged.Saved) entries += entry
        return logs
    }

    override suspend fun notKnown(item: ServiceItem): Logged {
        if (logs == Logged.Saved) notKnown += item
        return logs
    }
}

object NoMaintenance : MaintenanceBook {
    override suspend fun log(entry: ServiceEntry) = error("this test logs no service")

    override suspend fun notKnown(item: ServiceItem) = error("this test logs no service")
}
