import SwiftUI

struct Banner<Actions: View>: View {
    let title: String
    let line: String?
    @ViewBuilder let actions: Actions

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.row) {
            OttoText(title, .heading)
                .fixedSize(horizontal: false, vertical: true)
            if let line {
                OttoText(line, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            actions
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(OttoSpace.gutter)
        .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
    }
}
