package app.otto.garage

import app.otto.model.ServiceEntry
import kotlin.time.Instant

sealed interface LogbookRow {
    val at: Instant

    data class Service(val entry: ServiceEntry) : LogbookRow {
        override val at: Instant get() = entry.done.roughly
    }

    data class Clear(val clear: CodeClear) : LogbookRow {
        override val at: Instant get() = clear.at
    }
}

fun SavedCar.logbook(): List<LogbookRow> =
    (maintenance.entries.map(LogbookRow::Service) + clears.map(LogbookRow::Clear)).sortedByDescending { it.at }
