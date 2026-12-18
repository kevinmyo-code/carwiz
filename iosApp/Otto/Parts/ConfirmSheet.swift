import SwiftUI

struct ConfirmSheet: View {
    let title: String
    let message: String
    let action: String
    let onConfirm: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: title, onDismiss: onDismiss) {
            OttoText(message, .lead)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            TonalButton(text: "Cancel", action: onDismiss)
            SolidButton(text: action, action: onConfirm)
        }
    }
}
