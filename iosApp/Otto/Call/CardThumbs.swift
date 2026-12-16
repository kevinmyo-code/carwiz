import SwiftUI

struct CardThumbs: View {
    let cards: [ShownCard]
    let shown: Int
    let onPick: (Int) -> Void

    var body: some View {
        GeometryReader { row in
            ScrollViewReader { scroller in
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 0) {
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
            Punched(icon: card.icon, size: Thumb.glyph)
                .foregroundStyle(picked ? OttoColors.onInk : OttoColors.ink)
                .frame(width: Thumb.square, height: Thumb.square)
                .background(picked ? OttoColors.ink : Color.clear, in: RoundedRectangle(cornerRadius: OttoRadius.control))
                .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
                .frame(width: OttoSize.touch, height: OttoSize.touch)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(card.label)
        .accessibilityAddTraits(picked ? .isSelected : [])
    }

    private static let square: CGFloat = 44
    private static let glyph: CGFloat = 22
}
