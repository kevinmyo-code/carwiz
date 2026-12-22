import Foundation
import OttoShared

struct SharedHistory {
    struct Shows {
        var vin = true
        var health = true
        var details = false
    }

    enum Vin {
        case shown(String, readFromCar: Bool)
        case hidden
        case missing
    }

    struct SavedScans {
        let count: Int
        let first: Date
    }

    enum LeftOut: String {
        case vin = "Vin"
        case health = "Health"
        case details = "Details"
    }

    let vin: Vin
    let odometer: SharedScan.Odometer?
    let scans: SavedScans?
    let health: HealthHistoryShown?
    let table: Logbook.Table
    let leftOut: [LeftOut]
    var fromEarlierOwner: Date? = nil

    static let empty = SharedHistory(vin: .missing, odometer: nil, scans: nil, health: nil, table: .empty, leftOut: [])

    var rows: [Logbook.Line] {
        table.lines.filter { !$0.isYear }
    }

    var isEmpty: Bool {
        rows.isEmpty && health == nil
    }
}

extension SharedHistory {
    init(view: SharedHistoryView) {
        self.init(
            vin: SharedHistory.vin(view.vin),
            odometer: view.odometer.map(SharedScan.odometer),
            scans: view.scans.map(SavedScans.init(view:)),
            health: view.health.map(HealthHistoryShown.init(view:)),
            table: Logbook.Table(view: view.table),
            leftOut: view.leftOut.map(SharedHistory.leftOut),
            fromEarlierOwner: view.fromEarlierOwnerSeconds.map { Date(timeIntervalSince1970: $0.doubleValue) }
        )
    }

    private static func vin(_ view: SharedVinView) -> Vin {
        if let shown = view as? VinShownView {
            return .shown(shown.vin, readFromCar: shown.readFromCar)
        }
        if view is VinHiddenView {
            return .hidden
        }
        guard view is VinMissingView else {
            preconditionFailure("no case for \(view)")
        }
        return .missing
    }

    private static func leftOut(_ name: String) -> LeftOut {
        guard let part = LeftOut(rawValue: name) else {
            preconditionFailure("no part of a car history named \(name)")
        }
        return part
    }
}

extension SharedHistory.SavedScans {
    init(view: SavedScansView) {
        self.init(count: Int(view.count), first: Date(timeIntervalSince1970: view.firstSeconds))
    }
}

extension Logbook.Line {
    var distance: Int? {
        switch self {
        case .year: nil
        case let .service(entry): entry.distance
        case let .codes(row), let .clear(row, _): row.distance
        }
    }
}
