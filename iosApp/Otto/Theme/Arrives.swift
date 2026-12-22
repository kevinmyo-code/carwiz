import SwiftUI

struct Arrives<Stage: ViewModifier>: ViewModifier {
    let animation: Animation?
    let before: Stage
    let after: Stage
    let onArrived: () -> Void
    @State private var arrived: Bool

    init(with animation: Animation?, from before: Stage, to after: Stage, onArrived: @escaping () -> Void = {}) {
        self.animation = animation
        self.before = before
        self.after = after
        self.onArrived = onArrived
        _arrived = State(initialValue: animation == nil)
    }

    func body(content: Content) -> some View {
        content
            .modifier(arrived ? after : before)
            .onAppear(perform: arrive)
    }

    private func arrive() {
        guard !arrived, let animation else {
            onArrived()
            return
        }
        withAnimation(animation) {
            arrived = true
        } completion: {
            onArrived()
        }
    }
}

struct Away: ViewModifier {
    let by: CGSize?

    func body(content: Content) -> some View {
        content
            .offset(by ?? .zero)
            .opacity(by == nil ? 1 : 0)
    }
}

extension View {
    func slidesIn(x: CGFloat = 0, y: CGFloat = 0, with animation: Animation?) -> some View {
        modifier(Arrives(with: animation, from: Away(by: CGSize(width: x, height: y)), to: Away(by: nil)))
    }
}
