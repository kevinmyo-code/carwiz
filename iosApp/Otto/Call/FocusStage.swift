import SwiftUI

struct FocusStage: View {
    let deck: ShownDeck
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var picked: Int?

    var body: some View {
        let shown = picked ?? deck.front
        VStack(spacing: OttoSpace.row) {
            TabView(selection: Binding(get: { shown }, set: { if $0 != shown { picked = $0 } })) {
                ForEach(Array(deck.cards.enumerated()), id: \.offset) { index, card in
                    GeometryReader { room in
                        ScrollView {
                            CallCardView(card: card, minHeight: room.size.height)
                        }
                    }
                    .tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .animation(reduceMotion ? nil : FocusStage.turn, value: shown)
            if !deck.cards.isEmpty {
                CardThumbs(cards: deck.cards, shown: shown) { picked = $0 }
            }
        }
        .padding(.horizontal, OttoSpace.edge)
        .padding(.top, OttoSpace.block)
        .frame(maxHeight: .infinity)
        .onChange(of: deck.shows) { picked = nil }
    }

    private static let turn = Animation.timingCurve(0.4, 0, 0.2, 1, duration: 0.3)
}
