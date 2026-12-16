import SwiftUI

struct TopBar<Content: View>: View {
    let onBack: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        HStack(spacing: 0) {
            Button(action: onBack) {
                Punched(icon: .back)
                    .foregroundStyle(OttoColors.ink)
                    .frame(width: OttoSize.touch, height: OttoSize.touch)
            }
            .accessibilityLabel("Back")
            content
        }
        .padding(.leading, OttoSpace.gutter - OttoSize.backInset)
        .padding(.trailing, OttoSpace.gutter)
        .frame(minHeight: OttoSize.topBar)
    }
}

extension TopBar where Content == TopBarTitle {
    init(title: String, onBack: @escaping () -> Void) {
        self.init(onBack: onBack) {
            TopBarTitle(text: title)
        }
    }
}

struct TopBarTitle: View {
    let text: String

    var body: some View {
        HStack(spacing: 0) {
            OttoText(text, .title)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 0)
        }
    }
}
