import Foundation

struct BuildLine: Identifiable {
    let label: String
    let value: String

    var id: String { label }
}

enum BuildWords {
    static func lines(_ build: CarBuild) -> [BuildLine] {
        let rows: [(label: String, value: String?)] = [
            (Words.buildPlant, build.plant),
            (Words.detailEngine, build.engine.map { engine($0, kind: build.engineKind) }),
            (Words.buildPower, build.horsepower.map { Words.buildPowerWhenNew($0) }),
            (Words.buildDrive, build.drive.map(drive)),
            (Words.buildCab, build.cab.map { word($0, in: cabs) }),
            (Words.buildGearbox, build.gearbox.map { gearbox($0, speeds: build.speeds) } ?? Words.buildNotInVin),
        ]
        return rows.compactMap { row in
            row.value.map { BuildLine(label: row.label, value: $0) }
        }
    }

    static func offerTitle(_ offer: BuildOffer) -> String {
        offer.car.map { Words.buildOffer($0) } ?? Words.buildOfferUnnamed
    }

    static func offerLine(_ offer: BuildOffer) -> String? {
        offer.plant.map { Words.buildOfferPlant($0) } ?? offer.horsepower.map { Words.buildOfferPower($0) }
    }

    static func engine(_ engine: AboutCar.Engine, kind: String?) -> String {
        switch engine {
        case .electricMotor:
            return Words.engineElectricMotor
        case let .combustion(liters, _):
            return kind.map { Words.engineLitersKind(liters, $0) } ?? Words.engineLiters(liters)
        }
    }

    static func gearbox(_ key: String, speeds: Int?) -> String {
        let name = word(key, in: gearboxes)
        return speeds.map { Words.gearboxSpeeds(name, $0) } ?? name
    }

    static func drive(_ key: String) -> String {
        word(key, in: drives)
    }

    private static func word(_ key: String, in words: [String: String]) -> String {
        guard let word = words[key] else {
            assertionFailure("no words for the build detail \(key)")
            return key
        }
        return word
    }

    private static let drives = [
        "FrontWheel": Words.driveFrontWheel,
        "RearWheel": Words.driveRearWheel,
        "AllWheel": Words.driveAllWheel,
        "FourWheel": Words.driveFourWheel,
    ]

    private static let cabs = [
        "Regular": Words.cabRegular,
        "Extended": Words.cabExtended,
        "Crew": Words.cabCrew,
        "Mega": Words.cabMega,
    ]

    private static let gearboxes = [
        "Automatic": Words.gearboxAutomatic,
        "Manual": Words.gearboxManual,
        "Cvt": Words.gearboxCvt,
        "DualClutch": Words.gearboxDualClutch,
        "AutomatedManual": Words.gearboxAutomatedManual,
    ]
}
