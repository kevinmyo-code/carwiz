import SwiftUI

struct PageStack: View {
    let page: PageVisit
    let onGo: (AppScreen) -> Void
    @Environment(\.moves) private var moves
    @State private var onScreen = false

    var body: some View {
        ZStack {
            ForEach([page]) { page in
                AppPage(screen: page.screen, onGo: onGo, onBack: { goBack(from: page.screen) })
                    .slidesIn(x: page.turn == .forward ? PageStack.slide : -PageStack.slide, with: moves && onScreen ? PageStack.arrival : nil)
                    .transition(moves ? PageStack.departure : .identity)
            }
        }
        .onAppear { onScreen = true }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private func goBack(from screen: AppScreen) {
        guard let back = screen.back else { return }
        onGo(back)
    }

    private static let arrival = OttoMotion.out(OttoMotion.arrive).delay(OttoMotion.pageArriveAfter)
    private static let departure = AnyTransition.asymmetric(
        insertion: .identity,
        removal: .leaving().animation(.linear(duration: OttoMotion.pageLeave))
    )
    private static let slide: CGFloat = 32
}
