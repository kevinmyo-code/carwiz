import SwiftUI

struct DeleteUploadsSheet: View {
    let state: DeleteUploads
    let onDelete: () -> Void
    let onClose: () -> Void

    private static let notDeleted = "Nothing was deleted. Otto could not save your request on this phone. Try again."

    var body: some View {
        switch state {
        case .closed:
            EmptyView()
        case .deleted:
            endSheet(title: "Your uploaded transcripts are deleted", line: "Otto deleted the call transcripts this phone sent to its server.")
        case .deletedWhenOnline:
            endSheet(
                title: "Your uploaded transcripts will be deleted",
                line: "Otto could not reach its server just now. It deletes the call transcripts this phone sent the next time this phone is online. Calls already on this phone will not be sent."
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
            SolidButton(text: "Done", action: onClose)
        }
    }

    private func askSheet(failed: Bool, deleting: Bool) -> some View {
        Sheet(title: "Delete uploaded transcripts?", onDismiss: { if !deleting { onClose() } }) {
            OttoText("Otto deletes every call transcript this phone sent to its server. Calls already on this phone will not be sent. Your Help improve Otto setting stays.", .lead)
                .fixedSize(horizontal: false, vertical: true)
            if failed {
                OttoText(DeleteUploadsSheet.notDeleted, .strong)
                    .fixedSize(horizontal: false, vertical: true)
                    .onAppear { AccessibilityNotification.Announcement(DeleteUploadsSheet.notDeleted).post() }
            }
        } buttons: {
            TonalButton(text: "Cancel", enabled: !deleting, action: onClose)
            SolidButton(text: deleting ? "Deleting" : failed ? "Try again" : "Delete", enabled: !deleting, action: onDelete)
        }
    }
}
