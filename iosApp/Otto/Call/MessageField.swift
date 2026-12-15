import SwiftUI

struct MessageField: View {
    let onSend: (String) -> Void
    @State private var text = ""
    @FocusState private var focused: Bool

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            TextField("Message Otto", text: $text, prompt: Text("Message Otto").foregroundStyle(OttoColors.muted))
                .font(OttoType.lead.face)
                .foregroundStyle(OttoColors.ink)
                .tint(OttoColors.ink)
                .focused($focused)
                .padding(.horizontal, OttoSpace.gutter)
                .frame(minHeight: OttoSize.field)
                .overlay(
                    RoundedRectangle(cornerRadius: OttoRadius.control)
                        .strokeBorder(focused ? OttoColors.ink : OttoColors.line, lineWidth: OttoStroke.control)
                )
                .submitLabel(.send)
                .onSubmit(send)
            Button(action: send) {
                KeyDisc(icon: .send, look: .plain, size: OttoSize.sendKey, iconSize: OttoSize.icon, enabled: ready)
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
