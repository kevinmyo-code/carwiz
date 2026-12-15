import SwiftUI

struct CallKeys: View {
    let mode: CallMode
    let over: Bool
    let onSwitch: (CallMode) -> Void
    let onHangUp: () -> Void
    let onApp: () -> Void

    var body: some View {
        VStack(spacing: OttoSpace.gutter) {
            HStack(alignment: .top, spacing: 0) {
                modeKey("Speaker", .speaker, .speaker)
                modeKey("Earpiece", .earpiece, .earpiece)
                modeKey("Chat only", .chat, .chatOnly)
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

    private func modeKey(_ label: String, _ icon: OttoIcon, _ key: CallMode) -> some View {
        CallKey(label: label, icon: icon, look: mode == key ? .selected : .plain, enabled: !over) {
            onSwitch(key)
        }
        .accessibilityAddTraits(mode == key ? .isSelected : [])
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
