import SwiftUI

struct DeleteUploadsSheet: View {
    let state: DeleteUploads
    let onDelete: () -> Void
    let onClose: () -> Void

    private static let notDeleted = Words.uploadsNotDeleted

    var body: some View {
        switch state {
        case .closed:
            EmptyView()
        case .deleted:
            endSheet(title: Words.uploadsDeletedTitle, line: Words.uploadsDeletedBody)
        case .deletedWhenOnline:
            endSheet(
                title: Words.uploadsDeletedLaterTitle,
                line: Words.uploadsDeletedLaterBody
            )
        case let .asking(failed):
            askSheet(failed: failed, deleting: false)
        case .deleting:
            askSheet(failed: false, deleting: true)
        }
    }

    private func endSheet(title: String, line: String) -> some View {
        Sheet(title: title, onDismiss: onClose) {
            OttoText(line, .lead)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            SolidButton(text: Words.done, action: onClose)
        }
    }

    private func askSheet(failed: Bool, deleting: Bool) -> some View {
        Sheet(title: Words.deleteUploadsTitle, onDismiss: { if !deleting { onClose() } }) {
            OttoText(Words.deleteUploadsBody, .lead)
                .fixedSize(horizontal: false, vertical: true)
            if failed {
                OttoText(DeleteUploadsSheet.notDeleted, .strong)
                    .fixedSize(horizontal: false, vertical: true)
                    .onAppear { AccessibilityNotification.Announcement(DeleteUploadsSheet.notDeleted).post() }
            }
        } buttons: {
            TonalButton(text: Words.cancel, enabled: !deleting, action: onClose)
            SolidButton(text: deleting ? Words.deletingMyData : failed ? Words.tryAgain : Words.delete, enabled: !deleting, action: onDelete)
        }
    }
}
