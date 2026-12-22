package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.ComponentReports
import app.otto.voice.OwnerReports
import app.otto.voice.RecallCampaign
import app.otto.voice.part

@Composable
fun RecallBlock(recall: RecallCampaign, namesModels: Boolean, modifier: Modifier = Modifier) {
    Block(modifier) {
        Text(recall.part, Modifier.semantics { heading() }, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        if (recall.parkIt) ParkWarning(R.string.recall_park_it)
        if (recall.parkOutside) ParkWarning(R.string.recall_park_outside)
        RecallPart(R.string.recall_wrong, recall.summary)
        RecallPart(R.string.recall_risk, recall.consequence)
        RecallPart(R.string.recall_fix, recall.remedy)
        if (recall.overTheAir) Text(stringResource(R.string.recall_over_the_air), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        Column {
            Muted(stringResource(R.string.recall_reported, dayText(recall.reportedOn), recall.campaignNumber))
            if (namesModels) Muted(stringResource(R.string.recall_filed_under, listed(recall.filedUnder)))
        }
    }
}

@Composable
private fun ParkWarning(@StringRes text: Int) {
    Text(stringResource(text), style = OttoTheme.type.strong, color = OttoTheme.colors.fault)
}

@Composable
private fun RecallPart(@StringRes label: Int, text: String) {
    Column {
        Text(stringResource(label), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
    }
}

@Composable
fun ComplaintsBlock(reports: OwnerReports, modifier: Modifier = Modifier) {
    ListBlock(modifier, head = stringResource(R.string.complaints)) {
        BlockLine(if (reports.total == 0) stringResource(R.string.complaints_none) else pluralStringResource(R.plurals.complaints_total, reports.total, reports.total))
        Ruled(reports.components) { NamedRow(it.part, countsLine(it)) }
    }
}

@Composable
private fun countsLine(reports: ComponentReports): String = listOf(
    R.plurals.complaints_count to reports.complaints,
    R.plurals.complaints_crashes to reports.crashes,
    R.plurals.complaints_fires to reports.fires,
    R.plurals.complaints_injuries to reports.injuries,
    R.plurals.complaints_deaths to reports.deaths,
).filter { (_, count) -> count > 0 }.map { (words, count) -> pluralStringResource(words, count, count) }.joinToString(PARTS_APART)
