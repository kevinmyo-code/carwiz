import SwiftUI

struct HeldLink: View {
    let link: GarageShown.Link
    let held: Bool
    let release: String
    let onRelease: () -> Void

    var body: some View {
        HStack(spacing: OttoSpace.row) {
            line
                .frame(maxWidth: .infinity, alignment: .leading)
            if held {
                TonalButton(text: release, wide: false, action: onRelease)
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
