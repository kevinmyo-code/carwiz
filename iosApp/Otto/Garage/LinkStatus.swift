import SwiftUI

struct LinkStatus: View {
    let link: GarageShown.Link
    let held: Bool
    let onDisconnect: () -> Void

    var body: some View {
        TitledSection(title: "Adapter") {
            if case let .lost(problem) = link.stage {
                Banner(title: GarageWords.link(link), line: GarageWords.problem(problem).what) { EmptyView() }
            } else {
                LinkLine(text: GarageWords.link(link))
            }
            if held {
                SecondButton(text: "Disconnect", action: onDisconnect)
            }
        }
    }
}
