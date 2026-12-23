import SwiftUI

struct PageStack: View {
    let page: PageVisit
    let onGo: (AppScreen) -> Void
    @State private var onScreen = false
    @State private var homePlace = ScrollPlace()

    var body: some View {
        ZStack {
            ForEach([page]) { page in
                AppPage(screen: page.screen, homePlace: homePlace, onGo: onGo, onBack: { goBack(from: page.screen) })
                    .modifier(PageMotion(turn: page.turn, arrives: onScreen))
            }
        }
        .onAppear { onScreen = true }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private func goBack(from screen: AppScreen) {
        guard let back = screen.back else { return }
        onGo(back)
    }
}

struct PageMotion: ViewModifier {
    let turn: PageVisit.Turn
    let arrives: Bool
    @Environment(\.moves) private var moves

    func body(content: Content) -> some View {
        content
            .slidesIn(x: turn == .forward ? PageMotion.slide : -PageMotion.slide, with: moves && arrives ? PageMotion.arrival : nil)
            .transition(moves ? PageMotion.departure : .identity)
    }

    private static let arrival = OttoMotion.out(OttoMotion.arrive).delay(OttoMotion.pageArriveAfter)
    private static let departure = AnyTransition.asymmetric(
        insertion: .identity,
        removal: .leaving().animation(.linear(duration: OttoMotion.pageLeave))
    )
    private static let slide: CGFloat = 32
}
