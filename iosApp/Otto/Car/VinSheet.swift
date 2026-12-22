import SwiftUI

struct VinSheet: View {
    let title: String
    let check: (String) -> String
    let onSave: (String) -> Void
    let onDismiss: () -> Void
    @State private var typed: String

    init(current: String?, check: @escaping (String) -> String, onSave: @escaping (String) -> Void, onDismiss: @escaping () -> Void) {
        title = current == nil ? AboutCarWords.typeVin : AboutCarWords.changeVin
        self.check = check
        self.onSave = onSave
        self.onDismiss = onDismiss
        _typed = State(initialValue: current ?? "")
    }

    var body: some View {
        let read = check(typed)
        Sheet(title: title, onDismiss: onDismiss) {
            Field(
                label: AboutCarWords.vinLabel,
                text: $typed,
                capitals: .characters,
                keyboard: .asciiCapable,
                help: Words.vinHelp,
                wrong: VinSheet.wrongLines[read],
                face: .code
            )
        } buttons: {
            TonalButton(text: Words.cancel, action: onDismiss)
            SolidButton(text: Words.save, enabled: read == "CanSave") { onSave(typed) }
        }
    }

    private static let wrongLines = [
        "NotAVin": Words.vinInvalid,
        "InGarage": Words.vinInGarage,
    ]
}
