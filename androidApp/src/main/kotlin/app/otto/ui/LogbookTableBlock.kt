package app.otto.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.garage.ClearEnd
import app.otto.garage.LogbookLine
import app.otto.garage.LogbookRow
import app.otto.garage.LogbookTable
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import java.text.NumberFormat

@Composable
fun LogbookTableBlock(table: LogbookTable, units: Units, onOpen: (ServiceEntry) -> Unit, modifier: Modifier = Modifier) {
    ListBlock(modifier) {
        HeadRow(table.showsCost)
        table.lines.forEachIndexed { index, line ->
            when (line) {
                is LogbookLine.Year -> YearHead(line.year)
                is LogbookLine.Row -> {
                    if (table.lines.getOrNull(index - 1) is LogbookLine.Row) Rule()
                    TableRow(line.row, units, table.showsCost, onOpen)
                }
            }
        }
    }
}

@Composable
private fun cellCode(): TextStyle = OttoTheme.type.code.copy(fontSize = 15.sp, lineHeight = 22.sp)

@Composable
private fun HeadRow(showsCost: Boolean) {
    Column(Modifier.padding(top = OttoSpace.row)) {
        Row(Modifier.fillMaxWidth().padding(bottom = OttoSpace.near), horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
            Head(stringResource(R.string.logbook_date), Modifier.width(OttoSize.logDate))
            Head(stringResource(R.string.logbook_mileage_head), Modifier.width(OttoSize.logMiles), TextAlign.End)
            Head(stringResource(R.string.logbook_description), Modifier.weight(1f))
            if (showsCost) Head(stringResource(R.string.logbook_cost), align = TextAlign.End)
        }
        HorizontalDivider(thickness = OttoStroke.control, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun Head(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    Text(text, modifier, style = OttoTheme.type.label, color = OttoTheme.colors.muted, textAlign = align, maxLines = 1)
}

@Composable
private fun YearHead(year: Int) {
    Text(
        year.toString(),
        Modifier.padding(top = OttoSpace.block, bottom = OttoSpace.tight).semantics { heading() },
        style = OttoTheme.type.label,
        color = OttoTheme.colors.ink,
    )
}

@Composable
private fun TableRow(row: LogbookRow, units: Units, showsCost: Boolean, onOpen: (ServiceEntry) -> Unit) {
    val opens = (row as? LogbookRow.Service)?.let { Modifier.clickable(role = Role.Button) { onOpen(it.entry) } } ?: Modifier
    Row(
        Modifier.fillMaxWidth().heightIn(min = OttoSize.touch).then(opens).semantics(mergeDescendants = true) {}.padding(vertical = OttoSpace.row),
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.near),
    ) {
        Text(rowDayText(row), Modifier.width(OttoSize.logDate), style = OttoTheme.type.body, color = OttoTheme.colors.muted)
        Text(rowMiles(row)?.let { milesText(it, units) }.orEmpty(), Modifier.width(OttoSize.logMiles), style = cellCode(), color = OttoTheme.colors.ink, textAlign = TextAlign.End)
        What(row)
        if (showsCost) Text((row as? LogbookRow.Service)?.entry?.details?.cost?.let { costText(it) }.orEmpty(), style = cellCode(), color = OttoTheme.colors.ink)
    }
}

@Composable
private fun RowScope.What(row: LogbookRow) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        when (row) {
            is LogbookRow.Service -> Text(workText(row.entry.work), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            is LogbookRow.CodesFound -> Tagged(stringResource(R.string.logbook_tag_code), ChipTone.Alert) { Codes(row.codes, cellCode()) }
            is LogbookRow.Clear -> {
                Tagged(stringResource(R.string.logbook_tag_clear), ChipTone.Neutral) { Codes(row.clear.before, OttoTheme.type.body) }
                clearLine(row.clear.end)?.let { Muted(stringResource(it)) }
            }
        }
    }
}

@Composable
private fun Tagged(tag: String, tone: ChipTone, words: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), itemVerticalAlignment = Alignment.CenterVertically) {
        Chip(tag, tone)
        words()
    }
}

@Composable
private fun Codes(codes: List<DtcCode>, style: TextStyle) {
    Text(codes.joinToString(", ") { it.value }, style = style, color = OttoTheme.colors.ink)
}

private fun rowMiles(row: LogbookRow): Miles? = when (row) {
    is LogbookRow.Service -> row.entry.mileage
    is LogbookRow.CodesFound -> row.miles
    is LogbookRow.Clear -> row.clear.miles
}

private fun milesText(miles: Miles, units: Units): String = NumberFormat.getIntegerInstance().format(units.distance.fromMiles(miles))

private fun clearLine(end: ClearEnd): Int? = when (end) {
    ClearEnd.Cleared -> null
    is ClearEnd.CameBack -> R.string.logbook_clear_came_back
    ClearEnd.Unconfirmed -> R.string.logbook_clear_unconfirmed
}

