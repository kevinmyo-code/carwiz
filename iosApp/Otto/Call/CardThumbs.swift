import SwiftUI

struct CardThumbs: View {
    let cards: [ShownCard]
    let shown: Int
    let onPick: (Int) -> Void

    var body: some View {
        GeometryReader { row in
            ScrollViewReader { scroller in
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: OttoSpace.tight) {
                        ForEach(Array(cards.enumerated()), id: \.offset) { index, card in
                            Thumb(card: card, picked: index == shown) { onPick(index) }
                                .id(index)
                        }
                    }
                    .frame(minWidth: row.size.width)
                }
                .onAppear { scroller.scrollTo(shown, anchor: .center) }
                .onChange(of: shown) { withAnimation { scroller.scrollTo(shown, anchor: .center) } }
            }
        }
        .frame(height: OttoSize.touch)
        .accessibilityElement(children: .contain)
    }
}

private struct Thumb: View {
    let card: ShownCard
    let picked: Bool
    let onPick: () -> Void

    var body: some View {
        Button(action: onPick) {
            Punched(icon: card.icon, size: OttoSize.cardDotIcon)
                .foregroundStyle(picked ? OttoColors.onInk : OttoColors.ink)
                .frame(width: OttoSize.cardDot, height: OttoSize.cardDot)
                .background(picked ? OttoColors.ink : OttoColors.card, in: Circle())
                .frame(width: OttoSize.touch, height: OttoSize.touch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(card.label)
        .accessibilityAddTraits(picked ? .isSelected : [])
    }
}
