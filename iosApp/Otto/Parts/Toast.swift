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
            .transition(.toast(moves: moves))
    }
}

extension AnyTransition {
    static func toast(moves: Bool) -> AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(
            insertion: .offset(y: toastRises)
                .combined(with: .opacity)
                .animation(OttoMotion.out(OttoMotion.arrive)),
            removal: .leaving(sinks: toastSinks).animation(OttoMotion.out(OttoMotion.leave))
        )
    }

    private static let toastRises: CGFloat = 24
    private static let toastSinks: CGFloat = 8
}
