import SwiftUI

struct CallScreen: View {
    let shown: CallShown
    let time: String?
    var startedAt: Date? = nil
    let demoVoice: Bool
    let onLeave: () -> Void
    let onHangUp: () -> Void
    let onSwitch: (CallMode) -> Void
    let onType: (String) -> Void

    var body: some View {
        VStack(spacing: 0) {
            topBar
            if demoVoice {
                OttoText("Demo voice: this build has no backend", .label)
                    .padding(.horizontal, 8)
                    .frame(height: 24)
                    .overlay(RoundedRectangle(cornerRadius: 2).strokeBorder(OttoColors.line, lineWidth: 1.5))
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 16)
            }
            VStack(spacing: 12) {
                OttoText(shown.word, .state)
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.updatesFrequently)
                CallMeter(motion: shown.motion)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 24)
            CallTranscript(lines: shown.lines)
            if shown.mode == .chatOnly {
                MessageField(onSend: onType)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
            }
            CallKeys(mode: shown.mode, over: shown.over, onSwitch: onSwitch, onHangUp: onHangUp, onApp: onLeave)
                .padding(.top, 16)
                .padding(.bottom, 24)
        }
        .background(OttoColors.callPage.ignoresSafeArea())
    }

    private var topBar: some View {
        HStack(spacing: 4) {
            Button(action: onLeave) {
                Image(systemName: "arrow.left")
                    .font(.system(size: 22, weight: .regular))
                    .foregroundStyle(OttoColors.ink)
                    .frame(width: 48, height: 48)
            }
            .accessibilityLabel("Back")
            OttoText("Otto", .title)
            Spacer()
            CallTime(fixed: time, startedAt: startedAt)
        }
        .padding(.leading, 4)
        .padding(.trailing, 16)
        .frame(minHeight: 64)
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

private struct CallTranscript: View {
    let lines: [CallShown.Line]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                ForEach(lines) { line in
                    VStack(alignment: .leading, spacing: 4) {
                        OttoText(line.fromOtto ? "Otto" : "You", .label, color: OttoColors.muted)
                        if line.fromOtto {
                            OttoText(line.text, .speech)
                        } else {
                            OttoText(line.text, .lead, color: OttoColors.muted)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .padding(.horizontal, 16)
        }
        .defaultScrollAnchor(.bottom)
        .mask {
            VStack(spacing: 0) {
                LinearGradient(colors: [.clear, .black], startPoint: .top, endPoint: .bottom).frame(height: 24)
                Color.black
            }
        }
        .frame(maxHeight: .infinity)
    }
}

private struct MessageField: View {
    let onSend: (String) -> Void
    @State private var text = ""

    var body: some View {
        HStack(spacing: 8) {
            TextField("Message Otto", text: $text)
                .font(.custom(OttoType.lead.font, fixedSize: OttoType.lead.size))
                .foregroundStyle(OttoColors.ink)
                .padding(.horizontal, 16)
                .frame(height: 56)
                .overlay(RoundedRectangle(cornerRadius: 2).strokeBorder(OttoColors.line, lineWidth: 1.5))
                .submitLabel(.send)
                .onSubmit(send)
            Button(action: send) {
                KeyDisc(symbol: "arrow.up", look: .selected, size: 56, iconSize: 24)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Send")
        }
    }

    private func send() {
        let words = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !words.isEmpty else { return }
        onSend(words)
        text = ""
    }
}
