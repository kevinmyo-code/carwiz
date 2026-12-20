import Foundation

struct FoundDetail: Identifiable {
    let label: String
    let value: String

    var id: String { label }
}

enum AboutCarWords {
    static let title = Words.carDetails
    static let notAsked = Words.notAsked
    static let fromVin = Words.foundFromVin
    static let rename = Words.rename
    static let renameTitle = Words.renameTitle
    static let takePhoto = Words.callPhotoCamera
    static let choosePhoto = Words.callPhotoGallery
    static let removePhoto = Words.removePhoto
    static let photoNotSaved = Words.carPhotoNotSaved
    static let photoNotRemoved = Words.carPhotoNotRemoved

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

    static func found(_ decoded: AboutCar.Decoded) -> [FoundDetail] {
        let rows: [(String, String?)] = [
            (Words.detailMake, decoded.make),
            (Words.detailModel, decoded.model),
            (Words.detailYear, decoded.year.map { String($0) }),
            (Words.detailEngine, decoded.engine.map(engine)),
            (Words.detailFuel, decoded.fuel.map(fuel)),
        ]
        return rows.compactMap { row in row.1.map { FoundDetail(label: row.0, value: $0) } }
    }

    static let odometerLabel = Words.detailOdometer

    static func odometer(_ reading: AboutCar.Odometer) -> String {
        "\(distance(reading.distance)) \(reading.symbol)"
    }

    static func distance(_ distance: Int) -> String {
        distance.formatted(.number.grouping(.automatic))
    }

    static func read(_ reading: AboutCar.Odometer) -> String {
        RelativeDateTimeFormatter().localizedString(for: reading.read, relativeTo: Date())
    }

    private static func engine(_ engine: AboutCar.Engine) -> String {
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
