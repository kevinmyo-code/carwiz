import Foundation
import OttoShared

struct KnownDetail: Identifiable {
    let label: String
    let value: String
    let source: String

    var id: String { label }
}

enum AboutCarWords {
    static let title = Words.carDetails
    static let notAsked = Words.notAsked
    static let rename = Words.rename
    static let renameTitle = Words.renameTitle
    static let takePhoto = Words.callPhotoCamera
    static let choosePhoto = Words.callPhotoGallery
    static let removePhoto = Words.removePhoto
    static let photoNotSaved = Words.carPhotoNotSaved
    static let photoNotRemoved = Words.carPhotoNotRemoved

    static func notRemoved(_ left: CarFileLeft) -> String {
        switch left {
        case CarFileLeft.model3d: Words.car3dNotRemoved
        case CarFileLeft.walk: Words.walkNotRemoved
        default: photoNotRemoved
        }
    }

    static let vinLabel = Words.detailVin
    static let typeVin = Words.vinType
    static let changeVin = Words.vinChange

    static func vinSource(fromCar: Bool) -> String {
        fromCar ? Words.vinFromCar : Words.vinFromUser
    }

    static let needsVin = Words.detailsNeedVin
    static let pending = Words.detailsLookingUp
    static let unreachable = Words.detailsUnreachable
    static let badAnswer = Words.detailsBadAnswer
    static let unknownVin = Words.detailsUnknownVin

    static func warning(_ key: String) -> String {
        guard let text = warnings[key] else {
            assertionFailure("no words for the decode warning \(key)")
            return key
        }
        return text
    }

    static func known(_ details: AboutCar.Details) -> [KnownDetail] {
        let rows: [(key: String, label: String, value: String?)] = [
            ("Make", Words.detailMake, details.make),
            ("Model", Words.detailModel, details.model),
            ("Year", Words.detailYear, details.year.map { String($0) }),
            ("Engine", Words.detailEngine, details.engine.map(engine)),
            ("Fuel", Words.detailFuel, details.fuel.map(fuel)),
        ]
        return rows.compactMap { row in
            row.value.map { KnownDetail(label: row.label, value: $0, source: details.fromUser.contains(row.key) ? Words.foundFromUser : Words.foundFromVin) }
        }
    }

    static let odometerLabel = Words.detailOdometer

    static func odometer(_ reading: AboutCar.Odometer) -> String {
        let shown = odometerDistance(reading)
        return reading.source == .estimated ? Words.odometerAbout(shown) : shown
    }

    static func odometerDistance(_ reading: AboutCar.Odometer) -> String {
        "\(distance(reading.distance)) \(reading.symbol)"
    }

    static func distance(_ distance: Int) -> String {
        distance.formatted(.number.grouping(.automatic))
    }

    static func read(_ reading: AboutCar.Odometer) -> String {
        GarageWords.ago(reading.read)
    }

    static func engine(_ engine: AboutCar.Engine) -> String {
        switch engine {
        case .electricMotor:
            return Words.engineElectricMotor
        case let .combustion(liters, cylinders?):
            return Words.engineLitersCylinders(liters, cylinders)
        case let .combustion(liters, nil):
            return Words.engineLiters(liters)
        }
    }

    static func fuel(_ key: String) -> String {
        guard let name = fuels[key] else {
            assertionFailure("no words for the fuel \(key)")
            return key
        }
        return name
    }

    private static let warnings = [
        "CheckDigitWrong": Words.detailsCheckDigit,
        "ModelYearWrong": Words.detailsModelYear,
    ]

    private static let fuels = [
        "Gasoline": Words.fuelGasoline,
        "Diesel": Words.fuelDiesel,
        "Hybrid": Words.fuelHybrid,
        "PlugInHybrid": Words.fuelPlugInHybrid,
        "Electric": Words.fuelElectric,
        "FlexFuel": Words.fuelFlexFuel,
        "NaturalGas": Words.fuelNaturalGas,
        "Propane": Words.fuelPropane,
        "Hydrogen": Words.fuelHydrogen,
    ]
}
