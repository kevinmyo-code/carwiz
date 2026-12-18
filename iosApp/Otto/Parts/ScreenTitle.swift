import SwiftUI

struct ScreenTitle: View {
    let text: String
    let line: String?

    init(_ text: String, line: String? = nil) {
        self.text = text
        self.line = line
    }

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            OttoText(text, .title)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            if let line {
                OttoText(line, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, OttoSpace.section)
        .padding(.bottom, OttoSpace.apart)
    }
}
