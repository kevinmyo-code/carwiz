import SwiftUI

struct LeakCheckScreen: View {
    let fluids: [LeakFluid]
    let onPick: (LeakFluid) -> Void
    let onBack: () -> Void

    var body: some View {
        BlocksPage(title: Words.leakCheck, line: Words.leakCheckHelp, onBack: onBack) {
            Block(head: Words.leakCheckQuestion, spacing: 0) {
                ForEach(Array(fluids.enumerated()), id: \.element.id) { index, fluid in
                    OpenPageRow(name: fluid.name, line: fluid.signs, ruled: index > 0) { onPick(fluid) }
                }
            }
        }
    }
}

struct LeakPlacesScreen: View {
    let car: String
    let fluid: LeakFluid
    let onOpenGuide: (String) -> Void
    let onBack: () -> Void

    var body: some View {
        BlocksPage(title: fluid.name, line: car, onBack: onBack) {
            Block {
                OttoText(fluid.warning, .strong)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Block(head: Words.leakCheckPlaces, spacing: 0) {
                if fluid.places.isEmpty {
                    Plain(text: Words.leakCheckNoPlaces)
                }
                ForEach(Array(fluid.places.enumerated()), id: \.offset) { index, place in
                    NumberedRow(number: index + 1, title: place.part, detail: place.look, ruled: index > 0)
                    if let guide = place.guide {
                        TextButton(text: Words.leakCheckOpenGuide) { onOpenGuide(guide) }
                            .padding(.leading, NumberedRow.textInset - OttoSpace.row)
                    }
                }
            }
        }
    }
}
