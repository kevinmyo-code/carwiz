import SwiftUI

struct ChatLine: View {
    let fromUser: Bool
    let speaker: String
    let text: String

    var body: some View {
        AtMostOfRow(fraction: ChatLine.widest, trailing: fromUser) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(speaker, .small, color: OttoColors.muted)
                OttoText(text, fromUser ? .lead : .speech)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .padding(.top, OttoSpace.row)
            .padding(.horizontal, ChatLine.sides)
            .padding(.bottom, ChatLine.below)
            .background(fromUser ? OttoColors.sunk : OttoColors.card, in: shape)
        }
        .accessibilityElement(children: .combine)
    }

    private var shape: UnevenRoundedRectangle {
        let tile = OttoRadius.tile
        return UnevenRoundedRectangle(
            topLeadingRadius: tile,
            bottomLeadingRadius: fromUser ? tile : ChatLine.tucked,
            bottomTrailingRadius: fromUser ? ChatLine.tucked : tile,
            topTrailingRadius: tile
        )
    }

    private static let widest: CGFloat = 0.8
    private static let tucked: CGFloat = 6
    private static let sides: CGFloat = 18
    private static let below: CGFloat = 14
}

private struct AtMostOfRow: Layout {
    let fraction: CGFloat
    let trailing: Bool

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let row = proposal.width ?? 0
        let shown = subviews.first?.sizeThatFits(ProposedViewSize(width: row * fraction, height: nil)) ?? .zero
        return CGSize(width: row, height: shown.height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        guard let bubble = subviews.first else { return }
        let offer = ProposedViewSize(width: bounds.width * fraction, height: nil)
        let shown = bubble.sizeThatFits(offer)
        let x = trailing ? bounds.maxX - shown.width : bounds.minX
        bubble.place(at: CGPoint(x: x, y: bounds.minY), proposal: ProposedViewSize(shown))
    }
}
