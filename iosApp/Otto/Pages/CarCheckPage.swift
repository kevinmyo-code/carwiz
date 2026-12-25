import OttoShared
import SwiftUI

struct CarCheckPage: View {
    let check: AppScreen.Check
    let car: GarageShown.Car
    let onAsk: ((CallAsk) -> Void)?
    let onGo: (AppScreen) -> Void
    let onBack: () -> Void
    @EnvironmentObject private var checks: OwnCarChecksModel
    @EnvironmentObject private var garage: GarageModel
    @EnvironmentObject private var driveHistory: DriveHistoryModel

    var body: some View {
        switch check {
        case .recalls:
            RecallsScreen(
                vehicle: car.vehicle,
                shown: checks.recalls,
                onTryAgain: checks.tryRecallsAgain,
                onEditDetails: { onGo(.editDetails(car.id, back: .check(car.id, .recalls))) },
                onBack: onBack
            )
        case .ownTests:
            OwnTestsScreen(shown: checks.ownTests, canReadAgain: checks.canReadTestsAgain, onReadAgain: checks.readTestsAgain, onAdapter: { onGo(.adapter(back: .check(car.id, check))) }, onBack: onBack)
        case .leaks:
            LeakCheckScreen(fluids: checks.leakFluids(car), onPick: { onGo(.check(car.id, .leakPlaces(fluid: $0.id))) }, onBack: onBack)
        case let .leakPlaces(fluid):
            leakPlaces(fluid)
        case let .troubleCode(code, _):
            troubleCode(code)
        }
    }

    @ViewBuilder
    private func leakPlaces(_ id: String) -> some View {
        if let fluid = checks.leakFluids(car).first(where: { $0.id == id }) {
            LeakPlacesScreen(
                car: car.name,
                fluid: fluid,
                onOpenGuide: { onGo(.repairGuide(car: car.id, guide: $0, back: .check(car.id, check))) },
                onBack: onBack
            )
        }
    }

    @ViewBuilder
    private func troubleCode(_ code: String) -> some View {
        if let row = car.codes?.rows.first(where: { $0.code == code }) {
            TroubleCodeScreen(code: row, facts: checks.codeFacts, trend: driveHistory.trend, onDeeperLook: deeperLook(code), onBack: onBack)
        }
    }

    private func deeperLook(_ code: String) -> (() -> Void)? {
        onAsk.map { ask in { ask(CallAsk.Companion.shared.deeperLook(codes: [code])) } }
    }
}

private extension GarageShown.Car {
    var vehicle: String {
        guard let make = about.details.make, let model = about.details.model, let year = about.details.year else { return name }
        return "\(year) \(make) \(model)"
    }
}
