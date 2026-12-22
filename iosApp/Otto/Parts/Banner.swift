import SwiftUI

struct Banner<Actions: View>: View {
    let title: String
    let line: String?
    @ViewBuilder let actions: Actions
    @Environment(\.ottoSurface) private var surface

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.row) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(title, .heading)
                    .fixedSize(horizontal: false, vertical: true)
                if let line {
                    OttoText(line, .small, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            actions
                .environment(\.ottoSurface, .card)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(surface == .page ? OttoSpace.block : 0)
        .background(surface == .page ? OttoColors.card : Color.clear, in: RoundedRectangle(cornerRadius: OttoRadius.block))
    }
}
