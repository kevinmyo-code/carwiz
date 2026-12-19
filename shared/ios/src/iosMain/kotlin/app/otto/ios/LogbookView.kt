package app.otto.ios

import app.otto.garage.ClearEnd
import app.otto.garage.LogbookFilter
import app.otto.garage.LogbookLine
import app.otto.garage.LogbookRow
import app.otto.garage.SavedCar
import app.otto.garage.logbook
import app.otto.garage.table
import app.otto.model.ServiceEntry
import app.otto.model.Units
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class LogbookView internal constructor(val all: LogbookTableView, val service: LogbookTableView, val codes: LogbookTableView)

class LogbookTableView internal constructor(val lines: List<LogbookLineView>, val showsCost: Boolean)

sealed class LogbookLineView

class LogbookYearView internal constructor(val year: Int) : LogbookLineView()

class LogbookServiceView internal constructor(val entry: ServiceEntryView) : LogbookLineView()

class LogbookCodesView internal constructor(val atSeconds: Double, val codes: List<String>, val distance: Int?) : LogbookLineView()

class LogbookClearView internal constructor(val atSeconds: Double, val codes: List<String>, val distance: Int?, val end: String) : LogbookLineView()

internal fun logbookView(car: SavedCar, units: Units, now: Instant): LogbookView {
    val rows = car.logbook()
    val stored = { entry: ServiceEntry -> StoredEntryView(car.maintenance.entries.indexOfFirst { it === entry }, entry) }
    fun view(filter: LogbookFilter) = logbookTableView(rows, filter, units, now, stored)
    return LogbookView(view(LogbookFilter.All), view(LogbookFilter.Service), view(LogbookFilter.Codes))
}

internal fun logbookTableView(rows: List<LogbookRow>, filter: LogbookFilter, units: Units, now: Instant, stored: (ServiceEntry) -> StoredEntryView?): LogbookTableView {
    val zone = TimeZone.currentSystemDefault()
    val table = rows.table(filter, now.toLocalDateTime(zone).year, zone)
    return LogbookTableView(table.lines.map { lineView(it, units, stored) }, table.showsCost)
}

private fun lineView(line: LogbookLine, units: Units, stored: (ServiceEntry) -> StoredEntryView?): LogbookLineView = when (line) {
    is LogbookLine.Year -> LogbookYearView(line.year)
    is LogbookLine.Row -> rowView(line.row, units, stored)
}

private fun rowView(row: LogbookRow, units: Units, stored: (ServiceEntry) -> StoredEntryView?): LogbookLineView = when (row) {
    is LogbookRow.Service -> LogbookServiceView(entryView(row.entry, units, stored(row.entry)))
    is LogbookRow.CodesFound -> LogbookCodesView(epochSeconds(row.at), names(row.codes), row.miles?.let(units.distance::fromMiles))
    is LogbookRow.Clear -> LogbookClearView(epochSeconds(row.at), names(row.clear.before), row.clear.miles?.let(units.distance::fromMiles), endKey(row.clear.end))
}

private fun names(codes: List<DtcCode>): List<String> = codes.map { it.value }

private fun endKey(end: ClearEnd): String = when (end) {
    ClearEnd.Cleared -> "Cleared"
    is ClearEnd.CameBack -> "CameBack"
    ClearEnd.Unconfirmed -> "Unconfirmed"
}
