package app.otto.voice

import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem

interface MaintenanceBook {
    suspend fun log(entry: ServiceEntry): Logged

    suspend fun notKnown(item: ServiceItem): Logged
}

enum class Logged { Saved, NoCar }
