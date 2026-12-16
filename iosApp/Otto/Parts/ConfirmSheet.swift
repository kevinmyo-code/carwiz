import SwiftUI

struct ConfirmSheet: View {
    let title: String
    let message: String
    let action: String
    let onConfirm: () -> Void
    let onDismiss: () -> Void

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
                VStack(alignment: .leading, spacing: OttoSpace.gutter) {
                    OttoText(title, .title)
                        .accessibilityAddTraits(.isHeader)
                    OttoText(message, .lead)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .padding(OttoSpace.gutter)
                HStack(spacing: OttoSpace.row) {
                    SecondButton(text: "Cancel", action: onDismiss)
                    MainButton(text: action, action: onConfirm)
                }
                .padding([.horizontal, .bottom], OttoSpace.gutter)
            }
            .background(OttoColors.card.ignoresSafeArea(edges: .bottom))
        }
        .ignoresSafeArea(edges: .top)
        .accessibilityAddTraits(.isModal)
    }
}
