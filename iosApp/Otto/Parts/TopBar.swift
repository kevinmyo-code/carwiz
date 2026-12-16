import SwiftUI

struct TopBar: View {
    let title: String
    let onBack: () -> Void

    var body: some View {
        HStack(spacing: 0) {
            Button(action: onBack) {
                Punched(icon: .back)
                    .foregroundStyle(OttoColors.ink)
                    .frame(width: OttoSize.touch, height: OttoSize.touch)
            }
            .accessibilityLabel("Back")
            OttoText(title, .title)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 0)
        }
        .padding(.leading, OttoSpace.gutter - OttoSize.backInset)
        .padding(.trailing, OttoSpace.gutter)
        .frame(minHeight: OttoSize.topBar)
    }
}
