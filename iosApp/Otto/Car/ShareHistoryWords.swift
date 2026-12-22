import Foundation

enum ShareHistoryWords {
    static let share = "Share"

    static func model(_ car: GarageShown.Car) -> String {
        let known = car.about.details
        guard known.make != nil || known.model != nil else { return car.name }
        return [known.year.map { String($0) }, known.make, known.model].compactMap { $0 }.joined(separator: " ")
    }

    static func vinLine(_ vin: String?) -> String {
        vin.map { Words.shareVin($0) } ?? Words.shareVinHidden
    }

    static func vin(_ vin: SharedHistory.Vin) -> String {
        switch vin {
        case let .shown(vin, readFromCar): readFromCar ? Words.shareVinRead(vin) : Words.shareVin(vin)
        case .hidden: Words.shareVinHidden
        case .missing: Words.shareVinMissing
        }
    }

    static func scans(_ scans: SharedHistory.SavedScans?) -> String {
        scans.map { Words.shareScans($0.count, CarLogWords.day($0.first)) } ?? Words.shareNoScans
    }

    static func leftOut(_ parts: [SharedHistory.LeftOut]) -> String? {
        guard !parts.isEmpty else { return nil }
        return Words.shareLeftOut(parts.map(name).joined(separator: ", "))
    }

    private static func name(_ part: SharedHistory.LeftOut) -> String {
        switch part {
        case .vin: Words.shareLeftOutVin
        case .health: Words.shareLeftOutHealth
        case .details: Words.shareLeftOutDetails
        }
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
            guard let details = details(entry.details) else { return Words.shareAddedByOwner }
            return Words.shareJoinedTwo(Words.shareAddedByOwner, details)
        case let .clear(_, end):
            return LogbookWords.clearLine(end)
        }
    }

    static func details(_ details: LoggedService.Details) -> String? {
        let parts = [details.doneBy.map { Words.shareDoneBy($0) }, details.note].compactMap { $0 }
        return parts.isEmpty ? nil : parts.joined(separator: " · ")
    }

    static func pdfName(_ car: String) -> String {
        Words.sharePdfName(safeName(car))
    }

    static func spreadsheetName(_ car: String) -> String {
        Words.shareSpreadsheetName(safeName(car))
    }

    static func safeName(_ car: String) -> String {
        let unsafe = CharacterSet(charactersIn: "/\\:?%*|\"<>").union(.controlCharacters).union(.newlines)
        let safe = car.components(separatedBy: unsafe).joined(separator: " ").trimmingCharacters(in: .whitespaces)
        return safe.isEmpty ? Words.appName : safe
    }
}
