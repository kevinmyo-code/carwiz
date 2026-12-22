import SwiftUI

struct PageStack: View {
    let page: PageVisit
    let onGo: (AppScreen) -> Void
    @Environment(\.moves) private var moves

    var body: some View {
        ZStack {
            ForEach([page]) { page in
                AppPage(screen: page.screen, onGo: onGo, onBack: { goBack(from: page.screen) })
                    .transition(PageStack.change(page.turn, moves: moves))
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private func goBack(from screen: AppScreen) {
        guard let back = screen.back else { return }
        onGo(back)
    }

    private static func change(_ turn: PageVisit.Turn, moves: Bool) -> AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(
            insertion: .offset(x: turn == .forward ? slide : -slide)
                .combined(with: .opacity)
                .animation(OttoMotion.out(OttoMotion.arrive).delay(OttoMotion.pageArriveAfter)),
            removal: .leaving().animation(.linear(duration: OttoMotion.pageLeave))
        )
    }

    private static let slide: CGFloat = 32
}
