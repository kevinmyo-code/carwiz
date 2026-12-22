import SwiftUI

struct DeleteDataSheet: View {
    let state: DeleteData
    let onDelete: () -> Void
    let onClose: () -> Void

    var body: some View {
        switch state {
        case .closed:
            EmptyView()
        case let .deleted(end):
            endSheet(end)
        case let .asking(problem):
            askSheet(problem: problem, deleting: false)
        case .deleting:
            askSheet(problem: nil, deleting: true)
        }
    }

    private func endSheet(_ end: DeleteData.End) -> some View {
        Sheet(title: Words.myDataDeletedTitle, onDismiss: onClose) {
            OttoText(end == .onPhone ? Words.myDataDeletedOnPhoneBody : Words.myDataDeletedBody, .lead)
                .fixedSize(horizontal: false, vertical: true)
            if end == .everywhereOldTokenKept {
                OttoText(Words.myDataOldTokenKept, .strong)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } buttons: {
            SolidButton(text: Words.done, action: onClose)
        }
    }

    private func askSheet(problem: DeleteData.Problem?, deleting: Bool) -> some View {
        Sheet(title: Words.deleteMyDataTitle, onDismiss: { if !deleting { onClose() } }) {
            OttoText(Words.deleteMyDataBody, .lead)
                .fixedSize(horizontal: false, vertical: true)
            if let problem {
                OttoText(problem.words, .strong)
                    .fixedSize(horizontal: false, vertical: true)
                    .onAppear { AccessibilityNotification.Announcement(problem.words).post() }
            }
        } buttons: {
            TonalButton(text: Words.cancel, enabled: !deleting, action: onClose)
            SolidButton(text: deleting ? Words.deletingMyData : problem != nil ? Words.tryAgain : Words.delete, enabled: !deleting, action: onDelete)
        }
    }
}

private extension DeleteData.Problem {
    var words: String {
        switch self {
        case .callRunning: Words.myDataNotDeletedCall
        case .tokenUnreadable: Words.myDataNotDeletedToken
        case .serverNotReached: Words.myDataNotDeletedServer
        case .phoneNotCleared: Words.myDataNotClearedOnPhone
        case .phoneOnlyNotCleared: Words.myDataNotClearedPhoneOnly
        }
    }
}
