import Foundation

enum MaintenanceWords {
    static let carEmpty = "No entries yet. Tell Otto on a call when a service is done, and it lands here."
    static let logbookEmpty = "No entries yet. Add one here, or tell Otto on a call when a service is done."
    static let odometerUnknown = "Not known yet. Otto reads it at the next scan, or you can add it here."
    static let odometerAdd = "Add the odometer"
    static let odometerUpdate = "Update"
    static let odometerSheetTitle = "What does the odometer show?"
    static let odometerSheetWhy = "Otto counts the distance since each service to work out what is due."
    static let odometerWrong = "Type the reading as a whole number."
    static let odometerFarBelow = "That is far below the last reading. Check it, then save."
    static let odometerFarAbove = "That is more than the car could drive since the last reading. Check it, then save."
    static let odometerNotNow = "Not now"
    static let odometerSaved = "Odometer saved"
    static let noRecord = "No record yet"
    static let milesNotKnown = "Not known yet. Needs the service mileage and the odometer."
    static let addEntry = "Add a logbook entry"
    static let logIt = "Log it"
    static let intervals = "Service intervals"
    static let intervalsLine = "When each service comes due"
    static let intervalsHelp = "An item comes due at the distance or the time, whichever comes first. Leave one empty to use only the other."
    static let intervalsEvery = "Every"
    static let intervalsOrEvery = "Or every"
    static let intervalsMonths = "months"
    static let intervalsSave = "Save intervals"
    static let intervalsSaved = "Intervals saved"
    static let intervalsEmpty = "Fill in miles, months, or both."
    static let intervalsMonthsWrong = "Type 1 to 120 months."

    static func intervalsDistanceWrong(_ distances: ClosedRange<Int>, _ symbol: String) -> String {
        "Type a distance from \(CarLogWords.distance(distances.lowerBound, symbol)) to \(CarLogWords.distance(distances.upperBound, symbol))."
    }

    static func word(_ summary: Maintenance.Summary) -> String {
        switch summary {
        case .noRecords:
            return "No records yet"
        case let .logged(overdue, dueSoon, _):
            let parts = [overdue > 0 ? "\(overdue) overdue" : nil, dueSoon > 0 ? "\(dueSoon) due" : nil].compactMap { $0 }
            return parts.isEmpty ? "Nothing due" : parts.joined(separator: ", ")
        }
    }

    static func next(_ summary: Maintenance.Summary) -> String? {
        guard case let .logged(_, _, next) = summary else { return nil }
        return "Next: \(CarLogWords.dueItem(next.item)). \(CarLogWords.dueLine(next))"
    }

    static func needsAttention(_ summary: Maintenance.Summary) -> Bool {
        guard case let .logged(overdue, dueSoon, _) = summary else { return false }
        return overdue + dueSoon > 0
    }

    static func odometerRow(_ odometer: AboutCar.Odometer?) -> String {
        guard let odometer else { return "Odometer not known yet" }
        return "\(AboutCarWords.odometer(odometer)), \(odometer.fromCar ? "from the car" : "you told Otto")"
    }

    static func odometerOld(_ odometer: AboutCar.Odometer) -> String {
        "Is \(AboutCarWords.odometer(odometer)) still right?"
    }

    static func odometerLast(_ odometer: AboutCar.Odometer) -> String {
        "Last reading: \(odometerRow(odometer))"
    }

    static func odometerSource(_ odometer: AboutCar.Odometer) -> String {
        "\(odometer.fromCar ? "From the car" : "You told Otto"), \(CarLogWords.day(odometer.read))"
    }

    static func markDone(_ name: String) -> String {
        "Mark \(name) done"
    }

    static func entries(_ count: Int) -> String {
        switch count {
        case 0: "No entries yet"
        case 1: "1 entry"
        default: "\(count) entries"
        }
    }

    static func added(onCall: Bool) -> String {
        onCall ? "Added on a call" : "Added by you"
    }
}
