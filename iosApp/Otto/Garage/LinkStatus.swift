import SwiftUI

struct LinkStatus: View {
    let link: GarageShown.Link
    let held: Bool
    let onDisconnect: () -> Void

    var body: some View {
        Block(head: "Adapter") {
            HStack(spacing: OttoSpace.row) {
                line
                    .frame(maxWidth: .infinity, alignment: .leading)
                if held {
                    TonalButton(text: "Disconnect", wide: false, action: onDisconnect)
                }
            }
        }
    }

    @ViewBuilder
    private var line: some View {
        if case let .lost(problem) = link.stage {
            Banner(title: GarageWords.link(link), line: GarageWords.problem(problem).what) { EmptyView() }
        } else {
            LinkLine(text: GarageWords.link(link))
        }
    }
}
