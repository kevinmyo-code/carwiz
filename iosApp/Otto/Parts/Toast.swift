import SwiftUI

struct Toast: View {
    let text: String
    let key: Int64
    let shownFor: Double
    let onGone: () -> Void
    @Environment(\.moves) private var moves

    var body: some View {
        OttoText(text, .strong, color: OttoColors.onInk)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity)
            .padding(.vertical, OttoSpace.gutter)
            .padding(.horizontal, OttoSpace.block)
            .background(OttoColors.ink, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
            .padding(.horizontal, OttoSpace.edge)
            .padding(.bottom, OttoSpace.section)
            .task(id: key) {
                AccessibilityNotification.Announcement(text).post()
                try? await Task.sleep(for: .seconds(shownFor + (moves ? OttoMotion.arrive : 0)))
                if !Task.isCancelled {
                    onGone()
                }
            }
            .modifier(ToastMotion())
    }
}

struct ToastMotion: ViewModifier {
    @Environment(\.moves) private var moves

    func body(content: Content) -> some View {
        content
            .slidesIn(y: ToastMotion.rises, with: moves ? OttoMotion.out(OttoMotion.arrive) : nil)
            .transition(moves ? ToastMotion.departure : .identity)
    }

    private static let departure = AnyTransition.asymmetric(
        insertion: .identity,
        removal: .leaving(sinks: sinks).animation(OttoMotion.out(OttoMotion.leave))
    )
    private static let rises: CGFloat = 24
    private static let sinks: CGFloat = 8
}
