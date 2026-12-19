import SwiftUI

struct ScreenTitle: View {
    let text: String
    let line: String?
    let lamp: Color?

    init(_ text: String, line: String? = nil, lamp: Color? = nil) {
        self.text = text
        self.line = line
        self.lamp = lamp
    }

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            OttoText(text, .title)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            if let line {
                HStack(spacing: OttoSpace.near) {
                    if let lamp {
                        Lamp(color: lamp)
                    }
                    OttoText(line, .small, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, OttoSpace.section)
        .padding(.bottom, OttoSpace.apart)
    }
}
