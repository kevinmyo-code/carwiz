import SwiftUI

struct Sheet<Content: View, Buttons: View>: View {
    let title: String
    var label: String?
    let onDismiss: () -> Void
    @ViewBuilder let content: Content
    @ViewBuilder let buttons: Buttons

    var body: some View {
        VStack(spacing: 0) {
            OttoColors.scrim
                .contentShape(Rectangle())
                .onTapGesture(perform: onDismiss)
                .accessibilityLabel(Words.closeSheet)
                .accessibilityAddTraits(.isButton)
                .accessibilitySortPriority(-1)
            VStack(alignment: .leading, spacing: OttoSpace.gutter) {
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.gutter) {
                        VStack(alignment: .leading, spacing: OttoSpace.lines) {
                            if let label {
                                OttoText(label, .label, color: OttoColors.muted)
                            }
                            OttoText(title, .title)
                                .fixedSize(horizontal: false, vertical: true)
                                .accessibilityAddTraits(.isHeader)
                        }
                        content
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .fixedSize(horizontal: false, vertical: true)
                HStack(spacing: OttoSpace.apart) {
                    buttons
                }
                .environment(\.footButtons, true)
            }
            .padding(OttoSpace.block)
            .background(
                UnevenRoundedRectangle(topLeadingRadius: OttoRadius.block, topTrailingRadius: OttoRadius.block)
                    .fill(OttoColors.card)
                    .ignoresSafeArea(edges: .bottom)
            )
            .environment(\.ottoSurface, .card)
        }
        .ignoresSafeArea(edges: .top)
        .accessibilityAddTraits(.isModal)
    }
}
