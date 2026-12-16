import SwiftUI

struct HomeScreen: View {
    let callLive: Bool
    let lastCall: String?
    let onCall: () -> Void
    let onSettings: () -> Void
    let onPastCalls: () -> Void

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                HStack(spacing: 0) {
                    Spacer(minLength: 0)
                    Button(action: onSettings) {
                        Punched(icon: .settings)
                            .foregroundStyle(OttoColors.ink)
                            .frame(width: OttoSize.touch, height: OttoSize.touch)
                    }
                    .accessibilityLabel("Settings")
                }
                .padding(.horizontal, OttoSpace.gutter)
                .frame(minHeight: OttoSize.topBar)
                VStack(spacing: 0) {
                    Wordmark()
                        .padding(.bottom, OttoSpace.near)
                    OttoText("Your mechanic", .label, color: OttoColors.muted)
                    LinkLine(text: "No adapter on iPhone yet")
                        .padding(.top, OttoSpace.row)
                    Color.clear.frame(height: OttoSpace.homeKey)
                    HomeCallKey(callLive: callLive, onCall: onCall)
                }
                .frame(maxWidth: .infinity)
                .padding(.top, OttoSpace.section)
                .padding(.horizontal, OttoSpace.gutter)
                Color.clear.frame(height: OttoSpace.section)
                NoCarRow()
                PastCallsRow(last: lastCall, onOpen: onPastCalls)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct HomeCallKey: View {
    let callLive: Bool
    let onCall: () -> Void

    var body: some View {
        Button(action: onCall) {
            VStack(spacing: OttoSpace.near) {
                KeyDisc(icon: .dial, look: .call, size: OttoSize.homeKey, iconSize: OttoSize.homeKeyIcon)
                OttoText(words, .heading)
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(words)
    }

    private var words: String {
        callLive ? "Return to call" : "Call Otto"
    }
}

private struct LinkLine: View {
    let text: String

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            Rectangle()
                .fill(OttoColors.ink)
                .frame(width: OttoSize.lamp, height: OttoSize.lamp)
            OttoText(text, .small, color: OttoColors.muted)
        }
    }
}

private struct NoCarRow: View {
    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText("No car yet", .heading)
                OttoText("Car scans come to iPhone in a later build. Otto can still talk you through a problem.", .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, minHeight: OttoSize.listRow - 2 * OttoSpace.row, alignment: .leading)
            .padding(.vertical, OttoSpace.row)
        }
        .padding(.horizontal, OttoSpace.gutter)
    }
}

private struct PastCallsRow: View {
    let last: String?
    let onOpen: () -> Void

    var body: some View {
        ListRow(action: onOpen) {
            Punched(icon: .history)
                .foregroundStyle(OttoColors.ink)
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText("Past calls", .heading)
                if let last {
                    OttoText(last, .small, color: OttoColors.muted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next)
                .foregroundStyle(OttoColors.muted)
        }
    }
}
