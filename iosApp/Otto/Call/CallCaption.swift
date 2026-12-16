import SwiftUI

struct CallCaption: View {
    let caption: CallShown.Caption?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var showing = false

    var body: some View {
        HStack(alignment: .top, spacing: OttoSpace.near) {
            if let caption {
                words(caption)
            }
        }
        .frame(maxWidth: .infinity, minHeight: CallCaption.floor, alignment: .top)
        .opacity(showing ? 1 : 0)
        .accessibilityHidden(!showing)
        .task(id: caption) { await show(caption) }
    }

    @ViewBuilder
    private func words(_ caption: CallShown.Caption) -> some View {
        if caption.fromOtto {
            OttoText(caption.text, .speech)
                .multilineTextAlignment(.center)
                .lineLimit(CallCaption.lines)
        } else {
            OttoText("You", .label, color: OttoColors.muted)
            OttoText(caption.text, OttoType.lead.line(30), color: OttoColors.muted)
                .lineLimit(CallCaption.lines)
        }
    }

    private func show(_ caption: CallShown.Caption?) async {
        guard let caption else {
            fade(to: false, over: CallCaption.fadeOut)
            return
        }
        fade(to: true, over: CallCaption.fadeIn)
        try? await Task.sleep(for: .seconds(caption.holds))
        guard !Task.isCancelled else { return }
        fade(to: false, over: CallCaption.fadeOut)
    }

    private func fade(to shown: Bool, over seconds: Double) {
        withAnimation(reduceMotion ? nil : .timingCurve(0.4, 0, 0.2, 1, duration: seconds)) {
            showing = shown
        }
    }

    private static let floor: CGFloat = 60
    private static let lines = 2
    private static let fadeIn = 0.25
    private static let fadeOut = 0.6
}
