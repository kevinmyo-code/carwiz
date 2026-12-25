import OttoShared
import SwiftUI

struct ReportIssueActions {
    let onTalk: () -> Void
    let onType: () -> Void
    let onEdit: (ReportDraft) -> Void
    let onSend: () -> Void
    let onClose: () -> Void
}

struct ReportIssueSheet: View {
    let state: IssueReport
    let actions: ReportIssueActions

    private static let kinds = [FeedbackType.problem, FeedbackType.suggestion]
    private static let notSent = Words.reportNotSent

    var body: some View {
        switch state {
        case .closed:
            EmptyView()
        case .choosing:
            choiceSheet
        case let .writing(draft, failed):
            formSheet(draft: draft, failed: failed, sending: false)
        case let .sending(draft):
            formSheet(draft: draft, failed: false, sending: true)
        case .sent:
            endSheet(title: Words.reportSentTitle, about: Words.reportSentBody)
        case .saved:
            endSheet(title: Words.reportSavedTitle, about: Words.reportSavedBody)
        }
    }

    private var choiceSheet: some View {
        Sheet(title: Words.reportIssue, onDismiss: actions.onClose) {
            OttoText(Words.reportIssueAbout, .lead)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            TonalButton(text: Words.reportType, action: actions.onType)
            SolidButton(text: Words.reportTalk, action: actions.onTalk)
        }
    }

    private func formSheet(draft: ReportDraft, failed: Bool, sending: Bool) -> some View {
        Sheet(title: Words.reportIssue, onDismiss: { if !sending { actions.onClose() } }) {
            SegmentedChoice(parts: ReportIssueSheet.kinds, picked: draft.type, word: ReportIssueSheet.word) { picked in
                guard let picked else { return }
                var edited = draft
                edited.type = picked
                actions.onEdit(edited)
            }
            Field(
                label: Words.reportDetails,
                text: Binding(
                    get: { draft.text },
                    set: { typed in
                        var edited = draft
                        edited.text = typed
                        actions.onEdit(edited)
                    }
                ),
                placeholder: ReportIssueSheet.hint(draft.type),
                capitals: .sentences,
                axis: .vertical
            )
            if failed {
                OttoText(ReportIssueSheet.notSent, .strong)
                    .fixedSize(horizontal: false, vertical: true)
                    .onAppear { AccessibilityNotification.Announcement(ReportIssueSheet.notSent).post() }
            }
        } buttons: {
            TonalButton(text: Words.cancel, enabled: !sending, action: actions.onClose)
            SolidButton(
                text: sending ? Words.reportSending : failed ? Words.tryAgain : Words.send,
                enabled: !sending && draft.report != nil,
                action: actions.onSend
            )
        }
    }

    private func endSheet(title: String, about: String) -> some View {
        Sheet(title: title, onDismiss: actions.onClose) {
            OttoText(about, .lead)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            SolidButton(text: Words.done, action: actions.onClose)
        }
    }

    static func word(_ type: FeedbackType) -> String {
        type == .suggestion ? Words.reportIdea : Words.reportProblem
    }

    private static func hint(_ type: FeedbackType) -> String {
        type == .suggestion ? Words.reportIdeaHint : Words.reportProblemHint
    }
}
