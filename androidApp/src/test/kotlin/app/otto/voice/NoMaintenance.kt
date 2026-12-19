package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem

object NoMaintenance : MaintenanceBook {
    override suspend fun log(entry: ServiceEntry) = error("this test logs no service")

    override suspend fun edit(target: NumberedEntry, changed: ServiceEntry) = error("this test changes no service")

    override suspend fun delete(target: NumberedEntry) = error("this test deletes no service")

    override suspend fun notKnown(item: ServiceItem) = error("this test logs no service")

    override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval) = error("this test sets no service interval")

    override suspend fun quickCheckOffered() = error("this test makes no quick check offer")

    override suspend fun linkFix(target: NumberedEntry, code: String, kind: RepairKind) = error("this test links no fix")
}
