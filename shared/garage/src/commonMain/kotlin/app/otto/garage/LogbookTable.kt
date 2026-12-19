package app.otto.garage

import app.otto.model.DoneWhen
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class LogbookFilter { All, Service, Codes }

sealed interface LogbookLine {
    data class Year(val year: Int) : LogbookLine

    data class Row(val row: LogbookRow) : LogbookLine
}

data class LogbookTable(val lines: List<LogbookLine>, val showsCost: Boolean)

fun List<LogbookRow>.table(filter: LogbookFilter, thisYear: Int, zone: TimeZone): LogbookTable {
    val shown = filter(filter::shows)
    val years = shown.groupBy { it.year(zone) }
    val headed = years.keys.any { it != thisYear }
    val lines = years.flatMap { (year, rows) -> listOfNotNull(LogbookLine.Year(year).takeIf { headed }) + rows.map(LogbookLine::Row) }
    return LogbookTable(lines, showsCost = shown.any { it is LogbookRow.Service && it.entry.details.cost != null })
}

private fun LogbookFilter.shows(row: LogbookRow): Boolean = when (this) {
    LogbookFilter.All -> true
    LogbookFilter.Service -> row is LogbookRow.Service
    LogbookFilter.Codes -> row !is LogbookRow.Service
}

private fun LogbookRow.year(zone: TimeZone): Int = when (val done = (this as? LogbookRow.Service)?.entry?.done) {
    is DoneWhen.On -> done.day.year
    else -> at.toLocalDateTime(zone).year
}
