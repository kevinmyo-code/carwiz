import SwiftUI

struct CallKeys: View {
    let shown: CallShown
    let onSwitch: (CallMode) -> Void
    let onMute: (Bool) -> Void
    let onHangUp: () -> Void
    let onApp: () -> Void

    var body: some View {
        VStack(spacing: OttoSpace.gutter) {
            HStack(alignment: .top, spacing: 0) {
                toggleKey("Mute", .mute, on: shown.showsMuted, enabled: shown.mode.spoken && !over) { onMute(!shown.muted) }
                toggleKey("Speaker", .speaker, on: shown.mode == .speaker, enabled: !over) { onSwitch(shown.speakerTap) }
                toggleKey("Chat only", .chat, on: shown.mode == .chatOnly, enabled: !over) { onSwitch(shown.chatTap) }
            }
            HStack(alignment: .top, spacing: 0) {
                Group {
                    if over {
                        Color.clear.frame(height: 0)
                    } else {
                        CallKey(label: "Photo", icon: .photo, enabled: false, action: {})
                            .accessibilityHint("Not in this build")
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.top, CallKeys.alignedToHangUp)
                CallKey(
                    label: over ? "Close" : "Hang up",
                    icon: .hangUp,
                    look: .hangUp,
                    size: OttoSize.hangUpKey,
                    iconSize: OttoSize.hangUpIcon,
                    action: onHangUp
                )
                CallKey(label: "App", icon: .app, action: onApp)
                    .padding(.top, CallKeys.alignedToHangUp)
            }
        }
    }

    private var over: Bool {
        shown.over
    }

    private func toggleKey(_ label: String, _ icon: OttoIcon, on: Bool, enabled: Bool, action: @escaping () -> Void) -> some View {
        CallKey(label: label, icon: icon, look: on ? .selected : .plain, enabled: enabled, action: action)
            .accessibilityAddTraits(on ? .isSelected : [])
    }

    private static let alignedToHangUp = (OttoSize.hangUpKey - OttoSize.callKey) / 2
}

private struct CallKey: View {
    let label: String
    let icon: OttoIcon
    var look: KeyLook = .plain
    var size: CGFloat = OttoSize.callKey
    var iconSize: CGFloat = OttoSize.callKeyIcon
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: OttoSpace.near) {
                KeyDisc(icon: icon, look: look, size: size, iconSize: iconSize, enabled: enabled)
                OttoText(label, OttoType.small.line(18), color: enabled ? OttoColors.muted : OttoColors.line)
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }
}
