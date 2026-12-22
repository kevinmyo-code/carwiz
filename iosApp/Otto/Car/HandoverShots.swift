import SwiftUI

enum HandoverShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "give-car": AnyView(give(.notSent))
        case "give-car-waiting": AnyView(give(.waiting(address: "https://example.com/car", until: sent.addingTimeInterval(6 * 86_400))))
        case "give-car-received": AnyView(give(.received))
        case "take-car": AnyView(take(.offered(offered, adding: false, failed: false)))
        case "take-car-ended": AnyView(take(.ended(.gone)))
        default: nil
        }
    }

    private static func give(_ state: Giving.State) -> GiveCarScreen {
        GiveCarScreen(
            car: car,
            giving: Giving(car: car.id, state: state, busy: false),
            synced: false,
            actions: GiveActions(onLook: {}, onMake: {}, onCancel: {}, onDelete: {}),
            onBack: {}
        )
    }

    private static func take(_ taking: Taking) -> TakeCarScreen {
        TakeCarScreen(taking: taking, distanceSymbol: "mi", actions: TakeActions(onAdd: {}, onTryAgain: {}, onClose: {}))
    }

    private static let car = GarageShot.cars[0]

    private static let sent = GarageShot.scanned

    private static let offered = Taking.Car(
        model: ShareHistoryWords.model(car),
        vin: car.vin,
        odometer: SharedScan.Odometer(distance: 93_342, source: .car, read: sent),
        scans: SharedHistory.SavedScans(count: 3, first: sent.addingTimeInterval(-10 * 86_400)),
        entries: 3,
        sent: sent,
        sellerAppConfirmed: true,
        joins: nil
    )
}
