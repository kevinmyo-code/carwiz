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
    let onPhoto: (PhotoSource) -> Void
    var photoTrouble: PhotoTrouble? = nil
    var mic = MicAccess.allowed
    var onOpenSettings: () -> Void = {}

    var body: some View {
        VStack(spacing: 0) {
            Group {
                TopBar(onBack: onLeave, ink: OttoColors.onCall) {
                    CallTitle(car: car, time: time, startedAt: startedAt)
                }
                if demoVoice {
                    DemoVoiceTag()
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.horizontal, OttoSpace.section)
                }
            }
            .modifier(FadesWithCall())
            stateBlock
                .zIndex(1)
            Group {
                notices
                stage
                keys
            }
            .modifier(FadesWithCall())
        }
        .background(OttoColors.callPage.ignoresSafeArea())
    }

    @ViewBuilder
    private var notices: some View {
        if let stopped = shown.stopped {
            Banner(title: CallWords.cantTalk, line: stopped) { EmptyView() }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.gutter)
        }
        if let broken = shown.broken {
            Banner(title: CallWords.broken(broken), line: CallWords.brokenLine(broken)) { EmptyView() }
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
    }

    @ViewBuilder
    private var stage: some View {
        if shown.controls.focus {
            FocusStage(deck: shown.deck, onSendReport: sendReport)
        } else {
            CallTranscript(lines: shown.lines, pages: shown.deck.webPages)
        }
    }

    @ViewBuilder
    private var keys: some View {
        if !shown.controls.focus, let report = shown.deck.openReport {
            CallCardView(card: .report(report), onSendReport: sendReport)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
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

    private func sendReport() {
        onType(ShownReport.sendWords)
    }

    private var stateBlock: some View {
        VStack(alignment: .leading, spacing: CallScreen.meterGap) {
            StateRow(word: shown.word, thinking: shown.motion == .thinking)
            CallMeter(motion: shown.motion)
                .modifier(FadesWithCall())
            if let hint = shown.holdHint {
                OttoText(hint, .small, color: OttoColors.onCall)
                    .modifier(FadesWithCall())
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
                OttoText([Words.callRole, car].compactMap { $0 }.joined(separator: " · "), .small, color: OttoColors.onCall)
                    .lineLimit(2)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 0)
            CallClock(fixed: time, startedAt: startedAt) { clock in
                if let clock {
                    OttoText(clock, .subtitle, color: OttoColors.onCall)
                        .fixedSize()
                }
            }
        }
    }
}

private struct DemoVoiceTag: View {
    var body: some View {
        Chip(text: Words.callDemoVoice, tone: .neutral)
    }
}
