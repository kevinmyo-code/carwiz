import Foundation

struct FoundDetail: Identifiable {
    let label: String
    let value: String

    var id: String { label }
}

enum AboutCarWords {
    static let title = "About this car"
    static let notAsked = "Not asked"
    static let fromVin = "From the VIN"
    static let rename = "Rename"
    static let renameTitle = "Rename the car"
    static let takePhoto = "Take a photo"
    static let choosePhoto = "Choose a photo"
    static let removePhoto = "Remove photo"
    static let photoNotSaved = "Couldn't save the photo. Try again."
    static let photoNotRemoved = "Couldn't remove the photo. Try again."

    static let needsVin = "Scan the car, and Otto reads its VIN to look up the make, model and engine."
    static let pending = "Looking up this VIN."
    static let unreachable = "Could not reach the VIN lookup. Otto tries again the next time the app opens."
    static let badAnswer = "The VIN lookup gave an answer Otto could not read. Otto tries again the next time the app opens."
    static let unknownVin = "The VIN lookup has no record of this VIN."

    static func warning(_ key: String) -> String {
        guard let text = warnings[key] else {
            assertionFailure("no words for the decode warning \(key)")
            return key
        }
        return text
    }

    static func found(_ decoded: AboutCar.Decoded) -> [FoundDetail] {
        let rows: [(String, String?)] = [
            ("Make", decoded.make),
            ("Model", decoded.model),
            ("Year", decoded.year.map { String($0) }),
            ("Engine", decoded.engine.map(engine)),
            ("Fuel", decoded.fuel.map(fuel)),
        ]
        return rows.compactMap { row in row.1.map { FoundDetail(label: row.0, value: $0) } }
    }

    static let odometerLabel = "Odometer"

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
            return "Electric motor"
        case let .combustion(liters, cylinders?):
            return "\(String(format: "%.1f", liters)) L, \(cylinders) cylinders"
        case let .combustion(liters, nil):
            return "\(String(format: "%.1f", liters)) L"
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
        "CheckDigitWrong": "This VIN fails its check digit, so these details may belong to another car. Check the VIN.",
        "ModelYearWrong": "The VIN lookup says the model year may be wrong, so these details may not fit this car. Check the year.",
    ]

    private static let fuels = [
        "Gasoline": "Gasoline",
        "Diesel": "Diesel",
        "Hybrid": "Hybrid",
        "PlugInHybrid": "Plug-in hybrid",
        "Electric": "Electric",
        "FlexFuel": "Flex fuel",
        "NaturalGas": "Natural gas",
        "Propane": "Propane",
        "Hydrogen": "Hydrogen",
    ]
}
