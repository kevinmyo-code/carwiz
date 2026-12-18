import SwiftUI

struct CallKeys: View {
    let shown: CallShown
    let onSwitch: (CallMode) -> Void
    let onMute: (Bool) -> Void
    let onApp: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 0) {
            toggleKey("Mute", .mute, on: shown.showsMuted, enabled: shown.mode.spoken && !shown.over) { onMute(!shown.muted) }
            toggleKey("Speaker", .speaker, on: shown.mode == .speaker, enabled: !shown.over) { onSwitch(shown.speakerTap) }
            toggleKey("Chat only", .chat, on: shown.mode == .chatOnly, enabled: !shown.over) { onSwitch(shown.chatTap) }
            Group {
                if shown.over {
                    Color.clear.frame(height: 0)
                } else {
                    CallKey(label: "Photo", icon: .photo, enabled: false, action: {})
                        .accessibilityHint("Not in this build")
                }
            }
            .frame(maxWidth: .infinity)
            CallKey(label: "App", icon: .app, action: onApp)
        }
        .padding(.horizontal, OttoSpace.gutter)
    }

    private func toggleKey(_ label: String, _ icon: OttoIcon, on: Bool, enabled: Bool, action: @escaping () -> Void) -> some View {
        CallKey(label: label, icon: icon, on: on, enabled: enabled, action: action)
            .accessibilityAddTraits(on ? .isSelected : [])
    }
}

private struct CallKey: View {
    let label: String
    let icon: OttoIcon
    var on = false
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: OttoSpace.near) {
                KeyDisc(icon: icon, on: on)
                OttoText(label, .small, color: OttoColors.onCall)
                    .lineLimit(1)
            }
            .opacity(enabled ? 1 : KeyDisc.disabledOpacity)
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }
}
