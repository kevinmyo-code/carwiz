import OttoShared
import SwiftUI

enum CarCheckShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "recalls": AnyView(recalls(.found(records)))
        case "recalls-none": AnyView(recalls(.found(noRecords)))
        case "recalls-details": AnyView(recalls(.detailsNeeded(["make", "model", "year"])))
        case "own-tests": AnyView(OwnTestsScreen(shown: .reported(report), canReadAgain: true, onReadAgain: {}, onAdapter: {}, onBack: {}))
        case "own-tests-old": AnyView(OwnTestsScreen(shown: .tooOld, canReadAgain: true, onReadAgain: {}, onAdapter: {}, onBack: {}))
        case "leak-check": AnyView(LeakCheckScreen(fluids: fluids, onPick: { _ in }, onBack: {}))
        case "leak-places": AnyView(LeakPlacesScreen(car: "Daily driver", fluid: fluids[0], onOpenGuide: { _ in }, onBack: {}))
        case "edit-details": AnyView(details(GarageShot.cars[1], start: HandCar()))
        case "edit-details-known": AnyView(details(GarageShot.cars[0], start: HandCar(make: "Honda", model: "Accord", year: "2003", engine: "3.0", fuel: "Gasoline")))
        default: nil
        }
    }

    private static func recalls(_ shown: CarRecalls) -> RecallsScreen {
        RecallsScreen(vehicle: "2017 Ford F-150", shown: shown, onTryAgain: {}, onEditDetails: {}, onBack: {})
    }

    private static func details(_ car: GarageShown.Car, start: HandCar) -> EditDetailsScreen {
        EditDetailsScreen(car: car, start: start, distanceSymbol: "mi", wrongFields: { _, _ in [] }, onSave: { _, _ in }, onBack: {})
    }

    private static let fluids = SampleChecks.shared.leaks.map(LeakFluid.init(view:))

    private static let records = CarRecalls.Records(
        recalls: [
            CarRecalls.Recall(
                id: "21V123000",
                part: "Brakes, hydraulic",
                parkOutside: true,
                defect: "The brake module can leak inside and short.",
                risk: "A short can start a fire, also when the car is parked.",
                remedy: "Dealers replace the module fuse for free.",
                reported: DateComponents(year: 2021, month: 3, day: 12),
                filedUnder: ["F-150", "F-150 Hybrid"]
            ),
            CarRecalls.Recall(
                id: "19V075000",
                part: "Transmission",
                defect: "The transmission can shift into first gear by itself.",
                risk: "A sudden downshift can lock the rear wheels.",
                remedy: "Dealers update the transmission software.",
                overTheAir: true,
                reported: DateComponents(year: 2019, month: 2, day: 13)
            ),
        ],
        complaints: 412,
        complaintParts: [
            CarRecalls.ComplaintPart(part: "Transmission", complaints: 140, crashes: 2),
            CarRecalls.ComplaintPart(part: "Engine", complaints: 40, fires: 1),
        ],
        read: GarageShot.scanned,
        stale: false
    )

    private static let noRecords = CarRecalls.Records(recalls: [], complaints: 0, complaintParts: [], read: GarageShot.scanned, stale: true)

    private static let report = OwnTests.Report(
        cylinders: [
            OwnTests.Cylinder(number: 1, misfires: OwnTests.Misfires(thisDrive: 12, lastTen: 3)),
            OwnTests.Cylinder(number: 2, misfires: OwnTests.Misfires(thisDrive: 0, lastTen: 0)),
        ],
        allCylinders: OwnTests.Misfires(thisDrive: nil, lastTen: nil),
        tests: [
            OwnTests.SystemTest(name: "Rich to lean switch time", monitor: "Oxygen sensor, bank 1, sensor 1", figure: "0.92 s", lowest: "0.1", highest: "0.8", outcome: .failed),
            OwnTests.SystemTest(name: "Catalyst efficiency", monitor: "Catalyst, bank 1", figure: "0.68", lowest: nil, highest: "0.7", outcome: .passedCloseToLimit),
            OwnTests.SystemTest(name: "Leak test", monitor: "Evaporative system", figure: "0", lowest: nil, highest: nil, outcome: .notRunYet),
        ],
        notRead: []
    )
}
