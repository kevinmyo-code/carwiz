import SwiftUI

struct Leaving: ViewModifier {
    let gone: Bool
    var sinks: CGFloat = 0
    var freesItsSpace = false

    func body(content: Content) -> some View {
        SpaceHeld(freed: gone && freesItsSpace) {
            content
        }
        .opacity(gone ? 0 : 1)
        .offset(y: gone ? sinks : 0)
        .allowsHitTesting(!gone)
        .accessibilityHidden(gone)
    }
}

private struct SpaceHeld: Layout {
    let freed: Bool

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let whole = subviews.first?.sizeThatFits(proposal) ?? .zero
        return freed ? CGSize(width: whole.width, height: 0) : whole
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        subviews.first?.place(at: bounds.origin, proposal: proposal)
    }
}

extension AnyTransition {
    static func leaving(sinks: CGFloat = 0, freesItsSpace: Bool = false) -> AnyTransition {
        .modifier(
            active: Leaving(gone: true, sinks: sinks, freesItsSpace: freesItsSpace),
            identity: Leaving(gone: false, sinks: sinks, freesItsSpace: freesItsSpace)
        )
    }
}
