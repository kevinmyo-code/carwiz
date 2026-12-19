import Foundation
import OttoShared

struct AboutCar {
    enum Lookup {
        case needsVin
        case pending
        case unreachable
        case badAnswer
        case unknownVin
        case decoded(Decoded)
    }

    struct Decoded {
        let warnings: [String]
        let make: String?
        let model: String?
        let year: Int?
        let engine: Engine?
        let fuel: String?
    }

    enum Engine {
        case electricMotor
        case combustion(liters: Double, cylinders: Int?)
    }

    struct Odometer {
        let distance: Int
        let symbol: String
        let read: Date
        let fromCar: Bool
        let old: Bool
    }

    let lookup: Lookup
    let odometer: Odometer?
}

extension AboutCar {
    init(view: AboutCarView) {
        lookup = AboutCar.lookup(view.lookup)
        odometer = view.odometer.map { Odometer(distance: Int($0.distance), symbol: $0.symbol, read: Date(timeIntervalSince1970: $0.readSeconds), fromCar: $0.fromCar, old: $0.old) }
    }

    private static func lookup(_ lookup: VinLookupView) -> Lookup {
        if let decoded = lookup as? LookupDecodedView {
            return .decoded(Decoded(
                warnings: decoded.warnings,
                make: decoded.make,
                model: decoded.model,
                year: decoded.year?.intValue,
                engine: decoded.engine.map(engine),
                fuel: decoded.fuel
            ))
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

    private static func engine(_ engine: EngineView) -> Engine {
        if let combustion = engine as? CombustionView {
            return .combustion(liters: combustion.liters, cylinders: combustion.cylinders?.intValue)
        }
        return .electricMotor
    }
}
