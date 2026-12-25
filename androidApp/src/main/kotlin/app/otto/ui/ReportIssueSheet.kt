package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.FeedbackType

data class ReportIssueActions(
    val onTalk: () -> Unit,
    val onType: () -> Unit,
    val onEdit: (ReportDraft) -> Unit,
    val onSend: () -> Unit,
    val onClose: () -> Unit,
)

private val kinds = listOf(FeedbackType.Problem, FeedbackType.Suggestion)

@Composable
fun ReportIssueSheet(state: IssueReport, actions: ReportIssueActions) {
    when (state) {
        IssueReport.Closed -> Unit
        IssueReport.Choosing -> ChoiceSheet(actions)
        is IssueReport.Writing -> FormSheet(state.draft, failed = state.failed, sending = false, actions)
        is IssueReport.Sending -> FormSheet(state.draft, failed = false, sending = true, actions)
        IssueReport.Sent -> EndSheet(R.string.report_sent_title, R.string.report_sent_body, actions)
        IssueReport.Saved -> EndSheet(R.string.report_saved_title, R.string.report_saved_body, actions)
    }
}

@Composable
private fun ChoiceSheet(actions: ReportIssueActions) {
    Sheet(
        title = stringResource(R.string.report_issue),
        onDismiss = actions.onClose,
        buttons = {
            SecondButton(stringResource(R.string.report_type), actions.onType, Modifier.weight(1f))
            MainButton(stringResource(R.string.report_talk), actions.onTalk, Modifier.weight(1f))
        },
    ) {
        Text(stringResource(R.string.report_issue_about), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun FormSheet(draft: ReportDraft, failed: Boolean, sending: Boolean, actions: ReportIssueActions) {
    val send = when {
        sending -> R.string.report_sending
        failed -> R.string.try_again
        else -> R.string.send
    }
    Sheet(
        title = stringResource(R.string.report_issue),
        onDismiss = { if (!sending) actions.onClose() },
        buttons = {
            SecondButton(stringResource(R.string.cancel), actions.onClose, Modifier.weight(1f), enabled = !sending)
            MainButton(stringResource(send), actions.onSend, Modifier.weight(1f), enabled = !sending && draft.report != null)
        },
    ) {
        SegmentedChoice(kinds, draft.type, { stringResource(reportKindWord(it)) }, onPick = { picked -> picked?.let { actions.onEdit(draft.copy(type = it)) } })
        Field(
            draft.text,
            { actions.onEdit(draft.copy(text = it)) },
            label = stringResource(R.string.report_details),
            placeholder = stringResource(hint(draft.type)),
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (failed) {
            Text(
                stringResource(R.string.report_not_sent),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = OttoTheme.type.strong,
                color = OttoTheme.colors.ink,
            )
        }
    }
}

@Composable
private fun EndSheet(@StringRes title: Int, @StringRes body: Int, actions: ReportIssueActions) {
    Sheet(
        title = stringResource(title),
        onDismiss = actions.onClose,
        buttons = { MainButton(stringResource(R.string.done), actions.onClose, Modifier.weight(1f)) },
    ) {
        Text(stringResource(body), style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
    }
}

@StringRes
internal fun reportKindWord(type: FeedbackType): Int = when (type) {
    FeedbackType.Problem -> R.string.report_problem
    FeedbackType.Suggestion -> R.string.report_idea
}

private fun hint(type: FeedbackType): Int = when (type) {
    FeedbackType.Problem -> R.string.report_problem_hint
    FeedbackType.Suggestion -> R.string.report_idea_hint
}
