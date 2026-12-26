import SwiftUI

struct FocusStage: View {
    let deck: ShownDeck
    var onSendReport: () -> Void = {}
    @Environment(\.moves) private var moves
    @State private var picked: Int?

    var body: some View {
        let shown = picked ?? deck.front
        VStack(spacing: OttoSpace.row) {
            TabView(selection: Binding(get: { shown }, set: { if $0 != shown { picked = $0 } })) {
                ForEach(Array(deck.cards.enumerated()), id: \.offset) { index, card in
                    GeometryReader { room in
                        ScrollView {
                            CallCardView(card: card, minHeight: room.size.height, onSendReport: onSendReport)
                        }
                    }
                    .tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .animation(moves ? OttoMotion.cardTurn : nil, value: shown)
            if !deck.cards.isEmpty {
                CardThumbs(cards: deck.cards, shown: shown) { picked = $0 }
            }
        }
        .padding(.horizontal, OttoSpace.edge)
        .padding(.top, OttoSpace.block)
        .frame(maxHeight: .infinity)
        .onChange(of: deck.shows) { picked = nil }
    }
}
