package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.LeftOut
import app.otto.garage.LogbookFilter
import app.otto.garage.LogbookLine
import app.otto.garage.LogbookRow
import app.otto.garage.SavedCar
import app.otto.garage.SavedScans
import app.otto.garage.SharedHistory
import app.otto.garage.SharedVin
import app.otto.garage.table
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.Units
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toKotlinLocalDate
import kotlin.time.Instant

data class PrintedRow(val day: String, val miles: String, val tag: String?, val what: String, val cost: String, val under: String?)

sealed interface PrintedLine {
    data class Year(val year: String) : PrintedLine

    data class Row(val row: PrintedRow) : PrintedLine
}

data class PrintedHeads(val date: String, val miles: String, val what: String, val cost: String?)

data class PrintedTable(val head: String, val note: String, val heads: PrintedHeads, val lines: List<PrintedLine>) {
    val rows: List<PrintedRow> get() = lines.mapNotNull { (it as? PrintedLine.Row)?.row }
}

data class PrintedHistory(
    val label: String,
    val model: String,
    val facts: List<String>,
    val leftOut: String?,
    val sections: List<PrintedSection>,
    val table: PrintedTable?,
    val seal: String? = null,
)

@Composable
fun printedHistory(car: SavedCar, shared: SharedHistory, units: Units, now: Instant): PrintedHistory = PrintedHistory(
    label = stringResource(R.string.share_page_label),
    model = carModel(car),
    facts = listOfNotNull(
        vinLine(car, shared.vin),
        shared.odometer?.let { mileageLine(it, units) },
        scansLine(shared.scans),
        shared.fromEarlierOwner?.let { stringResource(R.string.share_earlier_owner, dayText(it)) },
        stringResource(R.string.share_shared_on, dayText(now)),
    ),
    leftOut = leftOutLine(shared.leftOut),
    sections = shared.health?.let { healthSections(it, car.details.make) }.orEmpty(),
    table = if (shared.rows.isEmpty()) null else maintenanceTable(shared, units, now),
)

fun carModel(car: SavedCar): String = with(car.details) {
    if (make == null && model == null) car.name else listOfNotNull(year?.toString(), make, model).joinToString(" ")
}

@Composable
private fun vinLine(car: SavedCar, shared: SharedVin?): String = when {
    shared != null -> stringResource(if (shared.readFromCar) R.string.share_vin_read else R.string.share_vin, shared.vin.value)
    car.vin == null -> stringResource(R.string.share_vin_missing)
    else -> stringResource(R.string.share_vin_hidden)
}

@Composable
private fun scansLine(scans: SavedScans?): String =
    scans?.let { pluralStringResource(R.plurals.share_scans, it.count, it.count, dayText(it.first)) } ?: stringResource(R.string.share_no_scans)

@Composable
private fun leftOutLine(leftOut: Set<LeftOut>): String? = leftOut.sorted().map { stringResource(leftOutName(it)) }
    .takeIf { it.isNotEmpty() }
    ?.let { stringResource(R.string.share_left_out, it.joinToString()) }

private fun leftOutName(part: LeftOut): Int = when (part) {
    LeftOut.Vin -> R.string.share_left_out_vin
    LeftOut.Health -> R.string.share_left_out_health
    LeftOut.Details -> R.string.share_left_out_details
}

@Composable
private fun maintenanceTable(shared: SharedHistory, units: Units, now: Instant): PrintedTable {
    val year = phoneDate(now).toKotlinLocalDate().year
    val table = remember(shared, year) { shared.rows.table(LogbookFilter.All, year, TimeZone.currentSystemDefault()) }
    return PrintedTable(
        head = stringResource(R.string.share_maintenance_head),
        note = stringResource(R.string.share_maintenance_note),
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

@Composable
private fun printedRow(row: LogbookRow, units: Units): PrintedRow {
    val day = rowDayText(row)
    val miles = rowMiles(row)?.let { milesText(it, units) }.orEmpty()
    return when (row) {
        is LogbookRow.Service -> PrintedRow(day, miles, null, workText(row.entry.work), row.entry.details.cost?.let(::costText).orEmpty(), addedByOwner(row.entry.details))
        is LogbookRow.CodesFound -> PrintedRow(day, miles, stringResource(R.string.logbook_tag_code), codesText(row.codes), "", null)
        is LogbookRow.Clear -> PrintedRow(day, miles, stringResource(R.string.logbook_tag_clear), codesText(row.clear.before), "", clearLine(row.clear.end)?.let { stringResource(it) })
    }
}

@Composable
private fun addedByOwner(details: EntryDetails): String {
    val added = stringResource(R.string.share_added_by_owner)
    return detailsLine(details)?.let { stringResource(R.string.share_joined_two, added, it) } ?: added
}

@Composable
internal fun detailsLine(details: EntryDetails): String? {
    val doneBy = details.doneBy?.let { stringResource(R.string.share_done_by, it.text) }
    val note = details.note?.text
    return if (doneBy != null && note != null) stringResource(R.string.share_joined_two, doneBy, note) else doneBy ?: note
}
