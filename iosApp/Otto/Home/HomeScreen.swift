import SwiftUI

struct HomeScreen: View {
    let callLive: Bool
    let onCall: () -> Void

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                Color.clear.frame(height: 64)
                VStack(spacing: 0) {
                    OttoText("Otto", .display)
                    OttoText("Your mechanic", .label, color: OttoColors.muted)
                    HStack(spacing: 8) {
                        Rectangle().strokeBorder(OttoColors.muted, lineWidth: 1.5).frame(width: 10, height: 10)
                        OttoText("No adapter on iPhone yet", .small, color: OttoColors.muted)
                    }
                    .padding(.top, 12)
                    Color.clear.frame(height: 32)
                    Button(action: onCall) {
                        VStack(spacing: 8) {
                            KeyDisc(symbol: "phone", look: .call, size: 104, iconSize: 44)
                            OttoText(callLive ? "Return to call" : "Call Otto", .heading)
                        }
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(callLive ? "Return to call" : "Call Otto")
                }
                .frame(maxWidth: .infinity)
                .padding(.top, 24)
                .padding(.horizontal, 16)
                Color.clear.frame(height: 24)
                NoCarRow()
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct NoCarRow: View {
    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: 1)
            VStack(alignment: .leading, spacing: 2) {
                OttoText("No car yet", .heading)
                OttoText("Car scans come to iPhone in a later build. Otto can still talk you through a problem.", .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, minHeight: 76, alignment: .leading)
            .padding(.vertical, 12)
        }
        .padding(.horizontal, 16)
    }
}
