import SwiftUI

struct CallKeys: View {
    let mode: CallMode
    let over: Bool
    let onSwitch: (CallMode) -> Void
    let onHangUp: () -> Void
    let onApp: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            HStack(alignment: .top, spacing: 0) {
                modeKey("Speaker", "speaker.wave.2", .speaker)
                modeKey("Earpiece", "ear", .earpiece)
                modeKey("Chat only", "bubble.left", .chatOnly)
            }
            HStack(alignment: .top, spacing: 0) {
                CallKey(label: "Photo", symbol: "camera", look: .plain, action: {})
                    .disabled(true)
                    .opacity(0.4)
                    .padding(.top, 6)
                    .accessibilityHint("Not in this build")
                CallKey(label: "Hang up", symbol: "phone", look: .hangUp, size: 76, iconSize: 32, turned: .degrees(135), action: onHangUp)
                CallKey(label: "App", symbol: "house", look: .plain, action: onApp)
                    .padding(.top, 6)
            }
        }
        .padding(.horizontal, 16)
    }

    private func modeKey(_ label: String, _ symbol: String, _ key: CallMode) -> some View {
        CallKey(label: label, symbol: symbol, look: mode == key ? .selected : .plain) {
            if !over { onSwitch(key) }
        }
        .accessibilityAddTraits(mode == key ? .isSelected : [])
    }
}

private struct CallKey: View {
    let label: String
    let symbol: String
    let look: KeyLook
    var size: CGFloat = 64
    var iconSize: CGFloat = 26
    var turned: Angle = .zero
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 8) {
                KeyDisc(symbol: symbol, look: look, size: size, iconSize: iconSize, turned: turned)
                OttoText(label, .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}
