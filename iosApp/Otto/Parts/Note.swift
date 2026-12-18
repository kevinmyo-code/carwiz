import SwiftUI

struct Note: View {
    let text: String
    let line: String?

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            OttoText(text, .body)
            if let line {
                OttoText(line, .small, color: OttoColors.muted)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
        .padding(.vertical, OttoSpace.row)
    }
}
