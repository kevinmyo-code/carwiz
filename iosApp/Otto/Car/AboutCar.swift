import Foundation
import OttoShared

struct AboutCar {
    enum Lookup {
        case needsVin
        case notNeeded
        case pending
        case unreachable
        case badAnswer
        case unknownVin
        case decoded(warnings: [String])
    }

    struct Details {
        static let none = Details(make: nil, model: nil, year: nil, engine: nil, fuel: nil, fromUser: [])

        let make: String?
        let model: String?
        let year: Int?
        let engine: Engine?
        let fuel: String?
        let fromUser: Set<String>
    }

    enum Engine {
        case electricMotor
        case combustion(liters: Double, cylinders: Int?)
    }

    enum OdometerSource: String {
        case car = "Car"
        case told = "Told"
        case estimated = "Estimated"
    }

    struct Odometer {
        let distance: Int
        let symbol: String
        let read: Date
        let source: OdometerSource
        let old: Bool
    }

    let lookup: Lookup
    let details: Details
    let odometer: Odometer?
    let lastRead: Odometer?
    let reportsNoOdometer: Bool
    var fromEarlierOwner: Date? = nil
    var outvoted: Odometer? = nil
}

extension AboutCar {
    init(view: AboutCarView) {
        lookup = AboutCar.lookup(view.lookup)
        details = AboutCar.details(view.details)
        odometer = view.odometer.map(AboutCar.odometer)
        lastRead = view.lastRead.map(AboutCar.odometer)
        reportsNoOdometer = view.reportsNoOdometer
        outvoted = view.outvoted.map(AboutCar.odometer)
        fromEarlierOwner = view.fromEarlierOwnerSeconds.map { Date(timeIntervalSince1970: $0.doubleValue) }
    }

    private static func odometer(_ view: OdometerView) -> Odometer {
        guard let source = OdometerSource(rawValue: view.source) else { preconditionFailure("no odometer source \(view.source)") }
        return Odometer(distance: Int(view.distance), symbol: view.symbol, read: Date(timeIntervalSince1970: view.readSeconds), source: source, old: view.old)
    }

    private static func lookup(_ lookup: VinLookupView) -> Lookup {
        if let decoded = lookup as? LookupDecodedView {
            return .decoded(warnings: decoded.warnings)
        }
        if lookup is LookupNotNeededView {
            return .notNeeded
        }
        if lookup is LookupPendingView {
            return .pending
        }
        if lookup is LookupUnreachableView {
            return .unreachable
        }
        if lookup is LookupBadAnswerView {
            return .badAnswer
        }
        if lookup is LookupUnknownVinView {
            return .unknownVin
        }
        return .needsVin
    }

    private static func details(_ details: KnownDetailsView) -> Details {
        Details(
            make: details.make,
            model: details.model,
            year: details.year?.intValue,
            engine: details.engine.map(engine),
            fuel: details.fuel,
            fromUser: Set(details.fromUser)
        )
    }

    static func engine(_ engine: EngineView) -> Engine {
        if let combustion = engine as? CombustionView {
            return .combustion(liters: combustion.liters, cylinders: combustion.cylinders?.intValue)
        }
        return .electricMotor
    }
}
