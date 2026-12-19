package app.otto.ios

import app.otto.garage.ClearEnd
import app.otto.garage.LogbookFilter
import app.otto.garage.LogbookLine
import app.otto.garage.LogbookRow
import app.otto.garage.LogbookTable
import app.otto.garage.SavedCar
import app.otto.garage.logbook
import app.otto.garage.table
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
    val zone = TimeZone.currentSystemDefault()
    val rows = car.logbook()
    val year = now.toLocalDateTime(zone).year
    fun view(filter: LogbookFilter) = tableView(rows.table(filter, year, zone), car, units)
    return LogbookView(view(LogbookFilter.All), view(LogbookFilter.Service), view(LogbookFilter.Codes))
}

private fun tableView(table: LogbookTable, car: SavedCar, units: Units): LogbookTableView =
    LogbookTableView(table.lines.map { lineView(it, car, units) }, table.showsCost)

private fun lineView(line: LogbookLine, car: SavedCar, units: Units): LogbookLineView = when (line) {
    is LogbookLine.Year -> LogbookYearView(line.year)
    is LogbookLine.Row -> rowView(line.row, car, units)
}

private fun rowView(row: LogbookRow, car: SavedCar, units: Units): LogbookLineView = when (row) {
    is LogbookRow.Service -> LogbookServiceView(entryView(row.entry, units, StoredEntryView(car.maintenance.entries.indexOfFirst { it === row.entry }, row.entry)))
    is LogbookRow.CodesFound -> LogbookCodesView(epochSeconds(row.at), names(row.codes), row.miles?.let(units.distance::fromMiles))
    is LogbookRow.Clear -> LogbookClearView(epochSeconds(row.at), names(row.clear.before), row.clear.miles?.let(units.distance::fromMiles), endKey(row.clear.end))
}

private fun names(codes: List<DtcCode>): List<String> = codes.map { it.value }

private fun endKey(end: ClearEnd): String = when (end) {
    ClearEnd.Cleared -> "Cleared"
    is ClearEnd.CameBack -> "CameBack"
    ClearEnd.Unconfirmed -> "Unconfirmed"
}
