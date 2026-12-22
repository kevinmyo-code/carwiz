import SwiftUI

struct FormTopBar: View {
    let title: String
    let line: String
    let onBack: () -> Void

    var body: some View {
        TopBar(onBack: onBack) {
            VStack(alignment: .leading, spacing: 0) {
                OttoText(title, .heading)
                    .accessibilityAddTraits(.isHeader)
                OttoText(line, .small, color: OttoColors.muted)
            }
            .padding(.leading, OttoSpace.tight)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

struct FormHeadline: View {
    let text: String

    var body: some View {
        OttoText(text, .state)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityAddTraits(.isHeader)
            .padding(.horizontal, OttoSpace.row)
            .padding(.bottom, OttoSpace.near)
    }
}
