import Foundation

enum MaintenanceWords {
    static let carEmpty = Words.maintenanceEmpty
    static let logbookEmpty = Words.logbookEmpty
    static let odometerUnknown = Words.odometerNotKnown
    static let odometerNotReported = Words.odometerNotReported
    static let odometerAdd = Words.odometerAdd
    static let odometerUpdate = Words.odometerUpdate
    static let odometerSheetTitle = Words.odometerSheetTitle
    static let odometerSheetWhy = Words.odometerSheetWhy
    static let odometerWrong = Words.odometerWrong
    static let odometerFarBelow = Words.odometerFarBelow
    static let odometerFarAbove = Words.odometerFarAbove
    static let odometerNotNow = Words.odometerNotNow
    static let odometerSaved = Words.odometerSaved
    static let noRecord = Words.serviceNoRecord
    static let milesNotKnown = Words.serviceMilesNotKnown
    static let addEntry = Words.logbookAdd
    static let logIt = Words.logbookLogIt
    static let intervals = Words.serviceIntervals
    static let intervalsLine = Words.maintenanceIntervalsLine
    static let intervalsHelp = Words.intervalsLine
    static let intervalsEvery = Words.intervalsEvery
    static let intervalsOrEvery = Words.intervalsOrEvery
    static let intervalsMonths = Words.intervalsMonths
    static let intervalsSave = Words.intervalsSave
    static let intervalsSaved = Words.intervalsSaved
    static let intervalsEmpty = Words.intervalsEmpty
    static let intervalsMonthsWrong = Words.intervalsMonthsWrong(1, 120)

    static func intervalsDistanceWrong(_ distances: ClosedRange<Int>, _ symbol: String) -> String {
        Words.intervalsEveryWrong(CarLogWords.distance(distances.lowerBound, symbol), CarLogWords.distance(distances.upperBound, symbol))
    }

    static func word(_ summary: Maintenance.Summary) -> String {
        switch summary {
        case .noRecords:
            return Words.maintenanceNoRecords
        case let .logged(overdue, dueSoon, _):
            let parts = [overdue > 0 ? Words.maintenanceOverdue(overdue) : nil, dueSoon > 0 ? Words.maintenanceDue(dueSoon) : nil].compactMap { $0 }
            return parts.isEmpty ? Words.maintenanceNothingDue : parts.joined(separator: ", ")
        }
    }

    static func next(_ summary: Maintenance.Summary) -> String? {
        guard case let .logged(_, _, next) = summary else { return nil }
        return Words.maintenanceNext(CarLogWords.dueItem(next.item), CarLogWords.dueLine(next))
    }

    static func needsAttention(_ summary: Maintenance.Summary) -> Bool {
        guard case let .logged(overdue, dueSoon, _) = summary else { return false }
        return overdue + dueSoon > 0
    }

    static func odometerRow(_ odometer: AboutCar.Odometer?) -> String {
        guard let odometer else { return Words.maintenanceOdometerUnknown }
        let reading = AboutCarWords.odometerDistance(odometer)
        switch odometer.source {
        case .car: return Words.maintenanceOdometerFromCar(reading)
        case .told: return Words.maintenanceOdometerTold(reading)
        case .estimated: return Words.maintenanceOdometerEstimated(reading)
        }
    }

    static func odometerOld(_ odometer: AboutCar.Odometer) -> String {
        Words.odometerOld(AboutCarWords.odometerDistance(odometer))
    }

    static func odometerLast(_ odometer: AboutCar.Odometer) -> String {
        Words.odometerLast(odometerRow(odometer))
    }

    static func odometerSource(_ odometer: AboutCar.Odometer) -> String {
        let day = CarLogWords.day(odometer.read)
        switch odometer.source {
        case .car: return Words.odometerFromCarOn(day)
        case .told: return Words.odometerToldOn(day)
        case .estimated: return Words.odometerEstimatedOn(day)
        }
    }

    static func markDone(_ name: String) -> String {
        Words.maintenanceMarkDone(name)
    }

    static func entries(_ count: Int) -> String {
        switch count {
        case 0: Words.logbookNoEntries
        default: Words.logbookEntries(count)
        }
    }

    static func added(onCall: Bool) -> String {
        onCall ? Words.entryAddedOnCall : Words.entryAddedByYou
    }
}
