import Foundation

enum ShareLogbookWords {
    static let title = "Share logbook"
    static let openLine = "A PDF for a buyer"
    static let share = "Share"
    static let line = "A PDF for a buyer. You choose what it shows."
    static let showHead = "Show to the buyer"
    static let vin = "VIN"
    static let vinHelp = "So a buyer can look up the car's history"
    static let details = "Details"
    static let detailsHelp = "Cost, who did the work, and your note on each entry"
    static let codes = "Codes"
    static let codesHelp = "Codes found by scans, and when they were cleared"
    static let seesHead = "What the buyer sees"
    static let pageLabel = "Service logbook"
    static let vinNotShown = "VIN not shown"
    static let noEntries = "No entries yet"
    static let makePdf = "Make PDF"
    static let pdfFailed = "Couldn't make the PDF. Try again."
    static let workLabel = "Work"

    static func model(_ car: GarageShown.Car) -> String {
        guard case let .decoded(found) = car.about.lookup else { return car.name }
        let parts = [found.year.map { String($0) }, found.make, found.model].compactMap { $0 }
        return parts.isEmpty ? car.name : parts.joined(separator: " ")
    }

    static func vinLine(_ vin: String?) -> String {
        vin.map { "VIN \($0)" } ?? vinNotShown
    }

    static func facts(_ logbook: SharedLogbook, symbol: String, shared: Date) -> String {
        let parts: [String?] = [
            logbook.distance.map { CarLogWords.distance($0, symbol) },
            logbook.entries > 0 ? MaintenanceWords.entries(logbook.entries) : nil,
            "Shared \(CarLogWords.day(shared))",
        ]
        return parts.compactMap { $0 }.joined(separator: " · ")
    }

    static func more(_ count: Int) -> String {
        "and \(count) more"
    }

    static func date(_ line: Logbook.Line) -> String {
        switch line {
        case let .year(year): String(year)
        case let .service(entry): CarLogWords.done(entry.done)
        case let .codes(row), let .clear(row, _): CarLogWords.day(row.at)
        }
    }

    static func tag(_ line: Logbook.Line) -> String? {
        switch line {
        case .year, .service: nil
        case .codes: LogbookWords.codeTag
        case .clear: LogbookWords.clearTag
        }
    }

    static func work(_ line: Logbook.Line) -> String {
        switch line {
        case .year: ""
        case let .service(entry): CarLogWords.work(entry.work)
        case let .codes(row), let .clear(row, _): row.codes.joined(separator: ", ")
        }
    }

    static func when(_ line: Logbook.Line, symbol: String) -> String {
        let parts: [String?] = [date(line), line.distance.map { CarLogWords.distance($0, symbol) }]
        return parts.compactMap { $0 }.joined(separator: " · ")
    }

    static func tagged(_ line: Logbook.Line) -> String {
        let parts: [String?] = [tag(line), work(line)]
        return parts.compactMap { $0 }.joined(separator: " ")
    }

    static func mileage(_ line: Logbook.Line) -> String {
        line.distance.map(AboutCarWords.distance) ?? ""
    }

    static func cost(_ line: Logbook.Line) -> String {
        guard case let .service(entry) = line, let cents = entry.details.costCents else { return "" }
        return LogbookWords.cost(cents)
    }

    static func under(_ line: Logbook.Line) -> String? {
        switch line {
        case .year, .codes:
            return nil
        case let .service(entry):
            let parts = [entry.details.doneBy.map { "Done by \($0)" }, entry.details.note].compactMap { $0 }
            return parts.isEmpty ? nil : parts.joined(separator: " · ")
        case let .clear(_, end):
            return LogbookWords.clearLine(end)
        }
    }

    static func footer(page: Int, of pages: Int) -> String {
        "Made with Otto · Page \(page) of \(pages)"
    }

    static func fileName(_ car: String) -> String {
        let unsafe = CharacterSet(charactersIn: "/\\:?%*|\"<>").union(.controlCharacters).union(.newlines)
        let safe = car.components(separatedBy: unsafe).joined(separator: " ").trimmingCharacters(in: .whitespaces)
        return "\(safe.isEmpty ? "Otto" : safe) logbook.pdf"
    }
}
