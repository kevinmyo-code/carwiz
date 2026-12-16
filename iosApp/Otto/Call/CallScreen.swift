import SwiftUI

struct CallScreen: View {
    let shown: CallShown
    let time: String?
    var startedAt: Date? = nil
    let demoVoice: Bool
    let onLeave: () -> Void
    let onHangUp: () -> Void
    let onSwitch: (CallMode) -> Void
    let onMute: (Bool) -> Void
    let onType: (String) -> Void

    var body: some View {
        VStack(spacing: 0) {
            topBar
            if demoVoice {
                DemoVoiceTag()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, OttoSpace.gutter)
            }
            VStack(spacing: OttoSpace.row) {
                OttoText(shown.word, .state)
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.updatesFrequently)
                CallMeter(motion: shown.motion)
                if shown.focus {
                    CallCaption(caption: shown.caption)
                }
            }
            .padding(.horizontal, OttoSpace.gutter)
            .padding(.vertical, OttoSpace.section)
            if shown.focus {
                FocusStage(deck: shown.deck)
            } else {
                CallTranscript(lines: shown.lines)
            }
            if shown.typing {
                MessageField(onSend: onType)
                    .padding(.horizontal, OttoSpace.gutter)
                    .padding(.vertical, OttoSpace.near)
            }
            CallKeys(shown: shown, onSwitch: onSwitch, onMute: onMute, onHangUp: onHangUp, onApp: onLeave)
                .padding(.top, OttoSpace.gutter)
                .padding(.bottom, OttoSpace.section)
        }
        .background(OttoColors.callPage.ignoresSafeArea())
    }

    private var topBar: some View {
        HStack(spacing: 0) {
            Button(action: onLeave) {
                Punched(icon: .back)
                    .foregroundStyle(OttoColors.ink)
                    .frame(width: OttoSize.touch, height: OttoSize.touch)
            }
            .accessibilityLabel("Back")
            OttoText("Otto", .title)
            Spacer()
            CallTime(fixed: time, startedAt: startedAt)
        }
        .padding(.leading, OttoSpace.gutter - OttoSize.backInset)
        .padding(.trailing, OttoSpace.gutter)
        .frame(minHeight: OttoSize.topBar)
    }
}

private struct DemoVoiceTag: View {
    var body: some View {
        OttoText("Demo voice: this build has no backend", .label)
            .padding(.horizontal, OttoSize.tagPadding)
            .frame(minHeight: OttoSize.tag)
            .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
    }
}

private struct CallTime: View {
    let fixed: String?
    let startedAt: Date?

    var body: some View {
        if let fixed {
            OttoText(fixed, .title, color: OttoColors.muted)
        } else if let startedAt {
            TimelineView(.periodic(from: startedAt, by: 1)) { context in
                OttoText(CallTime.clock(context.date.timeIntervalSince(startedAt)), .title, color: OttoColors.muted)
            }
        }
    }

    private static func clock(_ seconds: TimeInterval) -> String {
        let whole = max(0, Int(seconds))
        return String(format: "%d:%02d", whole / 60, whole % 60)
    }
}
