import SwiftUI

struct UpdateSheet: View {
    let onUpdate: () -> Void
    let onNotNow: () -> Void

    var body: some View {
        Sheet(title: Words.updateReadyTitle, onDismiss: onNotNow) {
            OttoText(Words.updateReadyLine, .body)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            TonalButton(text: Words.notNow, action: onNotNow)
            SolidButton(text: Words.updateNow, action: onUpdate)
        }
    }
}
