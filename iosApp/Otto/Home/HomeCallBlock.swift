import SwiftUI

struct HomeCallBlock: View {
    let callLive: Bool
    let about: String?
    let onCall: () -> Void

    var body: some View {
        Button(action: onCall) {
            DialOverWords {
                Punched(icon: .dial, size: OttoSize.dialMark)
                    .foregroundStyle(OttoColors.onCall)
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(CallWords.call(live: callLive), .hero, color: OttoColors.onCall)
                        .fixedSize(horizontal: false, vertical: true)
                    if let about {
                        OttoText(about, .body, color: OttoColors.onCall)
                            .lineLimit(1)
                            .truncationMode(.tail)
                    }
                }
                .padding([.horizontal, .bottom], OttoSize.callBlockPadding)
            }
            .background(OttoColors.call)
            .clipShape(RoundedRectangle(cornerRadius: OttoRadius.block))
            .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

private struct DialOverWords: Layout {
    private static let pastRight: CGFloat = 44
    private static let pastTop: CGFloat = 52

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let width = proposal.replacingUnspecifiedDimensions().width
        let least = max(OttoSize.callBlock, wordsHeight(subviews, width: width))
        return CGSize(width: width, height: max(least, proposal.height ?? 0))
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let words = wordsHeight(subviews, width: bounds.width)
        let dialTop = min(-DialOverWords.pastTop, bounds.height - words - OttoSize.dialMark)
        subviews[0].place(
            at: CGPoint(x: bounds.maxX + DialOverWords.pastRight, y: bounds.minY + dialTop),
            anchor: .topTrailing,
            proposal: .unspecified
        )
        subviews[1].place(
            at: CGPoint(x: bounds.minX, y: bounds.maxY),
            anchor: .bottomLeading,
            proposal: ProposedViewSize(width: bounds.width, height: words)
        )
    }

    private func wordsHeight(_ subviews: Subviews, width: CGFloat) -> CGFloat {
        subviews[1].sizeThatFits(ProposedViewSize(width: width, height: nil)).height
    }
}
