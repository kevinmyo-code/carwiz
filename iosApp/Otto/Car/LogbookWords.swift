import Foundation

enum LogbookWords {
    static let hint = "Codes are written in by each scan. Tap an entry to open it."
    static let moreDetails = "More details"
    static let dateLabel = "Date"
    static let mileageLabel = "Mileage"
    static let descriptionLabel = "Description"
    static let costLabel = "Cost"
    static let codeTag = "Code"
    static let clearTag = "Clear"
    static let doneBy = "Who did it"
    static let note = "Note"

    static func titleLine(_ car: String, entries: Int) -> String {
        entries == 0 ? car : "\(car) · \(MaintenanceWords.entries(entries))"
    }

    static func filter(_ filter: Logbook.Filter) -> String {
        switch filter {
        case .all: "All"
        case .service: "Service"
        case .codes: "Codes"
        }
    }

    static func nothingShown(_ filter: Logbook.Filter) -> String {
        switch filter {
        case .all: MaintenanceWords.logbookEmpty
        case .service: "No service entries yet."
        case .codes: "No codes yet. Each scan writes in the codes it finds."
        }
    }

    static func day(_ date: Date) -> String {
        date.formatted(.dateTime.month(.abbreviated).day())
    }

    static func done(_ done: LoggedService.Done) -> String {
        switch done {
        case .on:
            return day(done.day)
        case let .about(roughly):
            return "About \(roughly.formatted(.dateTime.month(.abbreviated)))"
        }
    }

    static func clearLine(_ end: Logbook.ClearEnd) -> String? {
        switch end {
        case .cleared: nil
        case .cameBack: "Some came back"
        case .unconfirmed: "Not confirmed"
        }
    }

    static func cost(_ cents: Int64) -> String {
        amount(cents).formatted(.currency(code: Locale.current.currency?.identifier ?? "USD").precision(.fractionLength(fraction(cents))))
    }

    static func costField(_ cents: Int64) -> String {
        amount(cents).formatted(.number.grouping(.never).precision(.fractionLength(fraction(cents))))
    }

    private static func amount(_ cents: Int64) -> Decimal {
        Decimal(cents) / 100
    }

    private static func fraction(_ cents: Int64) -> Int {
        cents % 100 == 0 ? 0 : 2
    }
}
