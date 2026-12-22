package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.LogbookRow
import app.otto.garage.SharedHistory
import app.otto.garage.Spreadsheet
import app.otto.model.DoneWhen
import app.otto.model.Units
import kotlinx.datetime.toKotlinLocalDate

@Composable
fun historySpreadsheet(shared: SharedHistory, units: Units): String {
    val heads = listOf(R.string.logbook_date, R.string.logbook_mileage_head, R.string.logbook_description, R.string.logbook_cost, R.string.share_column_details, R.string.share_column_source)
    return Spreadsheet.csv(listOf(heads.map { stringResource(it) }) + shared.rows.map { cells(it, units) })
}

@Composable
private fun cells(row: LogbookRow, units: Units): List<String> {
    val miles = rowMiles(row)?.let { units.distance.fromMiles(it).toString() }.orEmpty()
    val car = stringResource(R.string.share_source_car)
    return when (row) {
        is LogbookRow.Service -> listOf(sortableDay(row), miles, workText(row.entry.work), row.entry.details.cost?.let(::costFieldText).orEmpty(), detailsLine(row.entry.details).orEmpty(), stringResource(R.string.share_source_owner))
        is LogbookRow.CodesFound -> listOf(sortableDay(row), miles, tagged(R.string.logbook_tag_code, codesText(row.codes)), "", "", car)
        is LogbookRow.Clear -> listOf(sortableDay(row), miles, tagged(R.string.logbook_tag_clear, codesText(row.clear.before)), "", clearLine(row.clear.end)?.let { stringResource(it) }.orEmpty(), car)
    }
}

@Composable
private fun tagged(tag: Int, codes: String): String = listOf(stringResource(tag), codes).filter { it.isNotEmpty() }.joinToString(" ")

@Composable
private fun sortableDay(row: LogbookRow): String = when (val done = (row as? LogbookRow.Service)?.entry?.done) {
    is DoneWhen.About -> doneText(done)
    is DoneWhen.On -> done.day.toString()
    null -> phoneDate(row.at).toKotlinLocalDate().toString()
}
