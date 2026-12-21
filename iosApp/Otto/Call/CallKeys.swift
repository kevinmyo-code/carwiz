import OttoShared
import SwiftUI

struct CallKeys: View {
    let shown: CallShown
    let onSwitch: (AudioMode) -> Void
    let onChat: (Bool) -> Void
    let onMute: (Bool) -> Void
    let onPhoto: (@escaping () async throws -> Data) -> Void
    let onApp: () -> Void

    var body: some View {
        let controls = shown.controls
        HStack(alignment: .top, spacing: 0) {
            toggleKey(Words.callMute, .mute, on: controls.showsMuted, enabled: controls.mode.spoken && !shown.over) { onMute(!controls.muted) }
            toggleKey(Words.audioModeSpeaker, .speaker, on: controls.mode == AudioMode.speaker, enabled: !shown.over) { onSwitch(controls.speakerTap) }
                .accessibilityHint(controls.resumesOnTap ? Words.callResume : "")
            toggleKey(Words.callChat, .chat, on: controls.chatShown, enabled: !shown.over) {
                let tap = controls.chatTap
                if let voice = tap as? SwitchToVoice {
                    onSwitch(voice.mode)
                } else if let chat = tap as? ShowChat {
                    onChat(chat.open)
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
