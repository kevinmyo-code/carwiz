import SwiftUI

struct TopBar<Content: View>: View {
    let onBack: () -> Void
    var ink = OttoColors.ink
    @ViewBuilder let content: Content

    var body: some View {
        HStack(spacing: 0) {
            Button(action: onBack) {
                Punched(icon: .back)
                    .foregroundStyle(ink)
                    .frame(width: OttoSize.touch, height: OttoSize.touch)
            }
            .accessibilityLabel(Words.back)
            content
        }
        .padding(.leading, OttoSize.backInset)
        .padding(.trailing, OttoSpace.edge)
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
                .lineLimit(1)
                .minimumScaleFactor(0.7)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 0)
        }
    }
}
