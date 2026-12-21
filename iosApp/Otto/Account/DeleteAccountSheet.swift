import SwiftUI

struct DeleteAccountSheet: View {
    let state: DeleteAccount
    let onDelete: () -> Void
    let onClose: () -> Void

    private static let notDeleted = Words.accountNotDeleted

    var body: some View {
        switch state {
        case .closed:
            EmptyView()
        case .deleted:
            Sheet(title: Words.accountDeleted, onDismiss: onClose) {
                EmptyView()
            } buttons: {
                SolidButton(text: Words.done, action: onClose)
            }
        case let .asking(failed):
            askSheet(failed: failed, deleting: false)
        case .deleting:
            askSheet(failed: false, deleting: true)
        }
    }

    private func askSheet(failed: Bool, deleting: Bool) -> some View {
        Sheet(title: Words.deleteAccountTitle, onDismiss: { if !deleting { onClose() } }) {
            OttoText(Words.deleteAccountBody, .lead)
                .fixedSize(horizontal: false, vertical: true)
            if failed {
                OttoText(DeleteAccountSheet.notDeleted, .strong)
                    .fixedSize(horizontal: false, vertical: true)
                    .onAppear { AccessibilityNotification.Announcement(DeleteAccountSheet.notDeleted).post() }
            }
        } buttons: {
            TonalButton(text: Words.cancel, enabled: !deleting, action: onClose)
            SolidButton(text: deleting ? Words.deletingMyData : failed ? Words.tryAgain : Words.delete, enabled: !deleting, action: onDelete)
        }
    }
}
