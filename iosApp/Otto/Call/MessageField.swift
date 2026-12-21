import OttoShared
import SwiftUI

struct MessageField: View {
    let onSend: (String) -> Void
    @State private var text = ""

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            TextField(Words.callMessage, text: $text, prompt: Text(Words.callMessage).foregroundStyle(OttoColors.muted))
                .fieldInput()
                .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.field))
                .submitLabel(.send)
                .onSubmit(send)
                .onChange(of: text) { _, typed in
                    let capped = TypedMessage.shared.capped(text: typed)
                    if capped != typed { text = capped }
                }
            Button(action: send) {
                KeyDisc(icon: .send, on: true, size: OttoSize.sendKey, iconSize: OttoSize.icon)
                    .opacity(ready ? 1 : KeyDisc.disabledOpacity)
            }
            .buttonStyle(.plain)
            .disabled(!ready)
            .accessibilityLabel(Words.send)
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
