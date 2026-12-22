import Foundation
import OttoShared

enum Taking {
    struct Car {
        let model: String
        let vin: String?
        let odometer: SharedScan.Odometer?
        let scans: SharedHistory.SavedScans?
        let entries: Int
        let sent: Date
        let sellerAppConfirmed: Bool
        let joins: String?
    }

    enum End: String {
        case gone = "Gone"
        case taken = "Taken"
        case own = "Own"
        case noAnswer = "NoAnswer"
        case unreadable = "Unreadable"
    }

    case opening
    case offered(Car, adding: Bool, failed: Bool)
    case ended(End)
    case added(car: String)
}

extension Taking {
    init(view: TakingView) {
        if let offered = view as? TakeOfferedView {
            self = .offered(Car(view: offered.car), adding: offered.adding, failed: offered.failed)
        } else if let ended = view as? TakeEndedView {
            self = .ended(Taking.end(ended.why))
        } else if let added = view as? TakeAddedView {
            self = .added(car: added.car)
        } else if view is TakeOpeningView {
            self = .opening
        } else {
            preconditionFailure("no case for \(view)")
        }
    }

    private static func end(_ name: String) -> End {
        guard let end = End(rawValue: name) else {
            preconditionFailure("no end of a car transfer named \(name)")
        }
        return end
    }
}

extension Taking.Car {
    init(view: OfferedCarView) {
        self.init(
            model: view.name,
            vin: view.vin,
            odometer: view.odometer.map(SharedScan.odometer),
            scans: view.scans.map(SharedHistory.SavedScans.init(view:)),
            entries: Int(view.entries),
            sent: Date(timeIntervalSince1970: view.sentSeconds),
            sellerAppConfirmed: view.sellerAppConfirmed,
            joins: view.joins
        )
    }
}
