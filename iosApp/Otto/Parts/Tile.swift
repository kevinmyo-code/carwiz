import SwiftUI

struct Tile: View {
    let label: String
    let value: String
    let valueType: OttoType
    let line: String?

    var body: some View {
        TileFace {
            OttoText(label, .small, color: OttoColors.muted)
            OttoText(value, valueType)
                .padding(.top, Tile.valueGap)
            if let line {
                OttoText(line, .small)
                    .lineLimit(2)
                    .truncationMode(.tail)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, OttoSpace.lines)
            }
        }
        .accessibilityElement(children: .combine)
    }

    private static let valueGap: CGFloat = 6
}

struct TileFace<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            content
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.top, OttoSpace.gutter)
        .padding([.horizontal, .bottom], TileFace.sides)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
        .contentShape(RoundedRectangle(cornerRadius: OttoRadius.tile))
    }

    private static var sides: CGFloat { 18 }
}
