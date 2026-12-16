import SwiftUI

struct SettingsSection<Content: View>: View {
    let title: String
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Rectangle().fill(OttoColors.ruleStrong).frame(height: OttoStroke.rule)
            VStack(alignment: .leading, spacing: OttoSpace.near) {
                OttoText(title, .label, color: OttoColors.muted)
                    .accessibilityAddTraits(.isHeader)
                content
            }
            .padding(.top, OttoSpace.row)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
