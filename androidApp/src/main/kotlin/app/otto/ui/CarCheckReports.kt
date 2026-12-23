package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.voice.check.ModelRecord
import app.otto.voice.check.RecordSite

@Composable
fun ReportsBlock(record: ModelRecord, onAgain: () -> Unit) {
    val vehicle = record.vehicle ?: return
    ListBlock(head = stringResource(R.string.check_reports, vehicle.several)) {
        when (record) {
            is ModelRecord.Found -> {
                FactRow(stringResource(R.string.check_recalls_row), record.recalls.toString())
                record.complaints.forEach { FactRow(it.part, pluralStringResource(R.plurals.check_complaints, it.complaints, it.complaints)) }
                if (record.recalls > 0) BlockLine(stringResource(R.string.check_recalls_some))
            }
            is ModelRecord.Looking -> BlockLine(stringResource(R.string.check_looking_line, vehicle.spoken))
            is ModelRecord.NotListed -> BlockLine(stringResource(R.string.check_reports_missing))
            is ModelRecord.Failed -> {
                BlockLine(stringResource(R.string.check_reports_failed))
                QuietButton(stringResource(R.string.try_again), onAgain, Modifier.wordsAtStart())
            }
            ModelRecord.CarUnknown -> Unit
        }
    }
}

@Composable
fun BeforeYouPayBlock() {
    val browser = LocalUriHandler.current
    ListBlock(head = stringResource(R.string.check_before_pay)) {
        Ruled(RecordSite.entries) { site ->
            val words = siteWords(site)
            OpenRow(stringResource(words.record), stringResource(words.site), onOpen = { browser.openUri(site.url) })
        }
        BlockLine(stringResource(R.string.check_site_note))
    }
}

private class SiteWords(@StringRes val record: Int, @StringRes val site: Int)

private fun siteWords(site: RecordSite): SiteWords = when (site) {
    RecordSite.RecallsOnThisCar -> SiteWords(R.string.check_site_recalls, R.string.check_site_recalls_line)
    RecordSite.TheftAndSalvage -> SiteWords(R.string.check_site_theft, R.string.check_site_theft_line)
    RecordSite.TitleHistory -> SiteWords(R.string.check_site_title, R.string.check_site_title_line)
}
