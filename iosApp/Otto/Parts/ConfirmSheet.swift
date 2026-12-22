import SwiftUI

struct ConfirmSheet: View {
    var label: String? = nil
    let title: String
    let message: String?
    var secondMessage: String? = nil
    let action: String
    var cancel = Words.cancel
    let onConfirm: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: title, label: label, onDismiss: onDismiss) {
            if let message {
                OttoText(message, .lead)
                    .fixedSize(horizontal: false, vertical: true)
            }
            if let secondMessage {
                OttoText(secondMessage, .lead)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } buttons: {
            TonalButton(text: cancel, action: onDismiss)
            SolidButton(text: action, action: onConfirm)
        }
    }
}
