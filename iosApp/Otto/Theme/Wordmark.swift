import SwiftUI

struct Wordmark: View {
    var body: some View {
        Image("otto_wordmark")
            .renderingMode(.template)
            .resizable()
            .aspectRatio(contentMode: .fit)
            .frame(height: OttoSize.wordmark)
            .foregroundStyle(OttoColors.ink)
            .accessibilityLabel("Otto")
    }
}
