package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.LogbookFilter
import app.otto.garage.LogbookLine
import app.otto.garage.LogbookRow
import app.otto.garage.SavedCar
import app.otto.garage.SharedLogbook
import app.otto.garage.table
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.Units
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

data class PrintedRow(val day: String, val miles: String, val tag: String?, val what: String, val cost: String, val under: String?)

sealed interface PrintedLine {
    data class Year(val year: String) : PrintedLine

    data class Row(val row: PrintedRow) : PrintedLine
}

data class PrintedHeads(val date: String, val miles: String, val what: String, val cost: String?)

data class PrintedLogbook(val label: String, val model: String, val vin: String, val summary: String, val heads: PrintedHeads, val lines: List<PrintedLine>) {
    val rows: List<PrintedRow> get() = lines.mapNotNull { (it as? PrintedLine.Row)?.row }
}

@Composable
fun printedLogbook(car: SavedCar, shared: SharedLogbook, units: Units): PrintedLogbook {
    val zone = TimeZone.currentSystemDefault()
    val today = Clock.System.todayIn(zone)
    val table = remember(shared, today) { shared.rows.table(LogbookFilter.All, today.year, zone) }
    return PrintedLogbook(
        label = stringResource(R.string.share_page_label),
        model = carModel(car),
        vin = shared.vin?.let { stringResource(R.string.share_vin, it.value) } ?: stringResource(R.string.share_vin_hidden),
        summary = summary(shared, units, doneText(DoneWhen.On(today))),
        heads = PrintedHeads(
            date = stringResource(R.string.logbook_date),
            miles = stringResource(R.string.logbook_mileage_head),
            what = stringResource(R.string.logbook_description),
            cost = stringResource(R.string.logbook_cost).takeIf { table.showsCost },
        ),
        lines = table.lines.map { line ->
            when (line) {
                is LogbookLine.Year -> PrintedLine.Year(line.year.toString())
                is LogbookLine.Row -> PrintedLine.Row(printedRow(line.row, units))
            }
        },
    )
}

private fun carModel(car: SavedCar): String = with(car.details) {
    if (make == null && model == null) car.name else listOfNotNull(year?.toString(), make, model).joinToString(" ")
}

@Composable
private fun summary(shared: SharedLogbook, units: Units, today: String): String {
    val entries = pluralStringResource(R.plurals.logbook_entries, shared.entries, shared.entries)
    val sharedOn = stringResource(R.string.share_shared_on, today)
    return shared.miles?.let { stringResource(R.string.share_joined_three, distanceText(it, units), entries, sharedOn) }
        ?: stringResource(R.string.share_joined_two, entries, sharedOn)
}

@Composable
private fun printedRow(row: LogbookRow, units: Units): PrintedRow {
    val day = rowDayText(row)
    val miles = rowMiles(row)?.let { milesText(it, units) }.orEmpty()
    return when (row) {
        is LogbookRow.Service -> PrintedRow(day, miles, null, workText(row.entry.work), row.entry.details.cost?.let(::costText).orEmpty(), detailsLine(row.entry.details))
        is LogbookRow.CodesFound -> PrintedRow(day, miles, stringResource(R.string.logbook_tag_code), codesText(row.codes), "", null)
        is LogbookRow.Clear -> PrintedRow(day, miles, stringResource(R.string.logbook_tag_clear), codesText(row.clear.before), "", clearLine(row.clear.end)?.let { stringResource(it) })
    }
}

@Composable
private fun detailsLine(details: EntryDetails): String? {
    val doneBy = details.doneBy?.let { stringResource(R.string.share_done_by, it.text) }
    val note = details.note?.text
    return if (doneBy != null && note != null) stringResource(R.string.share_joined_two, doneBy, note) else doneBy ?: note
}
