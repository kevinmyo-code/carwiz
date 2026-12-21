import SwiftUI

struct CallKeys: View {
    let shown: CallShown
    let onSwitch: (CallMode) -> Void
    let onChat: (Bool) -> Void
    let onMute: (Bool) -> Void
    let onPhoto: (@escaping () async throws -> Data) -> Void
    let onApp: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 0) {
            toggleKey(Words.callMute, .mute, on: shown.showsMuted, enabled: shown.mode.spoken && !shown.over) { onMute(!shown.muted) }
            toggleKey(Words.audioModeSpeaker, .speaker, on: shown.mode == .speaker, enabled: !shown.over) { onSwitch(shown.speakerTap) }
            toggleKey(Words.callChat, .chat, on: shown.chatShown, enabled: !shown.over) {
                switch shown.chatTap {
                case .voice(let mode): onSwitch(mode)
                case .chat(let open): onChat(open)
                }
            }
            Group {
                if shown.over {
                    Color.clear.frame(height: 0)
                } else {
                    PhotoKey(onChosen: onPhoto)
                }
            }
            .frame(maxWidth: .infinity)
            CallKey(label: Words.callApp, icon: .app, action: onApp)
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
            CallKeyFace(label: label, icon: icon, on: on)
                .opacity(enabled ? 1 : KeyDisc.disabledOpacity)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }
}

struct CallKeyFace: View {
    let label: String
    let icon: OttoIcon
    var on = false

    var body: some View {
        VStack(spacing: OttoSpace.near) {
            KeyDisc(icon: icon, on: on)
            OttoText(label, .small, color: OttoColors.onCall)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity)
    }
}
