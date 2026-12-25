package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import app.otto.voice.FeedbackType
import app.otto.voice.TypedReports
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReportDraft(val type: FeedbackType = FeedbackType.Problem, val text: String = "") {
    val report: Feedback? get() = TypedReports.of(type, text)
}

sealed interface IssueReport {
    data object Closed : IssueReport

    data object Choosing : IssueReport

    data class Writing(val draft: ReportDraft, val failed: Boolean = false) : IssueReport

    data class Sending(val draft: ReportDraft) : IssueReport

    data object Sent : IssueReport

    data object Saved : IssueReport
}

class ReportIssueViewModel(private val deliver: suspend (Feedback) -> FeedbackSent) : ViewModel() {
    private val current = MutableStateFlow<IssueReport>(IssueReport.Closed)

    val state: StateFlow<IssueReport> = current.asStateFlow()

    fun open() {
        if (current.value == IssueReport.Closed) current.value = IssueReport.Choosing
    }

    fun type() {
        if (current.value == IssueReport.Choosing) current.value = IssueReport.Writing(ReportDraft())
    }

    fun edit(draft: ReportDraft) {
        current.update { if (it is IssueReport.Writing) it.copy(draft = draft) else it }
    }

    fun send() {
        val writing = current.value as? IssueReport.Writing ?: return
        val report = writing.draft.report ?: return
        current.value = IssueReport.Sending(writing.draft)
        viewModelScope.launch {
            current.value = when (deliver(report)) {
                FeedbackSent.Sent -> IssueReport.Sent
                FeedbackSent.Saved -> IssueReport.Saved
                is FeedbackSent.Failed -> IssueReport.Writing(writing.draft, failed = true)
            }
        }
    }

    fun close() {
        if (current.value !is IssueReport.Sending) current.value = IssueReport.Closed
    }
}
