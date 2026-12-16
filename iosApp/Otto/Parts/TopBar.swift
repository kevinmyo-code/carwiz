import SwiftUI

struct TopBar<Trailing: View>: View {
    let title: String
    let onBack: () -> Void
    @ViewBuilder var trailing: Trailing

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
            Spacer(minLength: OttoSpace.row)
            trailing
        }
        .padding(.leading, OttoSpace.gutter - OttoSize.backInset)
        .padding(.trailing, OttoSpace.gutter)
        .frame(minHeight: OttoSize.topBar)
    }
}

extension TopBar where Trailing == EmptyView {
    init(title: String, onBack: @escaping () -> Void) {
        self.init(title: title, onBack: onBack) { EmptyView() }
    }
}
