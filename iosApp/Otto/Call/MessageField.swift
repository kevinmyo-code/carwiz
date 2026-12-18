import SwiftUI

struct MessageField: View {
    let onSend: (String) -> Void
    @State private var text = ""

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            TextField("Message Otto", text: $text, prompt: Text("Message Otto").foregroundStyle(OttoColors.muted))
                .fieldInput()
                .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.field))
                .submitLabel(.send)
                .onSubmit(send)
            Button(action: send) {
                KeyDisc(icon: .send, on: true, size: OttoSize.sendKey, iconSize: OttoSize.icon)
                    .opacity(ready ? 1 : KeyDisc.disabledOpacity)
            }
            .buttonStyle(.plain)
            .disabled(!ready)
            .accessibilityLabel("Send")
        }
    }

    private var words: String {
        text.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private var ready: Bool {
        !words.isEmpty
    }

    private func send() {
        guard ready else { return }
        onSend(words)
        text = ""
    }
}
