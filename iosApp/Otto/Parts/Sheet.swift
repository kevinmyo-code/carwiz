import SwiftUI

struct Sheet<Content: View, Buttons: View>: View {
    let title: String
    let onDismiss: () -> Void
    @ViewBuilder let content: Content
    @ViewBuilder let buttons: Buttons

    var body: some View {
        VStack(spacing: 0) {
            OttoColors.scrim
                .contentShape(Rectangle())
                .onTapGesture(perform: onDismiss)
                .accessibilityLabel("Close sheet")
                .accessibilityAddTraits(.isButton)
                .accessibilitySortPriority(-1)
            VStack(alignment: .leading, spacing: 0) {
                Rectangle().fill(OttoColors.bezel).frame(height: OttoStroke.sheet)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.gutter) {
                        OttoText(title, .title)
                            .accessibilityAddTraits(.isHeader)
                        content
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(OttoSpace.gutter)
                }
                .fixedSize(horizontal: false, vertical: true)
                HStack(spacing: OttoSpace.row) {
                    buttons
                }
                .padding([.horizontal, .bottom], OttoSpace.gutter)
            }
            .background(OttoColors.card.ignoresSafeArea(edges: .bottom))
        }
        .ignoresSafeArea(edges: .top)
        .accessibilityAddTraits(.isModal)
    }
}
