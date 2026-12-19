package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private const val ROWS_SHOWN = 3

@Composable
fun SharedPagePreview(page: PrintedLogbook, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    Column(modifier.fillMaxWidth().background(colors.sunk, OttoTheme.shapes.field).padding(OttoSpace.row)) {
        Column(
            Modifier.fillMaxWidth().background(colors.paper, OttoTheme.shapes.thumbnail).padding(OttoSpace.gutter),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
        ) {
            Text(page.label, style = OttoTheme.type.label, color = colors.paperMuted)
            Text(page.model, style = OttoTheme.type.title, color = colors.onPaper)
            PaperLine(page.vin)
            PaperLine(page.summary)
            PreviewRows(page.rows)
        }
    }
}

@Composable
private fun PreviewRows(rows: List<PrintedRow>) {
    if (rows.isEmpty()) {
        PaperLine(stringResource(R.string.share_page_empty))
        return
    }
    rows.take(ROWS_SHOWN).forEach { row ->
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.paperRule)
        PreviewRow(row)
    }
    val more = rows.size - ROWS_SHOWN
    if (more > 0) PaperLine(pluralStringResource(R.plurals.share_more, more, more))
}

@Composable
private fun PreviewRow(row: PrintedRow) {
    val colors = OttoTheme.colors
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(row.day, Modifier.width(OttoSize.logDate), style = OttoTheme.type.small, color = colors.paperMuted)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), itemVerticalAlignment = Alignment.CenterVertically) {
                row.tag?.let { Text(it, style = OttoTheme.type.label, color = colors.paperMuted) }
                Text(row.what, style = OttoTheme.type.strong, color = colors.onPaper)
            }
            row.under?.let { PaperLine(it) }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(row.miles, style = OttoTheme.type.small, color = colors.onPaper, textAlign = TextAlign.End)
            if (row.cost.isNotEmpty()) Text(row.cost, style = OttoTheme.type.small, color = colors.onPaper, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun PaperLine(text: String) {
    Text(text, style = OttoTheme.type.small, color = OttoTheme.colors.paperMuted)
}
