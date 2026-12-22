import Foundation

enum HistorySpreadsheet {
    static func rows(_ history: SharedHistory) -> [[String]] {
        [heads] + history.rows.map(cells)
    }

    private static let heads = [
        LogbookWords.dateLabel, LogbookWords.mileageLabel, LogbookWords.descriptionLabel, LogbookWords.costLabel, Words.shareColumnDetails, Words.shareColumnSource,
    ]

    private static func cells(_ line: Logbook.Line) -> [String] {
        let distance = line.distance.map { String($0) } ?? ""
        switch line {
        case .year:
            preconditionFailure("a year is not a row of the spreadsheet")
        case let .service(entry):
            let cost = entry.details.costCents.map(LogbookWords.costField) ?? ""
            return [day(entry.done), distance, CarLogWords.work(entry.work), cost, ShareHistoryWords.details(entry.details) ?? "", Words.shareSourceOwner]
        case let .codes(row):
            return [day(row.at), distance, ShareHistoryWords.tagged(line), "", "", Words.shareSourceCar]
        case let .clear(row, end):
            return [day(row.at), distance, ShareHistoryWords.tagged(line), "", LogbookWords.clearLine(end) ?? "", Words.shareSourceCar]
        }
    }

    private static func day(_ done: LoggedService.Done) -> String {
        switch done {
        case .on: day(done.day)
        case .about: CarLogWords.done(done)
        }
    }

    private static func day(_ at: Date) -> String {
        let parts = Calendar.gregorian.dateComponents([.year, .month, .day], from: at)
        guard let year = parts.year, let month = parts.month, let day = parts.day else {
            preconditionFailure("no calendar day for \(at)")
        }
        return String(format: "%04d-%02d-%02d", year, month, day)
    }
}
