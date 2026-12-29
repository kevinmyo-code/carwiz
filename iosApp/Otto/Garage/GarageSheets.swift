import SwiftUI

struct GarageSheets: View {
    @ObservedObject var garage: GarageModel
    let callLive: Bool
    let onJustCheck: () -> Void

    var body: some View {
        if !garage.shown.problems.isEmpty {
            GarageProblemsSheet(problems: garage.shown.problems, onDismiss: garage.dismissProblems)
        }
        if let offer = garage.shown.newCar {
            NewCarSheet(offer: offer, onClaim: garage.claim, onAdd: garage.addScanned, onJustCheck: callLive ? nil : onJustCheck, onDismiss: garage.dismissScan)
                .id(offer.visit)
        }
    }
}
