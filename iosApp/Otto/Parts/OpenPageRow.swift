import SwiftUI

struct OpenPageRow: View {
    let name: String
    let line: String
    var ruled = false
    let action: () -> Void

    var body: some View {
        ListRow(ruled: ruled, action: action) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(name, .heading)
                OttoText(line, .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
    }
}
