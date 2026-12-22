package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun PrintedScanPreview(page: PrintedScan, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    PreviewPaper(modifier) {
        Text(page.label, style = OttoTheme.type.label, color = colors.paperMuted)
        Text(page.model, style = OttoTheme.type.title, color = colors.onPaper)
        page.facts.forEach { Text(it, style = OttoTheme.type.small, color = colors.onPaper) }
        PaperLine(page.source)
        page.sections.forEach { SectionPreview(it) }
    }
}

@Composable
private fun SectionPreview(section: PrintedSection) {
    Column(Modifier.padding(top = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(section.head, Modifier.semantics { heading() }, style = OttoTheme.type.heading, color = OttoTheme.colors.onPaper)
        section.note?.let { PaperLine(it) }
        section.rows.forEach { row ->
            HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.paperRule)
            RowPreview(row)
        }
    }
}

@Composable
private fun RowPreview(row: PrintedScanRow) {
    val colors = OttoTheme.colors
    when (row) {
        is PrintedScanRow.Line -> Text(row.text, style = OttoTheme.type.small, color = colors.onPaper)
        is PrintedScanRow.Reading -> Sides(
            { Text(row.name, it, style = OttoTheme.type.small, color = colors.paperMuted) },
            { Text(row.value, style = OttoTheme.type.small, color = colors.onPaper) },
        )
        is PrintedScanRow.Code -> Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Sides(
                { Text(row.code, it, style = OttoTheme.type.code, color = colors.onPaper) },
                { row.tag?.let { tag -> Text(tag, style = OttoTheme.type.label, color = colors.paperMuted) } },
            )
            Text(row.meaning, style = OttoTheme.type.small, color = colors.onPaper)
        }
    }
}

@Composable
private fun Sides(start: @Composable (Modifier) -> Unit, end: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        start(Modifier.weight(1f))
        end()
    }
}
