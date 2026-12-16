import SwiftUI

struct ListRow<Content: View>: View {
    let action: () -> Void
    @ViewBuilder let content: Content

    var body: some View {
        Button(action: action) {
            VStack(spacing: 0) {
                Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
                HStack(spacing: OttoSpace.row) {
                    content
                }
                .padding(.vertical, OttoSpace.row)
                .frame(maxWidth: .infinity, minHeight: OttoSize.listRow, alignment: .leading)
            }
            .padding(.horizontal, OttoSpace.gutter)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
