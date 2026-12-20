import SwiftUI

struct ConfirmSheet: View {
    var label: String? = nil
    let title: String
    let message: String
    let action: String
    var cancel = Words.cancel
    let onConfirm: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: title, label: label, onDismiss: onDismiss) {
            OttoText(message, .lead)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            TonalButton(text: cancel, action: onDismiss)
            SolidButton(text: action, action: onConfirm)
        }
    }
}
