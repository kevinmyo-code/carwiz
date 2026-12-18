import SwiftUI

struct Block<Content: View>: View {
    var head: String? = nil
    var note: String? = nil
    var spacing: CGFloat = OttoSpace.near
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let head {
                HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                    OttoText(head, .label, color: OttoColors.muted)
                        .accessibilityAddTraits(.isHeader)
                    Spacer(minLength: 0)
                    if let note {
                        OttoText(note, .small, color: OttoColors.muted)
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
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .environment(\.ottoSurface, .card)
    }
}

struct RowRule: View {
    var body: some View {
        Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
    }
}
