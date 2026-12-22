import SwiftUI

private struct LineRise: ViewModifier {
    let up: Bool

    func body(content: Content) -> some View {
        OpeningRow(share: up ? 1 : 0) {
            content
        }
        .offset(y: up ? 0 : LineRise.from)
        .opacity(up ? 1 : 0)
    }

    private static let from: CGFloat = 16
}

private struct OpeningRow: Layout {
    var share: CGFloat

    var animatableData: CGFloat {
        get { share }
        set { share = newValue }
    }

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let whole = subviews.first?.sizeThatFits(proposal) ?? .zero
        return CGSize(width: whole.width, height: whole.height * share)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        subviews.first?.place(at: CGPoint(x: bounds.minX, y: bounds.maxY), anchor: .bottomLeading, proposal: ProposedViewSize(width: proposal.width, height: nil))
    }
}

extension View {
    func risesAsNewLine(when moves: Bool) -> some View {
        modifier(Arrives(with: moves ? OttoMotion.out(OttoMotion.arrive) : nil, from: LineRise(up: false), to: LineRise(up: true)))
    }
}
