import SwiftUI

struct PreviewPaper<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            content
        }
        .padding(OttoSpace.gutter)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(OttoColors.paper, in: RoundedRectangle(cornerRadius: OttoRadius.paper))
        .padding(OttoSpace.edge)
        .background(OttoColors.sunk, in: RoundedRectangle(cornerRadius: OttoRadius.paperPanel))
    }
}
