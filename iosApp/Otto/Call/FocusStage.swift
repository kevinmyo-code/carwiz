import SwiftUI

struct FocusStage: View {
    let deck: ShownDeck
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var picked: Int?

    var body: some View {
        let shown = picked ?? deck.front
        VStack(spacing: OttoSpace.row) {
            GeometryReader { room in
                if deck.cards.indices.contains(shown) {
                    ScrollView {
                        CallCardView(card: deck.cards[shown], minHeight: room.size.height)
                    }
                    .id(shown)
                    .transition(.asymmetric(insertion: .opacity, removal: .identity))
                }
            }
            .animation(reduceMotion ? nil : FocusStage.fade, value: shown)
            if !deck.cards.isEmpty {
                CardThumbs(cards: deck.cards, shown: shown) { picked = $0 }
            }
        }
        .padding(.horizontal, OttoSpace.gutter)
        .padding(.top, OttoSpace.near)
        .frame(maxHeight: .infinity)
        .onChange(of: deck.shows) { picked = nil }
    }

    private static let fade = Animation.timingCurve(0.4, 0, 0.2, 1, duration: 0.3)
}
