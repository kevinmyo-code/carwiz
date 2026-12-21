import OttoShared
import SwiftUI

struct CallScreen: View {
    let shown: CallShown
    let car: String?
    let time: String?
    var startedAt: Date? = nil
    let demoVoice: Bool
    let onLeave: () -> Void
    let onHangUp: () -> Void
    let onSwitch: (AudioMode) -> Void
    let onChat: (Bool) -> Void
    let onMute: (Bool) -> Void
    let onType: (String) -> Void
    let onPhoto: (@escaping () async throws -> Data) -> Void
    var photoTrouble: PhotoTrouble? = nil
    var mic = MicAccess.allowed
    var onOpenSettings: () -> Void = {}

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onLeave, ink: OttoColors.onCall) {
                CallTitle(car: car, time: time, startedAt: startedAt)
            }
            if demoVoice {
                DemoVoiceTag()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, OttoSpace.section)
            }
            stateBlock
            if let stopped = shown.stopped {
                Banner(title: CallWords.cantTalk, line: stopped) { EmptyView() }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.gutter)
            }
            if mic != .allowed {
                MicNotice(access: mic, onOpenSettings: onOpenSettings)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.gutter)
            }
            if shown.bluetoothInSettings {
                BluetoothNotice(onOpenSettings: onOpenSettings)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.gutter)
            }
            if let photoTrouble {
                Banner(title: CallWords.photoTrouble(photoTrouble), line: nil) { EmptyView() }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.gutter)
            }
            if shown.controls.focus {
                FocusStage(deck: shown.deck)
            } else {
                CallTranscript(lines: shown.lines)
            }
            if shown.controls.typing {
                MessageField(onSend: onType)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.vertical, OttoSpace.near)
            }
            CallKeys(shown: shown, onSwitch: onSwitch, onChat: onChat, onMute: onMute, onPhoto: onPhoto, onApp: onLeave)
                .padding(.top, OttoSpace.gutter)
            HangUpPill(label: shown.over ? Words.close : Words.hangUp, action: onHangUp)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, CallScreen.pillGap)
                .padding(.bottom, CallScreen.pillFoot)
        }
        .background(OttoColors.callPage.ignoresSafeArea())
    }

    private var stateBlock: some View {
        VStack(alignment: .leading, spacing: CallScreen.meterGap) {
            OttoText(shown.word, .hero, color: OttoColors.onCall)
                .accessibilityAddTraits(.updatesFrequently)
            CallMeter(motion: shown.motion)
            if let hint = shown.holdHint {
                OttoText(hint, .small, color: OttoColors.onCall)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, OttoSpace.section)
        .padding(.top, OttoSpace.gutter)
    }

    private static let meterGap: CGFloat = 18
    private static let pillGap: CGFloat = 18
    private static let pillFoot: CGFloat = 14
}

private struct CallTitle: View {
    let car: String?
    let time: String?
    let startedAt: Date?

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            VStack(alignment: .leading, spacing: 0) {
                OttoText(Words.callTitle, .subtitle, color: OttoColors.onCall)
                    .accessibilityAddTraits(.isHeader)
                if let car {
                    OttoText(car, .small, color: OttoColors.onCall)
                        .lineLimit(1)
                        .truncationMode(.tail)
                }
            }
            Spacer(minLength: 0)
            CallTime(fixed: time, startedAt: startedAt)
        }
    }
}

private struct DemoVoiceTag: View {
    var body: some View {
        Chip(text: Words.callDemoVoice, tone: .neutral)
    }
}

private struct CallTime: View {
    let fixed: String?
    let startedAt: Date?

    var body: some View {
        if let fixed {
            OttoText(fixed, .subtitle, color: OttoColors.onCall)
        } else if let startedAt {
            TimelineView(.periodic(from: startedAt, by: 1)) { context in
                OttoText(CallTime.clock(context.date.timeIntervalSince(startedAt)), .subtitle, color: OttoColors.onCall)
            }
        }
    }

    private static func clock(_ seconds: TimeInterval) -> String {
        let whole = max(0, Int(seconds))
        return String(format: "%d:%02d", whole / 60, whole % 60)
    }
}
