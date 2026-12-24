import SwiftUI

enum BlockTone {
    case plain
    case otto
}

struct Block<Content: View>: View {
    var head: String? = nil
    var note: String? = nil
    var spacing: CGFloat = OttoSpace.near
    var tone: BlockTone = .plain
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let head {
                HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                    OttoText(head, .label, color: tone.head)
                        .accessibilityAddTraits(.isHeader)
                    Spacer(minLength: 0)
                    if let note {
                        OttoText(note, .small, color: tone.head)
                    }
                }
                .padding(.bottom, OttoSpace.tight)
            }
            VStack(alignment: .leading, spacing: spacing) {
                content
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(OttoSpace.block)
        .background(tone.fill, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .environment(\.ottoSurface, .card)
    }
}

private extension BlockTone {
    var fill: Color {
        switch self {
        case .plain: OttoColors.card
        case .otto: OttoColors.call
        }
    }

    var head: Color {
        switch self {
        case .plain: OttoColors.muted
        case .otto: OttoColors.onCall
        }
    }
}

struct RowRule: View {
    var color = OttoColors.quiet

    var body: some View {
        Rectangle().fill(color).frame(height: OttoStroke.rule)
    }
}
