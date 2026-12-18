import SwiftUI

struct ListRow<Content: View>: View {
    var ruled = false
    let action: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        Button(action: action) {
            VStack(spacing: 0) {
                if ruled {
                    RowRule()
                }
                HStack(spacing: OttoSpace.row) {
                    content
                }
                .padding(.vertical, OttoSpace.row)
                .frame(maxWidth: .infinity, minHeight: OttoSize.listRow, alignment: .leading)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
