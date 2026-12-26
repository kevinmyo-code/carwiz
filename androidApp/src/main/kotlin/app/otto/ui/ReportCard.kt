package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.ReportState

@Composable
fun ReportCard(card: CallCard.Report, onSend: () -> Unit, modifier: Modifier = Modifier) {
    CardFrame(stringResource(R.string.card_report_label), stringResource(stateWord(card.state)), modifier) {
        Text(stringResource(reportKindWord(card.type)), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        Text(card.summary, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        val note = when (card.state) {
            ReportState.Asking, ReportState.Sending -> R.string.card_report_goes_with
            ReportState.Sent -> R.string.report_sent_body
            ReportState.Saved -> R.string.report_saved_body
            ReportState.NotSent -> null
        }
        note?.let { Text(stringResource(it), style = OttoTheme.type.body, color = OttoTheme.colors.muted) }
        when (card.state) {
            ReportState.Asking -> MainButton(stringResource(R.string.send), onSend, Modifier.fillMaxWidth())
            ReportState.Sending -> MainButton(stringResource(R.string.report_sending), onSend, Modifier.fillMaxWidth(), enabled = false)
            ReportState.Sent, ReportState.Saved, ReportState.NotSent -> Unit
        }
    }
}

@StringRes
private fun stateWord(state: ReportState): Int = when (state) {
    ReportState.Asking -> R.string.card_report_asking
    ReportState.Sending -> R.string.report_sending
    ReportState.Sent -> R.string.card_report_sent
    ReportState.Saved -> R.string.card_report_saved
    ReportState.NotSent -> R.string.card_report_not_sent
}
