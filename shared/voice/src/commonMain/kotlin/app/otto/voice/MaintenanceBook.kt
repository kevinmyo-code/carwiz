package app.otto.voice

import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem

interface MaintenanceBook {
    suspend fun log(entry: ServiceEntry): Logged

    suspend fun edit(target: NumberedEntry, changed: ServiceEntry): LogChange

    suspend fun delete(target: NumberedEntry): LogChange

    suspend fun notKnown(item: ServiceItem): Logged

    suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged

    suspend fun quickCheckOffered(): Logged
}

enum class Logged { Saved, NoCar }

enum class LogChange { Saved, NoCar, Moved }
