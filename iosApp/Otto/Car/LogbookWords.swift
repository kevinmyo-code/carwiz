import Foundation

enum LogbookWords {
    static let hint = Words.logbookHint
    static let moreDetails = Words.logbookMoreDetails
    static let dateLabel = Words.logbookDate
    static let mileageLabel = Words.logbookMileageHead
    static let descriptionLabel = Words.logbookDescription
    static let costLabel = Words.logbookCost
    static let codeTag = Words.logbookTagCode
    static let clearTag = Words.logbookTagClear
    static let doneBy = Words.logbookDoneBy
    static let note = Words.logbookNote

    static func titleLine(_ car: String, entries: Int) -> String {
        entries == 0 ? car : "\(car) · \(MaintenanceWords.entries(entries))"
    }

    static func filter(_ filter: Logbook.Filter) -> String {
        switch filter {
        case .all: Words.logbookFilterAll
        case .service: Words.logbookFilterService
        case .codes: Words.logbookFilterCodes
        }
    }

    static func nothingShown(_ filter: Logbook.Filter) -> String {
        switch filter {
        case .all: MaintenanceWords.logbookEmpty
        case .service: Words.logbookNoService
        case .codes: Words.logbookNoCodes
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
            return Words.maintenanceAbout(roughly.formatted(.dateTime.month(.abbreviated)))
        }
    }

    static func clearLine(_ end: Logbook.ClearEnd) -> String? {
        switch end {
        case .cleared: nil
        case .cameBack: Words.logbookClearCameBack
        case .unconfirmed: Words.logbookClearUnconfirmed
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
